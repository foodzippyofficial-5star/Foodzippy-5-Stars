<?php

require 'include/restconfig.php';

$cat = $mysqli->query("SELECT * FROM `tbl_pos_order` where rest_id=".$sdata['id']."");
if($cat->num_rows !=0)
{
	while($row = $cat->fetch_assoc())
  {
	  ?>
	  <tr>
	  <td><p><?php echo $row['ptitle'];?><br><?php echo empty($row['addon']) ? : '( '.$row['addon'].' )';?></p></td>
	  <td><?php echo $row['price'].$set['currency'];?></td>
	  <td><input type="number" id="quantity_manage" width="5" value="<?php echo $row['quantity'];?>" min="1" style="width: 43px;" data-id="<?php echo $row['id'];?>"/></td>
	  <td class="delete_manage" style="cursor:pointer;" data-id="<?php echo $row['id'];?>"><i class="fa fa-trash text-danger"  ></i></td>
	  </tr>
	  <?php 
  }
}