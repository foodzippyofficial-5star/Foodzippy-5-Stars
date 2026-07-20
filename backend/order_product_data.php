<?php 

require 'include/restconfig.php';

$pid = $_POST['pid'];
$c = $mysqli->query("select * from tbl_porder where id=".$pid."")->fetch_assoc();
?>
<div style="display: flow-root;
    margin-bottom: 10px;">
<input type='button' id='btn' class="btn btn-primary text-right" value='Print Order' onclick='printDiv();' style="float:right;">
</div>


<div id="divprint">
<div style="border: 3px solid #dee2e6;
    padding: 10px;
    box-shadow: 2px 1px 1px 0px #dee2e6;
    margin-bottom: 10px;">
<h6><b>Order Id :- <?php echo $pid;?></b></h6>
<h6><b>Customer Name :- <?php echo $c['name'];?></b></h6>
<h6><b>Customer Mobile :- <?php echo $c['mobile'];?></b></h6>

<?php 
$date=date_create($c['odate']);
$order_date =  date_format($date,"d-m-Y");
?>
<h6><b>Order Date :- <?php echo $order_date;?></b></h6>

</div>
<div>

<div class="table-responsive">
<table class="table table-striped v_center">
<tr>
<th>Sr No.</th>
<th>Prodct Name</th>

<th>Prodct Price</th>
<th>Product Qty</th>
<th>Product Total</th>
<th>is VEG?</th>
</tr>
<?php 

$get_data = $mysqli->query("select * from tbl_porder_item where order_id=".$pid."");
$op = 0;
while($row = $get_data->fetch_assoc())
{
	$op = $op + 1;
	?>
<tr>
<td><?php echo $op;?></td>
<td style="min-width:150px;"><?php echo $row['ptitle'];?><?php echo empty($row['addon']) ? : '( '.$row['addon'].' )';?></td>



<td><?php 

echo $row['pprice'].$set['currency'];	
?></td>
<td><?php echo $row['quantity'];?></td>

<td><?php 

echo $row['product_total'].$set['currency'];	
?></td>
<td><?php 
										if($row['is_veg'] == 0)
										{
											?>
										<img class="img-fluid" src="images/nonveg.png" width="40"/>
										<?php 
										}
										else 
										{
											?>
											<img class="img-fluid" src="images/veg.png"  width="40"/>
											<?php 
										}
										?></td>
</tr>
<?php       
} ?>
</table>
</div>
<br>
<ul class="list-group">
  <li class="list-group-item">
    <span class="badge badge-primary float-right" ><?php echo $c['payment_type'];?></span> Payment Method
  </li>

  
   <li class="list-group-item">
    <span class="badge badge-dark float-right" ><?php echo $c['total'].' '.$set['currency'];?></span> Net Amount
  </li>
  
</ul>
</div>