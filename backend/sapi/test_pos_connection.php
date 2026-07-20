<?php
/**
 * POS API Diagnostic Test
 * Use this to troubleshoot 500 errors
 * URL: http://localhost:8080/web.foodzippy.co/sapi/test_pos_connection.php
 */

header('Content-type: application/json');
error_reporting(E_ALL);
ini_set('display_errors', 1);

$tests = array();
$all_passed = true;

// Test 1: Check if db.php file exists
$tests[] = array(
    "test" => "db.php file exists",
    "result" => file_exists(__DIR__ . '/db.php') ? "PASS" : "FAIL",
    "message" => file_exists(__DIR__ . '/db.php') ? "db.php found" : "db.php file is missing!"
);

// Test 2: Try to include db.php
try {
    require 'db.php';
    $tests[] = array(
        "test" => "db.php inclusion",
        "result" => "PASS",
        "message" => "db.php loaded successfully"
    );
} catch (Exception $e) {
    $tests[] = array(
        "test" => "db.php inclusion",
        "result" => "FAIL",
        "message" => "Error loading db.php: " . $e->getMessage()
    );
    $all_passed = false;
}

// Test 3: Check mysqli connection
if(isset($mysqli)) {
    if($mysqli->connect_error) {
        $tests[] = array(
            "test" => "MySQL connection",
            "result" => "FAIL",
            "message" => "Connection error: " . $mysqli->connect_error
        );
        $all_passed = false;
    } else {
        $tests[] = array(
            "test" => "MySQL connection",
            "result" => "PASS",
            "message" => "Connected to database successfully"
        );
        
        // Test 4: Check if rest_details table exists
        $table_check = $mysqli->query("SHOW TABLES LIKE 'rest_details'");
        if($table_check && $table_check->num_rows > 0) {
            $tests[] = array(
                "test" => "rest_details table",
                "result" => "PASS",
                "message" => "Table exists"
            );
            
            // Test 5: Count restaurants
            $count_result = $mysqli->query("SELECT COUNT(*) as total FROM rest_details WHERE status=1");
            if($count_result) {
                $count = $count_result->fetch_assoc();
                $tests[] = array(
                    "test" => "Active restaurants",
                    "result" => "PASS",
                    "message" => "Found " . $count['total'] . " active restaurant(s)"
                );
            } else {
                $tests[] = array(
                    "test" => "Active restaurants",
                    "result" => "FAIL",
                    "message" => "Query error: " . $mysqli->error
                );
                $all_passed = false;
            }
        } else {
            $tests[] = array(
                "test" => "rest_details table",
                "result" => "FAIL",
                "message" => "Table does not exist! Please import database."
            );
            $all_passed = false;
        }
        
        // Test 6: Check if rest_cat table exists
        $cat_table_check = $mysqli->query("SHOW TABLES LIKE 'rest_cat'");
        if($cat_table_check && $cat_table_check->num_rows > 0) {
            $tests[] = array(
                "test" => "rest_cat table",
                "result" => "PASS",
                "message" => "Table exists"
            );
            
            // Test 7: Count categories
            $cat_count_result = $mysqli->query("SELECT COUNT(*) as total FROM rest_cat WHERE status=1");
            if($cat_count_result) {
                $cat_count = $cat_count_result->fetch_assoc();
                $tests[] = array(
                    "test" => "Active categories",
                    "result" => "PASS",
                    "message" => "Found " . $cat_count['total'] . " active category(ies)"
                );
            } else {
                $tests[] = array(
                    "test" => "Active categories",
                    "result" => "FAIL",
                    "message" => "Query error: " . $mysqli->error
                );
                $all_passed = false;
            }
        } else {
            $tests[] = array(
                "test" => "rest_cat table",
                "result" => "FAIL",
                "message" => "Table does not exist! Please import database."
            );
            $all_passed = false;
        }
    }
} else {
    $tests[] = array(
        "test" => "MySQL connection",
        "result" => "FAIL",
        "message" => "\$mysqli variable not initialized in db.php"
    );
    $all_passed = false;
}

// Test 8: PHP version check
$php_version = phpversion();
$version_ok = version_compare($php_version, '7.0.0', '>=');
$tests[] = array(
    "test" => "PHP version",
    "result" => $version_ok ? "PASS" : "WARN",
    "message" => "PHP " . $php_version . ($version_ok ? " (OK)" : " (Recommend 7.4+)")
);

// Test 9: Required extensions
$extensions = array('mysqli', 'json', 'mbstring');
foreach($extensions as $ext) {
    $loaded = extension_loaded($ext);
    $tests[] = array(
        "test" => "Extension: " . $ext,
        "result" => $loaded ? "PASS" : "FAIL",
        "message" => $loaded ? "Loaded" : "Not loaded!"
    );
    if(!$loaded) $all_passed = false;
}

// Output results
$response = array(
    "overall_status" => $all_passed ? "ALL TESTS PASSED ✅" : "SOME TESTS FAILED ❌",
    "timestamp" => date('Y-m-d H:i:s'),
    "server" => $_SERVER['SERVER_SOFTWARE'] ?? 'Unknown',
    "tests" => $tests
);

echo json_encode($response, JSON_PRETTY_PRINT);
?>
