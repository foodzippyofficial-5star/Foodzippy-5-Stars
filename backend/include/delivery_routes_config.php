<?php

if(!defined('GOOGLE_ROUTES_API_KEY')) {
    $key = getenv('GOOGLE_ROUTES_API_KEY');
    define('GOOGLE_ROUTES_API_KEY', $key ? trim($key) : 'AIzaSyC_Atv9XAJhhehbjEvruoQ8TJH3qozKSDw');
}
