<?php
session_start();
$_SESSION['ltype'] = 'Restaurant';
$_SESSION['sid'] = 14;
$_GET['id'] = 8;
include 'subscription_invoice.php';
?>
