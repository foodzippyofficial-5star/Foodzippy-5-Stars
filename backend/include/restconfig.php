<?php
if (session_status() == PHP_SESSION_NONE) {
    session_start();
}

// XAMPP Default: username=root, password=empty
$mysqli = new mysqli("localhost", "root", "", "foodzippy__db");

// Check if connection was successful
if ($mysqli->connect_error) {
    die("<h2 style='color:red;'>❌ Database Connection Error</h2>" .
        "<p><strong>Error:</strong> " . $mysqli->connect_error . "</p>" .
        "<p><strong>Troubleshooting:</strong></p>" .
        "<ul>
            <li>Make sure MySQL is <strong>running</strong> in XAMPP</li>
            <li>Make sure database '<strong>foodzippy__db</strong>' exists in phpMyAdmin</li>
            <li>Make sure all tables were imported successfully</li>
        </ul>" .
        "<p><a href='http://localhost/phpmyadmin'>Open phpMyAdmin</a></p>");
}

$mysqli->set_charset("utf8mb4");

// Get settings with error handling
$settingsResult = $mysqli->query("SELECT * FROM `tbl_setting`");
if (!$settingsResult) {
    die("<h2 style='color:red;'>❌ Settings Table Error</h2>" .
        "<p><strong>Error:</strong> " . $mysqli->error . "</p>" .
        "<p>Please make sure the database tables were imported correctly in phpMyAdmin</p>");
}

$set = $settingsResult->fetch_assoc();
if (!$set) {
    die("<h2 style='color:red;'>❌ No settings found</h2>" .
        "<p>Please import the database SQL file in phpMyAdmin</p>");
}

date_default_timezone_set($set['timezone']);
if(isset($_SESSION['ltype']))
{
if($_SESSION['ltype'] == 'Restaurant')
{
	$sdata = $mysqli->query("select * from rest_details where email='".$_SESSION['uname']."'")->fetch_assoc();
}
}
$mainResult = $mysqli->query("SELECT * FROM `tbl_sitoy`");
$main = $mainResult ? $mainResult->fetch_assoc() : array();
	
?>