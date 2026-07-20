<?php 
// Enable error reporting for debugging (disable in production)
error_reporting(E_ALL);
ini_set('display_errors', 0); // Don't display errors in output
ini_set('log_errors', 1); // Log errors to file

// Set JSON header first
header('Content-type: application/json');

// Try to include database connection
try {
    require 'db.php';
    require dirname(dirname(__FILE__)) . '/include/jwt_helper.php';

    // Check if mysqli connection exists
    if(!isset($mysqli) || $mysqli->connect_error) {
        throw new Exception("Database connection failed");
    }
} catch (Exception $e) {
    echo json_encode(array(
        "ResponseCode" => "500",
        "Result" => "false",
        "ResponseMsg" => "Database connection error. Please make sure XAMPP MySQL is running.",
        "Error" => $e->getMessage()
    ));
    exit;
}

// Support both JSON and POST form data
$data = json_decode(file_get_contents('php://input'), true);
if($data === null || empty($data)) {
    $data = $_POST;
}

$jwt_claims = validateJwtOptional();
if ($jwt_claims !== null && !empty($jwt_claims['rest_id'])) {
    $rest_id = $mysqli->real_escape_string((string) $jwt_claims['rest_id']);
} else {
    $rest_id = isset($data['rest_id']) ? $mysqli->real_escape_string($data['rest_id']) : '';
}

if($rest_id == '')
{
    $returnArr = array(
        "ResponseCode" => "401",
        "Result" => "false",
        "ResponseMsg" => "Restaurant ID is required!"
    );
}
else 
{
    try {
        // Verify restaurant exists
        $rest_check = $mysqli->query("SELECT id FROM rest_details WHERE id = ".$rest_id." AND status = 1");
        
        if(!$rest_check) {
            throw new Exception("Database query failed: " . $mysqli->error);
        }
        
        if($rest_check->num_rows == 0)
        {
            $returnArr = array(
                "ResponseCode" => "401",
                "Result" => "false",
                "ResponseMsg" => "Invalid restaurant or restaurant is inactive!"
            );
        }
        else
        {
            // Get categories for this restaurant
            $categories_query = $mysqli->query("SELECT id, title FROM rest_cat WHERE rid = ".$rest_id." AND status = 1 ORDER BY title ASC");
            
            if(!$categories_query) {
                throw new Exception("Categories query failed: " . $mysqli->error);
            }
            
            $categories_list = array();
            
            if($categories_query->num_rows > 0)
            {
                while($category = $categories_query->fetch_assoc())
                {
                    $categories_list[] = array(
                        "category_id" => $category['id'],
                        "category_name" => $category['title']
                    );
                }
            }
            
            $returnArr = array(
                "CategoryList" => $categories_list,
                "total_categories" => count($categories_list),
                "ResponseCode" => "200",
                "Result" => "true",
                "ResponseMsg" => "Categories retrieved successfully!"
            );
        }
    } catch (Exception $e) {
        $returnArr = array(
            "ResponseCode" => "500",
            "Result" => "false",
            "ResponseMsg" => "Server error occurred",
            "Error" => $e->getMessage()
        );
    }
}

echo json_encode($returnArr);
?>
