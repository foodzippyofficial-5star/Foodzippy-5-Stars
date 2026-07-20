<?php
require 'include/restconfig.php';
require 'include/Resteggy.php';

$id = $_POST["id"];
$addonitemid = $_POST['addonitemid'];
$catlist  = $mysqli->query("SELECT id,title,atype,limits,reqs FROM `addcat_cat` where addid=".$addonitemid." and status=1");
?>

<div class="row">

<?php 
while($row = $catlist->fetch_assoc())
{
	
	$itemlist  = $mysqli->query("SELECT title,price,id FROM `addoncat_item` where addid=".$row["id"]." and status=1");
?>
<h4><?php echo $row['title'];?></h4>
<div class="<?php echo ($row['atype']==0) ? 'checkbox-group' : 'radio-group';?>  <?php echo ($row['reqs']==1) ? 'required' : 'optional';?> col-xs-12 col-md-12 col-lg-12 p-0" <?php if($row['atype']==0) { ?> data-limit="<?php echo ($row['limits'] == 0) ? $itemlist->num_rows : $row['limits']; } ?>">
<?php
while($item = $itemlist->fetch_assoc())
{
?>
<div class="col-xs-12 col-md-12 col-lg-12 d-flex p-0">
<div class="col-xs-8 col-md-8 col-lg-8 p-0">
<INPUT TYPE="<?php echo ($row['atype']==0) ? 'checkbox' : 'radio';?>" NAME='<?php echo ($row['atype']==0) ? 'option'.$row['id'].'[]' : 'option'.$row['id'];?>' VALUE='<?php echo $item['id'];?>'> <?php echo $item['title'];?> 

</div>
<div class="col-xs-4 col-md-4 col-lg-4 text-right">
<div class="float-end text-primary"><?php echo $item['price'].$set['currency'];?></div>
</div>
</div>
<?php } 
?>
<?php echo ($row['reqs']==1) ? '<div class="error-message"></div>' : '';?>
</div>
<?php 
} ?>



<div class="text-center col-xs-12 col-md-12 col-lg-12 mb-3">
<button class="btn btn-success finalsubmit" data-id="<?php echo $id;?>" data-addonitem ="<?php echo $addonitemid;?>">Submit</button>
</div>
</div>


