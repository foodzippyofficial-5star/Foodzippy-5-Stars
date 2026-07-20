<?php
/**
 * JWT authentication helper — Phase 1 (issuance) + Phase 2 (optional validation).
 *
 * Design goal: never break an existing API or the currently-live mobile app.
 * - generateJwt() is purely additive — used only by login endpoints to issue
 *   a token alongside the existing response fields.
 * - validateJwtOptional() NEVER throws and NEVER forces a request to fail.
 *   If no Authorization header is present (every currently-installed app
 *   instance today), it simply returns null and the caller falls back to
 *   whatever it already does (e.g. trusting body-supplied uid). Only once
 *   an API explicitly chooses to require a valid token (a future, separate
 *   decision — Phase 3) would a missing/invalid token actually block a request.
 */

require_once dirname(__FILE__) . '/../vendor/autoload.php';

use Firebase\JWT\JWT;
use Firebase\JWT\Key;

// Server-side-only signing secret. Never sent to or read by the client.
// TODO before scaling this to a multi-server production deployment: move to
// an environment variable so it's not baked into the repo.
if (!defined('JWT_SECRET_KEY')) {
    define('JWT_SECRET_KEY', 'fz_9k2m$Lp7Qx!Rt4Wv8Zc3Nb6Jh1Yd5Ge0Ss@Foodzippy2026');
    define('JWT_ISSUER', 'foodzippy-api');
    define('JWT_DEFAULT_TTL_SECONDS', 30 * 24 * 60 * 60); // 30 days — matches typical "stay logged in" mobile app UX
}

/**
 * Issue a signed JWT. Called only by login endpoints.
 *
 * @param array $claims  e.g. ['uid' => 123, 'role' => 'customer']
 * @param int   $ttlSeconds
 * @return string
 */
if (!function_exists('generateJwt')) {
    function generateJwt(array $claims, $ttlSeconds = JWT_DEFAULT_TTL_SECONDS)
    {
        $now = time();
        $payload = array_merge($claims, [
            'iss' => JWT_ISSUER,
            'iat' => $now,
            'exp' => $now + $ttlSeconds,
        ]);

        return JWT::encode($payload, JWT_SECRET_KEY, 'HS256');
    }
}

/**
 * Read the Authorization header from the current request, tolerant of
 * different server/SAPI configurations (Apache mod_php, PHP-FPM, etc.).
 *
 * @return string|null  Raw header value, or null if not present.
 */
if (!function_exists('getAuthorizationHeader')) {
    function getAuthorizationHeader()
    {
        if (isset($_SERVER['HTTP_AUTHORIZATION'])) {
            return trim($_SERVER['HTTP_AUTHORIZATION']);
        }

        if (isset($_SERVER['REDIRECT_HTTP_AUTHORIZATION'])) {
            return trim($_SERVER['REDIRECT_HTTP_AUTHORIZATION']);
        }

        if (function_exists('getallheaders')) {
            $headers = getallheaders();
            foreach ($headers as $key => $value) {
                if (strcasecmp($key, 'Authorization') === 0) {
                    return trim($value);
                }
            }
        }

        return null;
    }
}

/**
 * Optional, non-breaking JWT validation. Returns the decoded claims array if
 * a valid Bearer token is present, or null in every other case (missing
 * header, malformed token, expired token, bad signature) — it never throws
 * and never terminates the script. Callers are expected to fall back to
 * their existing (legacy) identity handling when this returns null.
 *
 * @return array|null
 */
if (!function_exists('validateJwtOptional')) {
    function validateJwtOptional()
    {
        $header = getAuthorizationHeader();
        if (empty($header)) {
            return null;
        }

        if (stripos($header, 'Bearer ') !== 0) {
            return null;
        }

        $token = trim(substr($header, 7));
        if ($token === '') {
            return null;
        }

        try {
            $decoded = JWT::decode($token, new Key(JWT_SECRET_KEY, 'HS256'));
            return (array) $decoded;
        } catch (\Throwable $e) {
            // Expired, malformed, wrong signature, etc. — treat exactly like
            // "no token provided" rather than failing the request.
            return null;
        }
    }
}
