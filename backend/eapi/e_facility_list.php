<?php
require dirname(dirname(__FILE__)).'/include/restconfig.php';

header('Content-type: application/json');

$data = json_decode(file_get_contents('php://input'), true);

// Fetch all active facilities
$facility_query = $mysqli->query("
    SELECT f.*, rd.title as mapped_restaurant_name, rd.rimg as mapped_restaurant_img, rd.status as mapped_restaurant_status
    FROM tbl_facility f
    LEFT JOIN rest_details rd ON rd.id = f.restaurant_id
    WHERE f.status = 1
    ORDER BY f.title ASC
");

if($facility_query && $facility_query->num_rows > 0)
{
    $facilities = array();
    
    while($facility = $facility_query->fetch_assoc())
    {
        // Count how many restaurants have this facility
        $rest_count_query = $mysqli->query("
            SELECT COUNT(*) as count 
            FROM rest_details 
            WHERE status = 1 
            AND FIND_IN_SET('".$facility['id']."', facility_ids) > 0
        ");
        
        $rest_count = $rest_count_query ? $rest_count_query->fetch_assoc()['count'] : 0;

        // For app redirection, expose one primary mapped restaurant for each facility.
        $mapped_restaurant_id = intval($facility['restaurant_id']);
        $mapped_restaurant_name = $facility['mapped_restaurant_name'];
        $mapped_restaurant_img = $facility['mapped_restaurant_img'];

        // Backward-compatibility fallback if restaurant_id is not set yet.
        if($mapped_restaurant_id <= 0)
        {
            $mapped_rest_query = $mysqli->query("\
                SELECT id, title, rimg \
                FROM rest_details \
                WHERE status = 1 \
                AND FIND_IN_SET('".$facility['id']."', facility_ids) > 0 \
                ORDER BY id ASC \
                LIMIT 1\
            ");

            if($mapped_rest_query && $mapped_rest_query->num_rows > 0)
            {
                $mapped_rest = $mapped_rest_query->fetch_assoc();
                $mapped_restaurant_id = intval($mapped_rest['id']);
                $mapped_restaurant_name = $mapped_rest['title'];
                $mapped_restaurant_img = $mapped_rest['rimg'];
            }
        }

        // Skip facilities with no active restaurant mapping.
        if($mapped_restaurant_id <= 0) {
            continue;
        }
        
        $facility_item = array(
            "id" => (int)$facility['id'],
            "title" => $facility['title'],
            "img" => $facility['img'],
            "status" => (int)$facility['status'],
            "restaurant_count" => (int)$rest_count,
            "restaurant_id" => $mapped_restaurant_id,
            "restaurant_name" => $mapped_restaurant_name,
            "restaurant_img" => $mapped_restaurant_img,
            "created_at" => $facility['created_at'],
            "updated_at" => $facility['updated_at']
        );
        
        $facilities[] = $facility_item;
    }
    
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "Facilities fetched successfully!",
        "TotalFacilities" => count($facilities),
        "Facilities" => $facilities
    );
}
else
{
    $returnArr = array(
        "ResponseCode" => "200",
        "Result" => "true",
        "ResponseMsg" => "No facilities found!",
        "TotalFacilities" => 0,
        "Facilities" => []
    );
}

echo json_encode($returnArr);
?>
