<?php
require 'include/restconfig.php';
require 'include/Resteggy.php';

$product_id = $_POST['id'];
$ptitle = $mysqli->real_escape_string($_POST['title']);
$menuid = $_POST['menuid'];
$price = $_POST['price'];
$is_veg = $_POST['veg'];
$rest_id = $sdata["id"];
$addon = $_POST['addon'];
$getpop = $mysqli->query("SELECT id,title FROM `addon_cat` where id IN(".$addon.")")->fetch_assoc();
$itemlist = $mysqli->query("SELECT * FROM `addon_item` where addid=".$getpop["id"]."");
?>
<h4><?php echo $getpop['title'];?></h4>
<div class="row">
<?php 
while($row = $itemlist->fetch_assoc())
{
?>
<div class="col-xs-12 col-md-12 col-lg-12 d-flex">
<div class="col-xs-8 col-md-8 col-lg-8 p-0">
<INPUT TYPE='radio' NAME='option' VALUE='<?php echo $row['id'];?>'> <?php echo $row['title'];?> </div>
<div class="col-xs-4 col-md-4 col-lg-4 text-right">
<div class="float-end text-primary"><?php echo $row['price'].$set['currency'];?></div>
</div>
</div>
<?php } ?>
<div class="text-center col-xs-12 col-md-12 col-lg-12 mb-3 mt-3">
<button class="btn btn-success nextstep" data-id="<?php echo $product_id;?>">Next Step</button>
</div>
</div>


