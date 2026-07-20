<?php
/**
 * PHP EXECUTION TEST FILE
 * Upload this to your live server in the sapi/ folder
 * Then access: http://zippy.truebasket.in/sapi/test_php_execution.php
 * 
 * EXPECTED RESULT: You should see JSON output below
 * PROBLEM: If you see this PHP code instead of JSON, PHP is not executing
 */

// Set JSON header
header('Content-Type: application/json');

// Get server information
$server_info = array(
    'status' => 'PHP is working!',
    'timestamp' => date('Y-m-d H:i:s'),
    'php_version' => phpversion(),
    'server_software' => $_SERVER['SERVER_SOFTWARE'] ?? 'Unknown',
    'document_root' => $_SERVER['DOCUMENT_ROOT'] ?? 'Unknown',
    'script_filename' => $_SERVER['SCRIPT_FILENAME'] ?? 'Unknown',
    'php_sapi' => php_sapi_name(),
    'loaded_extensions' => get_loaded_extensions(),
    'apache_modules' => function_exists('apache_get_modules') ? apache_get_modules() : 'Not available (not Apache or no access)',
    'htaccess_test' => 'If you can see this JSON, .htaccess is working correctly'
);

// Output JSON
echo json_encode($server_info, JSON_PRETTY_PRINT);

// Instructions
?>
<!--
INSTRUCTIONS:
1. Upload this file to: /sapi/test_php_execution.php
2. Access: http://zippy.truebasket.in/sapi/test_php_execution.php
3. Check the result:

   ✅ SUCCESS: You see JSON output with server info
   ❌ FAILURE: You see this PHP code or HTML

IF YOU SEE FAILURE:
- Contact your hosting provider
- Ask them to check if .htaccess is enabled (AllowOverride All)
- Ask them what PHP handler your server uses
- Share the PHP handler name with me

IF YOU SEE SUCCESS:
- Your API should work now!
- Test your actual API: http://zippy.truebasket.in/sapi/store_login.php
-->
