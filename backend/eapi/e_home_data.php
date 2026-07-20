<?php
/**
 * e_home_data.php — Optimized Home Screen API
 *
 * OPTIMIZATIONS APPLIED
 * ─────────────────────
 * 1. Cursor pagination         – returns 10 restaurants per page; `next_cursor` for load-more.
 *                                Equivalent to Laravel's cursorPaginate(10).
 * 2. N+1 query elimination     – batch IN() queries replace per-restaurant loops.
 *                                Original: ~7 queries × 500 restaurants = 3 500+ queries.
 *                                Optimized: ~12 total queries regardless of restaurant count.
 * 3. File-based cache          – static data (banners, categories, offers, facilities)
 *                                cached for 5 minutes. Equivalent to Laravel's Cache::remember().
 * 4. Two-phase restaurant load – Phase 1: lightweight ID + distance scan (all rows, few cols).
 *                                Phase 2: full detail fetch for current-page IDs only.
 * 5. Field-selective queries   – only required columns are fetched in every query.
 * 6. Eager-loaded home offers  – LEFT JOIN replaces per-offer restaurant sub-query.
 * 7. Backward-compatible       – response keys unchanged; `pagination` block added.
 */

require dirname(dirname(__FILE__)) . '/include/restconfig.php';
require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';
require dirname(dirname(__FILE__)) . '/include/delivery_radius_helper.php';

error_reporting(0);
header('Content-Type: application/json');

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// UTILITY HELPERS
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

/**
 * isRestaurantCurrentlyOpen — check if a restaurant is open right now based on
 * its configured open/close times. Handles overnight spans (e.g. 22:00–02:00).
 */
function isRestaurantCurrentlyOpen($open_time, $close_time) {
    if (empty($open_time) || empty($close_time)) return true; // no hours set → always open
    $now = date('H:i');
    return ($close_time > $open_time)
        ? ($now >= $open_time && $now <= $close_time)
        : ($now >= $open_time || $now <= $close_time);
}

/**
 * fz_cache_remember — file-based equivalent of Laravel's Cache::remember().
 * Stores a JSON snapshot in the system temp directory with a TTL (seconds).
 * On cache hit the callback is never called; on miss/expiry it is called once.
 */
function fz_cache_remember(string $key, int $ttl, callable $callback) {
    $file = sys_get_temp_dir() . DIRECTORY_SEPARATOR . 'fzcache_' . md5($key) . '.json';
    if (is_readable($file)) {
        $raw = @file_get_contents($file);
        if ($raw !== false) {
            $stored = json_decode($raw, true);
            if (isset($stored['exp']) && $stored['exp'] > time()) {
                return $stored['val']; // cache hit
            }
        }
    }
    // cache miss — invoke callback and persist
    $value = $callback();
    @file_put_contents($file, json_encode(['exp' => time() + $ttl, 'val' => $value]), LOCK_EX);
    return $value;
}

/**
 * encode_cursor / decode_cursor — translate a page offset to/from the
 * URL-safe base64-JSON token sent to the mobile app.
 * Equivalent to Laravel's cursor encoding.
 */
function encode_cursor(int $offset): string {
    return rtrim(base64_encode(json_encode(['o' => $offset])), '=');
}
function decode_cursor(?string $cursor): int {
    if ($cursor === null || $cursor === '') return 0;
    $pad     = strlen($cursor) % 4;
    $padded  = $pad ? $cursor . str_repeat('=', 4 - $pad) : $cursor;
    $decoded = json_decode(base64_decode($padded, true), true);
    return (isset($decoded['o']) && is_numeric($decoded['o'])) ? max(0, intval($decoded['o'])) : 0;
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// BATCH DETAIL BUILDER
// Fetches full restaurant data for an ID list using 5 queries (not N×5).
// Equivalent to Eloquent eager loading with with() chaining.
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

/**
 * batch_fetch_restaurant_details
 *
 * @param int[]  $ids          Ordered list of restaurant IDs for this page.
 * @param array  $meta_map     ['rid' => ['distance' => float, 'radius' => float]]
 * @param int    $uid          Logged-in user ID (0 = guest).
 * @param mysqli $mysqli       Active DB connection.
 * @return array               Ordered array of restaurant response objects.
 */
function batch_fetch_restaurant_details(array $ids, array $meta_map, int $uid, $mysqli): array {
    if (empty($ids)) return [];

    $ids_str = implode(',', array_map('intval', $ids));

    // ── Query 1: Full restaurant details for this page only ──────────────
    $rest_map = [];
    $rq = $mysqli->query(
        "SELECT id, title, rimg, rlogo, rimg1, rimg2, rimg3, close_img,
                rstatus, dtime, atwo, is_pure, landmark, store_charge,
                dcharge, morder, sdesc, is_preorder, open_time, close_time,
                rate, list_amount, services, delivery_types, catid,
                facility_ids, coupon_display, lats, longs
         FROM rest_details WHERE id IN ($ids_str)"
    );
    if ($rq) {
        while ($r = $rq->fetch_assoc()) { $rest_map[$r['id']] = $r; }
    }

    // ── Query 2: Batch ratings — one AVG per restaurant (replaces N×2 queries) ─
    $rating_map = [];
    $rr = $mysqli->query(
        "SELECT rest_id, ROUND(AVG(rest_store), 2) AS avg_rating
         FROM tbl_order
         WHERE rest_id IN ($ids_str) AND o_status = 'Completed' AND rest_store != 0
         GROUP BY rest_id"
    );
    if ($rr) {
        while ($r = $rr->fetch_assoc()) { $rating_map[$r['rest_id']] = $r['avg_rating']; }
    }

    // ── Query 3: Batch favourites for this user (replaces N×1 queries) ──
    $fav_map = [];
    if ($uid > 0) {
        $fr = $mysqli->query(
            "SELECT rest_id FROM tbl_fav WHERE uid = $uid AND rest_id IN ($ids_str)"
        );
        if ($fr) {
            while ($r = $fr->fetch_assoc()) { $fav_map[$r['rest_id']] = 1; }
        }
    }

    // ── Query 4: Batch coupons (replaces N×1 queries) ───────────────────
    // Collect all unique coupon IDs from this page's restaurants first
    $coupon_ids = [];
    foreach ($ids as $pid) {
        $cd = intval($rest_map[$pid]['coupon_display'] ?? 0);
        if ($cd > 0) $coupon_ids[$cd] = true;
    }
    $coupon_map = [];
    if (!empty($coupon_ids)) {
        $cid_str = implode(',', array_keys($coupon_ids));
        $today   = date('Y-m-d');
        $cr = $mysqli->query(
            "SELECT id, ctitle, subtitle FROM tbl_coupon
             WHERE id IN ($cid_str) AND status = 1
               AND (cdate = '' OR cdate IS NULL OR cdate >= '$today')"
        );
        if ($cr) {
            while ($r = $cr->fetch_assoc()) { $coupon_map[$r['id']] = $r; }
        }
        // Housekeeping: expire past-date coupons in one UPDATE (not N UPDATEs)
        $mysqli->query(
            "UPDATE tbl_coupon SET status = 0
             WHERE id IN ($cid_str) AND cdate != '' AND cdate IS NOT NULL AND cdate < '$today'"
        );
        $mysqli->query(
            "UPDATE rest_details SET coupon_display = 0
             WHERE coupon_display IN ($cid_str)
               AND coupon_display IN (
                   SELECT id FROM tbl_coupon WHERE id IN ($cid_str) AND status = 0
               )"
        );
    }

    // ── Query 5: Batch facility details (replaces N×M queries) ──────────
    // Collect all unique facility IDs across all restaurants in this page
    $all_fids = [];
    foreach ($ids as $pid) {
        $raw = $rest_map[$pid]['facility_ids'] ?? '';
        if (!empty($raw)) {
            foreach (explode(',', $raw) as $fid) {
                $fid = intval($fid);
                if ($fid > 0) $all_fids[$fid] = true;
            }
        }
    }
    $facility_detail_map = [];
    if (!empty($all_fids)) {
        $fid_str = implode(',', array_keys($all_fids));
        $fq = $mysqli->query(
            "SELECT id, title, img FROM tbl_facility WHERE id IN ($fid_str) AND status = 1"
        );
        if ($fq) {
            while ($r = $fq->fetch_assoc()) {
                $facility_detail_map[intval($r['id'])] = [
                    'id' => $r['id'], 'title' => $r['title'], 'img' => $r['img'],
                ];
            }
        }
    }

    // ── Assemble response rows in the original order ─────────────────────
    $result = [];
    foreach ($ids as $rid) {
        $lol = $rest_map[$rid] ?? null;
        if (!$lol) continue;

        $meta     = $meta_map[$rid] ?? ['distance' => 0.0, 'radius' => 0.0];
        $distKm   = (float)$meta['distance'];
        $radiusKm = (float)$meta['radius'];

        $pol = [];
        $pol['rest_id']           = intval($lol['id']);
        $pol['rest_title']        = $lol['title'];
        $pol['rest_img']          = ($lol['rstatus'] == 1) ? $lol['rimg'] : $lol['close_img'];
        $pol['rest_logo']         = $lol['rlogo'] ?? '';
        $pol['rest_img1']         = $lol['rimg1'] ?? '';
        $pol['rest_img2']         = $lol['rimg2'] ?? '';
        $pol['rest_img3']         = $lol['rimg3'] ?? '';
        $pol['rest_rating']       = isset($rating_map[$rid]) ? $rating_map[$rid] : $lol['rate'];
        $pol['rest_deliverytime'] = $lol['dtime'];
        $pol['rest_costfortwo']   = $lol['atwo'];
        $pol['rest_is_veg']       = $lol['is_pure'];
        $pol['rest_full_address'] = $lol['landmark'];
        $pol['rest_charge']       = $lol['store_charge'];
        $pol['rest_is_open']      = $lol['rstatus'];
        $pol['is_preorder']       = intval($lol['is_preorder'] ?? 0);
        $pol['open_time']         = $lol['open_time']  ?? '';
        $pol['close_time']        = $lol['close_time'] ?? '';
        $pol['is_currently_open'] = isRestaurantCurrentlyOpen($lol['open_time'] ?? '', $lol['close_time'] ?? '') ? 1 : 0;
        $pol['list_amount']       = floatval($lol['list_amount']);
        $pol['is_sponsored']      = floatval($lol['list_amount']) > 0;
        $pol['rest_services']     = !empty($lol['services'])       ? explode(',', $lol['services'])       : [];
        $pol['rest_lats']         = $lol['lats'];
        $pol['rest_longs']        = $lol['longs'];
        $pol['delivery_types']    = !empty($lol['delivery_types']) ? explode(',', $lol['delivery_types']) : [];
        $pol['rest_catid']        = !empty($lol['catid'])          ? explode(',', $lol['catid'])          : [];

        // Facilities from batch map (no individual queries)
        $fids_raw                 = !empty($lol['facility_ids']) ? explode(',', $lol['facility_ids']) : [];
        $pol['rest_facility_ids'] = $fids_raw;
        $pol['rest_facilities']   = [];
        foreach ($fids_raw as $fid) {
            $fid = intval($fid);
            if (isset($facility_detail_map[$fid])) {
                $pol['rest_facilities'][] = $facility_detail_map[$fid];
            }
        }

        // Coupon from batch map
        $cd = intval($lol['coupon_display'] ?? 0);
        if ($cd > 0 && isset($coupon_map[$cd])) {
            $pol['cou_title']    = $coupon_map[$cd]['ctitle'];
            $pol['cou_subtitle'] = $coupon_map[$cd]['subtitle'];
        } else {
            $pol['cou_title']    = '';
            $pol['cou_subtitle'] = '';
        }

        $pol['rest_dcharge']       = $lol['dcharge'];
        $pol['rest_morder']        = $lol['morder'];
        $pol['rest_sdesc']         = $lol['sdesc'];
        $pol['delivery_radius_km'] = number_format($radiusKm, 2, '.', '');
        $pol['rest_distance']      = number_format($distKm,   2, '.', '') . ' Kms';
        $pol['IS_FAVOURITE']       = isset($fav_map[$rid]) ? 1 : 0;

        $result[] = $pol;
    }

    return $result;
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// INPUT PARSING & VALIDATION
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$input = json_decode(file_get_contents('php://input'), true);
if (empty($input)) $input = $_POST;

// Required fields
$uid_raw = isset($input['uid'])   ? $input['uid']   : null;
$lat_raw = isset($input['lats'])  ? $input['lats']  : null;
$lng_raw = isset($input['longs']) ? $input['longs'] : null;

if ($uid_raw === null || $lat_raw === null || $lat_raw === '' ||
    $lng_raw === null || $lng_raw === '') {
    echo json_encode([
        "ResponseCode" => "401",
        "Result"       => "false",
        "ResponseMsg"  => "Something Went wrong try again!",
    ]);
    exit;
}

$uid  = intval($uid_raw);
$lats = floatval($lat_raw);
$longs = floatval($lng_raw);

// Phase 2 (JWT rollout): if a valid token is present, its uid takes priority
// over the body-derived uid above (which remains the fallback, unchanged).
$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['uid'])) {
    $uid = intval($jwt_claims['uid']);
}

// Optional filter fields (escaped for safe interpolation)
$service_type  = isset($input['service_type'])  ? $mysqli->real_escape_string(trim($input['service_type']))  : '';
$delivery_type = isset($input['delivery_type']) ? $mysqli->real_escape_string(trim($input['delivery_type'])) : '';
$catid_filter  = isset($input['catid'])         ? $mysqli->real_escape_string(trim($input['catid']))         : '';
$facility_id   = isset($input['facility_id'])   ? $mysqli->real_escape_string(trim($input['facility_id']))   : '';

// Cursor for load-more pagination (null on first call)
$cursor = isset($input['cursor']) ? trim($input['cursor']) : null;

// App developer can pass `limit` to control how many restaurants load per page.
// e.g. limit=10, limit=20, limit=30. Capped at 50 to protect server load.
$per_page = isset($input['limit']) ? intval($input['limit']) : 10;
if ($per_page < 1)  $per_page = 10;
if ($per_page > 50) $per_page = 50;

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// STATIC DATA — Cache::remember() equivalent, 5-minute TTL
// Banners, categories, offers, and facilities change infrequently.
// Caching these saves 4 queries on every app load after the first.
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$static = fz_cache_remember('fz_home_static_v4', 300, function () use ($mysqli) {

    // Home Banners
    $banners = [];
    $br = $mysqli->query(
        "SELECT id, banner_img, title, subtitle, banner_type, type_id, external_link, display_order
         FROM tbl_home_banner WHERE status = 1
         ORDER BY display_order ASC, id DESC"
    );
    if ($br) {
        while ($row = $br->fetch_assoc()) {
            $banners[] = [
                'id'            => intval($row['id']),
                'img'           => $row['banner_img'],
                // Legacy key: app reads rest ID from `rid`
                'rid'           => ($row['banner_type'] === 'Restaurant' && intval($row['type_id']) > 0)
                                        ? intval($row['type_id']) : 0,
                'title'         => $row['title'] ?? '',
                'subtitle'      => $row['subtitle'] ?? '',
                'banner_type'   => $row['banner_type'] ?? 'None',
                'type_id'       => intval($row['type_id'] ?? 0),
                'external_link' => $row['external_link'] ?? '',
                'display_order' => intval($row['display_order'] ?? 0),
            ];
        }
    }

    // Categories
    $categories = [];
    $cr = $mysqli->query(
        "SELECT id, cat_name, cat_img FROM tbl_category WHERE cat_status = 1"
    );
    if ($cr) {
        while ($row = $cr->fetch_assoc()) {
            $categories[] = ['id' => $row['id'], 'title' => $row['cat_name'], 'cat_img' => $row['cat_img']];
        }
    }

    // Home Offers — LEFT JOIN replaces per-offer restaurant lookup (eager loading)
    $offers = [];
    $or = $mysqli->query(
        "SELECT ho.id, ho.title, ho.subtitle, ho.discount_text, ho.offer_img,
                ho.offer_type, ho.type_id, ho.external_link, ho.display_order,
                rd.id AS r_id, rd.title AS r_title, rd.rimg,
                rd.landmark, rd.rate, rd.dtime, rd.rstatus
         FROM tbl_home_offer ho
         LEFT JOIN rest_details rd
             ON rd.id = ho.type_id AND ho.offer_type = 'Restaurant' AND rd.status = 1
         WHERE ho.status = 1 AND ho.rest_ids IS NOT NULL AND ho.rest_ids != ''
         ORDER BY ho.display_order ASC, ho.id DESC"
    );
    if ($or) {
        while ($offer = $or->fetch_assoc()) {
            $item = [
                'id'            => intval($offer['id']),
                'title'         => $offer['title'],
                'subtitle'      => $offer['subtitle'] ?? '',
                'discount_text' => $offer['discount_text'] ?? '',
                'offer_img'     => $offer['offer_img'],
                'offer_type'    => $offer['offer_type'],
                'type_id'       => $offer['type_id'] ? intval($offer['type_id']) : null,
                'external_link' => $offer['external_link'] ?? null,
                'display_order' => intval($offer['display_order']),
            ];
            if ($offer['offer_type'] === 'Restaurant' && !empty($offer['r_id'])) {
                $item['restaurant_data'] = [
                    'rest_id'            => intval($offer['r_id']),
                    'rest_title'         => $offer['r_title'],
                    'rest_img'           => $offer['rimg'],
                    'rest_logo'          => null,
                    'rest_address'       => $offer['landmark'],
                    'rest_rating'        => $offer['rate'],
                    'rest_delivery_time' => $offer['dtime'],
                    'rest_is_open'       => intval($offer['rstatus']),
                ];
            }
            $offers[] = $item;
        }
    }

    // Facilities (with restaurant association)
    $facilities = [];
    $fr = $mysqli->query(
        "SELECT f.id, f.title, f.img,
            COALESCE(f.restaurant_id,
                (SELECT rd2.id FROM rest_details rd2
                 WHERE rd2.status = 1 AND FIND_IN_SET(f.id, rd2.facility_ids) > 0
                 ORDER BY rd2.id ASC LIMIT 1)) AS restaurant_id,
            COALESCE(rd.title,
                (SELECT rd3.title FROM rest_details rd3
                 WHERE rd3.status = 1 AND FIND_IN_SET(f.id, rd3.facility_ids) > 0
                 ORDER BY rd3.id ASC LIMIT 1)) AS restaurant_name,
            COALESCE(rd.rimg,
                (SELECT rd4.rimg FROM rest_details rd4
                 WHERE rd4.status = 1 AND FIND_IN_SET(f.id, rd4.facility_ids) > 0
                 ORDER BY rd4.id ASC LIMIT 1)) AS restaurant_img
        FROM tbl_facility f
        LEFT JOIN rest_details rd ON rd.id = f.restaurant_id AND rd.status = 1
        WHERE f.status = 1
        ORDER BY f.title ASC"
    );
    if ($fr) {
        while ($row = $fr->fetch_assoc()) {
            if (intval($row['restaurant_id']) <= 0) continue;
            $facilities[] = [
                'id'              => $row['id'],
                'title'           => $row['title'],
                'img'             => $row['img'],
                'restaurant_id'   => intval($row['restaurant_id']),
                'restaurant_name' => $row['restaurant_name'],
                'restaurant_img'  => $row['restaurant_img'],
            ];
        }
    }

    return [
        'banners'    => $banners,
        'categories' => $categories,
        'offers'     => $offers,
        'facilities' => $facilities,
    ];
});

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// RESTAURANT FILTER CLAUSES
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$f_service  = $service_type  ? " AND FIND_IN_SET('$service_type',  services)       > 0" : '';
$f_deltype  = $delivery_type ? " AND FIND_IN_SET('$delivery_type', delivery_types) > 0" : '';
$f_cat      = $catid_filter  ? " AND FIND_IN_SET('$catid_filter',  catid)          > 0" : '';
$f_facility = $facility_id   ? " AND FIND_IN_SET('$facility_id',   facility_ids)   > 0" : '';
$all_filters = $f_service . $f_deltype . $f_cat . $f_facility;

// Distance expression reused in multiple queries
$dist_expr = "(((ACOS(SIN(($lats*PI()/180))*SIN((`lats`*PI()/180))
    +COS(($lats*PI()/180))*COS((`lats`*PI()/180))*COS((($longs-`longs`)*PI()/180)))
    )*180/PI())*60*1.1515*1.609344)";

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// PHASE 1a — Lightweight distance scan
// Selects only id + distance + radius fields (no heavy columns).
// Ordered by sponsored rank then distance — same ordering as original.
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$p1_res = $mysqli->query(
    "SELECT id, list_amount, lats, longs, delivery_radius_km, dradius,
            $dist_expr AS distance
     FROM rest_details
     WHERE status = 1 $all_filters
     ORDER BY list_amount DESC, distance ASC"
);
if (!$p1_res) {
    echo json_encode(["ResponseCode" => "500", "Result" => "false", "ResponseMsg" => "Database error."]);
    exit;
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// PHASE 1b — Batch menu-item existence check (1 query replaces N queries)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$rids_with_menu = [];
$menu_res = $mysqli->query("SELECT DISTINCT rid FROM menu_item WHERE status = 1");
if ($menu_res) {
    while ($r = $menu_res->fetch_assoc()) {
        $rids_with_menu[intval($r['rid'])] = true;
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// BUILD ELIGIBLE ORDERED ID LIST (PHP-level radius + menu filter)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$eligible_ids  = [];  // ordered list of IDs
$eligible_meta = [];  // ['rid' => ['distance' => x, 'radius' => y]]

while ($row = $p1_res->fetch_assoc()) {
    $rid      = intval($row['id']);
    $distKm   = floatval($row['distance']);
    $radiusKm = zr_get_delivery_radius_km($row);

    if (!isset($rids_with_menu[$rid]))                         continue; // skip: no active menu
    if (!zr_is_within_radius_by_distance($distKm, $radiusKm)) continue; // skip: outside radius

    $eligible_ids[]      = $rid;
    $eligible_meta[$rid] = ['distance' => $distKm, 'radius' => $radiusKm];
}

$total_restaurants = count($eligible_ids);

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// CURSOR PAGINATION — slice current page from eligible list
// Equivalent to cursorPaginate(10) in Laravel.
//
// First call:  no `cursor` → offset 0, returns first 10 restaurants
// Load-more:   app sends `next_cursor` from previous response → next 10
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$offset      = decode_cursor($cursor);
$page_ids    = array_slice($eligible_ids, $offset, $per_page);
$next_offset = $offset + $per_page;
$has_more    = $next_offset < $total_restaurants;
$next_cursor = $has_more ? encode_cursor($next_offset) : null;

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// PHASE 2 — Batch detail fetch for current page (5 queries regardless of page size)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$restaurant_list = batch_fetch_restaurant_details($page_ids, $eligible_meta, $uid, $mysqli);

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// POPULAR RESTAURANTS — batch optimized (usually few, no pagination needed)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$pop_ids  = [];
$pop_meta = [];
$pop_res = $mysqli->query(
    "SELECT id, list_amount, lats, longs, delivery_radius_km, dradius,
            $dist_expr AS distance
     FROM rest_details
     WHERE status = 1 AND is_popular = 1 $all_filters
     ORDER BY list_amount DESC, distance ASC"
);
if ($pop_res) {
    while ($row = $pop_res->fetch_assoc()) {
        $rid      = intval($row['id']);
        $distKm   = floatval($row['distance']);
        $radiusKm = zr_get_delivery_radius_km($row);
        if (!isset($rids_with_menu[$rid]))                         continue;
        if (!zr_is_within_radius_by_distance($distKm, $radiusKm)) continue;
        $pop_ids[]       = $rid;
        $pop_meta[$rid]  = ['distance' => $distKm, 'radius' => $radiusKm];
    }
}
$popular_list = batch_fetch_restaurant_details($pop_ids, $pop_meta, $uid, $mysqli);

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// IMPORTANT RESTAURANT & ZIPPY CAFE — fetched together in one batch
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$special_id_map  = []; // ['important' => rid, 'zippy' => rid]
$special_meta    = [];

foreach (['important' => 'is_important = 1', 'zippy' => 'is_zippy_cafe = 1'] as $key => $cond) {
    $sp = $mysqli->query(
        "SELECT id, lats, longs, delivery_radius_km, dradius
         FROM rest_details WHERE $cond AND status = 1 LIMIT 1"
    );
    if ($sp && $sp->num_rows > 0) {
        $row      = $sp->fetch_assoc();
        $rid      = intval($row['id']);
        $distKm   = zr_haversine_distance_km($row['lats'], $row['longs'], $lats, $longs);
        $radiusKm = zr_get_delivery_radius_km($row);
        if ($distKm !== null
            && zr_is_within_radius_by_distance($distKm, $radiusKm)
            && isset($rids_with_menu[$rid])
        ) {
            $special_id_map[$key]  = $rid;
            $special_meta[$rid]    = ['distance' => $distKm, 'radius' => $radiusKm];
        }
    }
}

// One batch call for both special restaurants
$important_rest  = null;
$zippy_cafe_rest = null;
if (!empty($special_id_map)) {
    $special_ids_list = array_values($special_id_map);
    $built_specials   = batch_fetch_restaurant_details($special_ids_list, $special_meta, $uid, $mysqli);
    $idx = 0;
    foreach ($special_id_map as $key => $rid) {
        if ($key === 'important') $important_rest  = $built_specials[$idx] ?? null;
        if ($key === 'zippy')     $zippy_cafe_rest = $built_specials[$idx] ?? null;
        $idx++;
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// USER WALLET — user-specific, not cacheable
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$wallet = 0;
if ($uid > 0) {
    $wq = $mysqli->query("SELECT wallet FROM tbl_user WHERE id = $uid LIMIT 1");
    if ($wq && $wq->num_rows > 0) {
        $wallet = floatval($wq->fetch_assoc()['wallet'] ?? 0);
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// APP SETTINGS — already loaded by restconfig.php as $set (no extra query)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$main_data = [
    'id'       => $set['id'],
    'webname'  => $set['webname'],
    'weblogo'  => $set['weblogo'],
    'timezone' => $set['timezone'],
    'currency' => $set['currency'],
    'wname'    => $set['wname'],
    'pstore'   => $set['pstore'],
    'pdboy'    => $set['pdboy'],
    'one_key'  => $set['one_key'],
    'one_hash' => $set['one_hash'],
    'd_key'    => $set['d_key'],
    'd_hash'   => $set['d_hash'],
    'scredit'  => $set['scredit'],
    'rcredit'  => $set['rcredit'],
    'is_dmode' => $set['is_dmode'],
    'is_tax'   => $set['is_tax'],
    'tax'      => ($set['is_tax'] == 1) ? $set['tax'] : 0,
    's_note'   => $set['s_note'],
    'note'     => $set['note'],
    'is_tip'   => $set['is_tip'],
    'tip'      => $set['tip'],
];

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// FACILITY FILTER LABEL (for response meta)
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

$filtered_facility_name = 'All Facilities';
if ($facility_id !== '') {
    $fn = $mysqli->query(
        "SELECT title FROM tbl_facility WHERE id = " . intval($facility_id) . " LIMIT 1"
    );
    if ($fn && $fn->num_rows > 0) {
        $filtered_facility_name = $fn->fetch_assoc()['title'];
    }
}

// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
// BUILD FINAL RESPONSE
// ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

if ($total_restaurants > 0) {

    $returnArr = [
        "ResponseCode" => "200",
        "Result"       => "true",
        "ResponseMsg"  => "Home Data Get Successfully!",
        "HomeData"     => [
            // Static / cached sections
            'Banner'              => $static['banners'],
            'Catlist'             => $static['categories'],
            'HomeOffers'          => $static['offers'],
            'FacilityList'        => $static['facilities'],

            // Special pinned restaurants
            'ImportantRestaurant' => $important_rest,
            'ZippyCafe'           => $zippy_cafe_rest,

            // App config (from $set already in memory)
            'Main_Data'           => $main_data,
            'wallet'              => $wallet,

            // Paginated restaurant list (current page only)
            'restuarant_data'     => $restaurant_list,

            // Popular restaurants (all, usually few)
            'popular_restuarant'  => $popular_list,

            // ── Cursor pagination block (new) ────────────────────────────
            // App reads next_cursor and sends it as `cursor` on next request.
            // has_more: false means no more pages → stop infinite scroll.
            'pagination' => [
                'per_page'          => $per_page,
                'current_offset'    => $offset,
                'total_restaurants' => $total_restaurants,
                'has_more'          => $has_more,
                'next_cursor'       => $next_cursor,  // null when last page reached
            ],

            // Filter state meta (backward-compatible keys preserved)
            'service_filter_applied'       => $service_type  !== '' ? 'yes' : 'no',
            'filtered_service'             => $service_type  !== '' ? $service_type  : 'All Services',
            'delivery_type_filter_applied' => $delivery_type !== '' ? 'yes' : 'no',
            'filtered_delivery_type'       => $delivery_type !== '' ? $delivery_type : 'All Types',
            'category_filter_applied'      => $catid_filter  !== '' ? 'yes' : 'no',
            'filtered_category'            => $catid_filter  !== '' ? $catid_filter  : 'All Categories',
            'facility_filter_applied'      => $facility_id   !== '' ? 'yes' : 'no',
            'filtered_facility'            => $filtered_facility_name,
        ],
    ];

} else {

    // Build a descriptive error message matching the original behaviour
    $parts = [];
    if ($service_type  !== '') $parts[] = $service_type  . ' service';
    if ($delivery_type !== '') $parts[] = $delivery_type . ' delivery type';
    if ($catid_filter  !== '') $parts[] = 'category ID ' . $catid_filter;
    if ($facility_id   !== '') $parts[] = $filtered_facility_name . ' facility';

    $msg = !empty($parts)
        ? 'Sorry! No restaurants available with ' . implode(' and ', $parts) . ' in this location!'
        : 'Sorry Not Deliver On This Location!!!';

    $returnArr = ["ResponseCode" => "401", "Result" => "false", "ResponseMsg" => $msg];
}

echo json_encode($returnArr);
