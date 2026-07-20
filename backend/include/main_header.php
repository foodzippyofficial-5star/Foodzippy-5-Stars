<?php 
require 'restconfig.php';
require 'Resteggy.php';
?>
<!DOCTYPE html>
<html lang="en" class="h-100">



<head>
    <meta charset="utf-8">
    <meta http-equiv="X-UA-Compatible" content="IE=edge">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <meta name="referrer" content="no-referrer">
    <title><?php echo $set['webname'];?> - Restaurant Admin Panel </title>
    <!-- Favicon icon -->
    <link rel="icon" type="image/png" sizes="16x16" href="<?php echo $set['weblogo'];?>">
	<link rel="stylesheet" href="vendor/sanket/css/sanket.css">
	<link href="vendor/sanhubai/dist/css/sanhubai.css" rel="stylesheet">
    <link href="ramkabhai/ramkabhai.css" rel="stylesheet">
	<link href="vendor/lightwall/css/lightwall.css" rel="stylesheet">
	 <link href="vendor/manuram/css/manuram.css" rel="stylesheet">
<link href="rainwire/rainwire.css" rel="stylesheet" type="text/css">
<link href="swiggum/swiggum.css" rel="stylesheet" type="text/css">
<link href="vendor/jumka/jumka.css" rel="stylesheet">
<!-- Foodzippy Modern Theme Override -->
<link href="foodzippy-modern.css" rel="stylesheet" />
<style>
.fa { font-style: normal !important; }
.fa::before { display: inline-block; }
/* Icon definitions — covers all FA icons used in dashboard & pages */
.fa-eye::before            { content: "👁"; }
.fa-map-pin::before        { content: "📍"; }
.fa-trash::before          { content: "🗑"; }
.fa-plus::before           { content: "➕"; }
.fa-edit::before           { content: "✏"; }
.fa-star::before           { content: "⭐"; }
.fa-home::before           { content: "🏠"; }
.fa-list-alt::before       { content: "📋"; }
.fa-bars::before           { content: "☰"; }
.fa-first-order::before    { content: "📦"; }
.fa-check::before          { content: "✔"; }
.fa-window-close::before   { content: "✖"; }
.fa-motorcycle::before     { content: "🏍"; }
.fa-image::before          { content: "🖼"; }
.fa-tag::before            { content: "🏷"; }
.fa-question-circle::before{ content: "❓"; }
.fa-users::before          { content: "👥"; }
.fa-file::before           { content: "📄"; }
.fa-cutlery::before        { content: "🍴"; }
.fa-arrow-right::before    { content: "→"; }
.fa-wallet::before         { content: "👛"; }
.fa-search::before         { content: "🔍"; }
.fa-bell::before           { content: "🔔"; }
.fa-cog::before            { content: "⚙"; }
.fa-times::before          { content: "✕"; }
.fa-sign-out::before       { content: "⎋"; }
</style>
</head>