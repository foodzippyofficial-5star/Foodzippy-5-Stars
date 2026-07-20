// POS System JavaScript - Uses sapi/ APIs
// Add this script to pos.php or include it as pos_system.js

let selectedRestId = null;
let cartTotal = 0;
let currentCurrency = '';
let lastOrderId = null;
let cartSummary = {
    gross: 0,
    discount: 0,
    tax: 0,
    net: 0
};

// Initialize POS System
$(document).ready(function() {
    console.log('POS System Initializing...');
    
    // Get restaurant ID from session/data attribute
    selectedRestId = $('#rest_id_data').val();
    
    console.log('Restaurant ID:', selectedRestId);
    
    if(!selectedRestId) {
        console.error('Restaurant ID not found!');
        alert('Error: Restaurant ID not found! Please refresh the page.');
        return;
    }
    
    // Load initial data
    console.log('Loading categories...');
    loadCategories();
    
    console.log('Loading cart...');
    loadCart();
    
    // Set up event handlers
    setupEventHandlers();
    
    // Auto-refresh cart every 2 seconds
    setInterval(loadCart, 2000);
    
    console.log('POS System Initialized Successfully!');
});

// Load Categories
function loadCategories() {
    console.log('loadCategories() called with rest_id:', selectedRestId);
    
    $.ajax({
        url: 'sapi/pos_get_categories.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId
        }),
        success: function(response) {
            console.log('Categories API Response:', response);
            if(response.ResponseCode === "200") {
                console.log('Categories loaded successfully:', response.CategoryList.length, 'items');
                displayCategories(response.CategoryList);
            } else {
                console.error('Categories API Error:', response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading categories:', error);
            console.error('XHR:', xhr.responseText);
        }
    });
}

// Display Categories in Carousel
function displayCategories(categories) {
    console.log('displayCategories() called with', categories.length, 'categories');
    
    const $container = $('#categories-container');
    console.log('Container found:', $container.length > 0);
    
    $container.empty();
    
    if(categories.length === 0) {
        $container.html('<p class="text-muted">No categories found</p>');
        return;
    }
    
    categories.forEach(function(category) {
        const categoryHtml = `
            <button class="btn btn-rounded btn-primary category-item"
                    data-id="${category.category_id}"
                    style="margin: 5px;">
                ${category.category_name}
            </button>
        `;
        $container.append(categoryHtml);
    });

    // Auto-select the first category so products load immediately on page open
    $container.find('.category-item').first().trigger('click');

    console.log('Categories displayed!');
}

// Category Click Handler
$(document).on('click', '.category-item', function() {
    console.log('Category clicked');
    const categoryId = $(this).data('id');
    console.log('Category ID:', categoryId);
    
    $('.category-item').removeClass('active');
    $(this).addClass('active');
    loadMenuItems(categoryId);
});

// Load Menu Items by Category
function loadMenuItems(categoryId) {
    console.log('loadMenuItems() called with category_id:', categoryId);
    
    $.ajax({
        url: 'sapi/pos_get_menu_items.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            category_id: categoryId
        }),
        success: function(response) {
            console.log('Menu Items API Response:', response);
            if(response.ResponseCode === "200") {
                console.log('Menu items loaded:', response.MenuItems.length, 'items');
                displayMenuItems(response.MenuItems, response.currency);
            } else {
                console.error('Menu Items API Error:', response.ResponseMsg);
                showError(response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading menu items:', error);
            console.error('XHR:', xhr.responseText);
        }
    });
}

// Display Menu Items
function displayMenuItems(items, currency) {
    const $productArea = $('.fetchproduct .card-body');
    
    if(items.length === 0) {
        $productArea.html('<p class="text-center">No items found in this category</p>');
        return;
    }
    
    let html = '<div class="row">';
    
    items.forEach(function(item) {
        const vegBadge = item.is_veg === "1"
            ? '<span class="badge badge-success"><img src="images/veg.png" width="16" height="16" style="object-fit: contain;"></span>'
            : '<span class="badge badge-danger"><img src="images/nonveg.png" width="16" height="16" style="object-fit: contain;"></span>';
        
        const customizableBadge = item.has_addon == 1 
            ? '<span class="badge badge-warning" style="position: absolute; top: 10px; left: 10px;">Customizable</span>' 
            : '';
        
        const imageUrl = item.image && item.image !== '' ? item.image : 'images/no-image.png';
        
        html += `
            <div class="col-md-4 col-sm-6 col-6 mb-3">
                <div class="card menu-item-card h-100" style="cursor: pointer; position: relative; display: flex; flex-direction: column;">
                    ${customizableBadge}
                    <img src="${imageUrl}" class="card-img-top" alt="${item.title}"
                         onerror="this.src='images/no-image.png'">
                    <div class="card-body" style="flex: 1; display: flex; flex-direction: column; justify-content: space-between;">
                        <div>
                            <div class="d-flex align-items-center mb-1">
                                ${vegBadge}
                            </div>
                            <h6 class="mb-2">${item.title}</h6>
                        </div>
                        <div>
                            <div style="font-size: 16px; font-weight: 700; color: #7367F0; margin-bottom: 8px;">${item.price}${currency}</div>
                            <button class="btn add-to-cart-btn"
                                data-id="${item.product_id}"
                                data-menuid="${item.menuid}"
                                data-title="${item.title}"
                                data-price="${item.price}"
                                data-veg="${item.is_veg}"
                                data-has-addon="${item.has_addon}">
                                <i class="fa fa-plus"></i> Add
                            </button>
                        </div>
                    </div>
                </div>
            </div>
        `;
    });
    
    html += '</div>';
    $productArea.html(html);
}

// Add to Cart Click Handler
$(document).on('click', '.add-to-cart-btn', function() {
    const $btn = $(this);
    const productId = $btn.data('id');
    const menuid = $btn.data('menuid');
    const hasAddon = $btn.data('has-addon');
    
    if(hasAddon == 1) {
        // Show addon modal
        loadAddons(productId, menuid);
    } else {
        // Add directly to cart
        addToCart(productId, menuid, 1, '', []);
    }
});

// Load Addons
function loadAddons(productId, menuid) {
    $.ajax({
        url: 'sapi/pos_get_addons.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            product_id: productId
        }),
        success: function(response) {
            if(response.ResponseCode === "200" && response.has_addons == 1) {
                displayAddonModal(response.AddonCategories, productId, menuid);
            } else {
                addToCart(productId, menuid, 1, '', []);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading addons:', error);
            addToCart(productId, menuid, 1, '', []);
        }
    });
}

// Display Addon Modal
function displayAddonModal(addonCategories, productId, menuid) {
    let html = '<form id="addon-form" data-productid="' + productId + '" data-menuid="' + menuid + '">';
    
    addonCategories.forEach(function(category) {
        html += `<h6 class="mt-3">${category.title} ${category.required == 1 ? '<span class="text-danger">*</span>' : ''}</h6>`;
        html += '<div class="addon-category" data-required="' + category.required + '" data-type="' + category.type + '" data-limit="' + category.limit + '" data-addoncatid="' + category.addon_cat_id + '">';
        
        category.items.forEach(function(item) {
            const inputType = category.type == 0 ? 'checkbox' : 'radio';
            const inputName = 'addon_' + category.addon_cat_id;
            
            html += `
                <div class="form-check">
                    <input class="form-check-input" type="${inputType}" name="${inputName}" 
                        value="${item.addon_item_id}" data-title="${item.title}" data-price="${item.price}">
                    <label class="form-check-label">
                        ${item.title} ${item.price > 0 ? '(+' + item.price + ')' : ''}
                    </label>
                </div>
            `;
        });
        
        html += '</div>';
    });
    
    html += '<button type="submit" class="btn btn-primary mt-3 w-100">Add to Cart</button>';
    html += '</form>';
    
    $('#stepform .stepdata').html(html);
    $('#stepform').modal('show');
}

// Addon Form Submit
$(document).on('submit', '#addon-form', function(e) {
    e.preventDefault();
    
    const productId = $(this).data('productid');
    const menuid = $(this).data('menuid');
    
    const addonText = [];
    const addonItemIds = [];
    let hasValidationError = false;

    $(this).find('.addon-category').each(function() {
        const $category = $(this);
        const isRequired = parseInt($category.data('required'), 10) === 1;
        const type = parseInt($category.data('type'), 10);
        const limit = parseInt($category.data('limit'), 10) || 0;
        const checkedCount = $category.find('input:checked').length;

        if(isRequired && checkedCount === 0) {
            hasValidationError = true;
            showError('Please select required customize options before adding to cart.');
            return false;
        }

        if(type === 0 && limit > 0 && checkedCount > limit) {
            hasValidationError = true;
            showError('You can select maximum ' + limit + ' options in one customize category.');
            return false;
        }

        return true;
    });

    if(hasValidationError) {
        return;
    }

    $(this).find('input:checked').each(function() {
        addonText.push($(this).data('title'));
        addonItemIds.push($(this).val());
    });

    const addon = addonText.join(', ');
    
    $('#stepform').modal('hide');
    addToCart(productId, menuid, 1, addon, addonItemIds);
});

// Add to Cart API Call
function addToCart(productId, menuid, quantity, addon, addonItemIds) {
    $.ajax({
        url: 'sapi/pos_add_to_cart.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            product_id: productId,
            menuid: menuid,
            quantity: quantity,
            addon: addon,
            addon_item_ids: Array.isArray(addonItemIds) ? addonItemIds : []
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                showSuccess('Item added to cart!');
                loadCart();
            } else {
                showError(response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error adding to cart:', error);
            showError('Failed to add item to cart');
        }
    });
}

// Load Cart
function loadCart() {
    $.ajax({
        url: 'sapi/pos_get_cart.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                cartTotal = parseFloat(response.subtotal || 0);
                currentCurrency = response.currency || currentCurrency;
                displayCart(response.CartItems, cartTotal, currentCurrency);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading cart:', error);
        }
    });
}

// Display Cart
function displayCart(cartItems, subtotal, currency) {
    const $cartList = $('#POS_ORDER_LIST');
    $cartList.empty();

    const grossSubtotal = parseFloat(subtotal || 0);
    const activeCurrency = currency || currentCurrency || '';
    currentCurrency = activeCurrency;
    
    if(cartItems.length === 0) {
        $cartList.html('<tr><td colspan="4" class="text-center">Cart is empty</td></tr>');
        cartSummary.gross = 0;
        cartSummary.net = 0;
        $('#POS_gross_total').text('0.00 ' + activeCurrency);
        $('#POS_net_total').text('0.00 ' + activeCurrency);
        return;
    }
    
    cartItems.forEach(function(item) {
        const addonText = item.addon ? '<br><small class="text-muted">(' + item.addon + ')</small>' : '';
        
        const row = `
            <tr>
                <td>
                    <p class="mb-0">${item.title}${addonText}</p>
                </td>
                <td>${currency} ${item.price}</td>
                <td>
                    <input type="number" class="form-control form-control-sm cart-qty-input" 
                        style="width: 60px;" 
                        value="${item.quantity}" 
                        min="1" 
                        data-cartid="${item.cart_id}">
                </td>
                <td>
                    <button class="btn btn-danger btn-sm remove-cart-item" data-cartid="${item.cart_id}">
                        <i class="fa fa-trash"></i>
                    </button>
                </td>
            </tr>
        `;
        $cartList.append(row);
    });
    
    cartSummary.gross = grossSubtotal;
    recalculateCartTotals();
}

// Update Cart Quantity
$(document).on('change', '.cart-qty-input', function() {
    const cartId = $(this).data('cartid');
    const quantity = parseInt($(this).val());
    
    if(quantity < 1) {
        $(this).val(1);
        return;
    }
    
    $.ajax({
        url: 'sapi/pos_update_quantity.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            cart_id: cartId,
            quantity: quantity
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                loadCart();
            } else {
                showError(response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error updating quantity:', error);
        }
    });
});

// Remove Cart Item
$(document).on('click', '.remove-cart-item', function() {
    const cartId = $(this).data('cartid');
    
    if(!confirm('Remove this item from cart?')) {
        return;
    }
    
    $.ajax({
        url: 'sapi/pos_remove_item.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            cart_id: cartId
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                showSuccess('Item removed');
                loadCart();
            } else {
                showError(response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error removing item:', error);
        }
    });
});

// Checkout Button Click
$(document).on('click', '#POS_CheckOut', function(e) {
    e.preventDefault();
    
    const customerId = $('.selectcust').val();
    const paymentType = $('.selecttype').val();
    
    if(!paymentType) {
        showError('Please select payment type!');
        return;
    }
    
    const checkoutAmounts = getCheckoutAmounts();

    if(checkoutAmounts.sub_total <= 0) {
        showError('Cart is empty!');
        return;
    }
    
    // Validate wallet payment
    if(paymentType === 'Wallet') {
        if(!customerId) {
            showError('Please select a customer for wallet payment!');
            return;
        }
        if(!validateWalletBalance()) {
            return;
        }
    }
    
    if(!confirm('Confirm order placement?')) {
        return;
    }
    
    $.ajax({
        url: 'sapi/pos_checkout.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            customer_id: customerId || '',
            payment_type: paymentType,
            sub_total: checkoutAmounts.sub_total,
            discount_type: checkoutAmounts.discount_type,
            tax_type: checkoutAmounts.tax_type,
            discount_value: checkoutAmounts.discount_value,
            tax_value: checkoutAmounts.tax_value,
            discount_amount: checkoutAmounts.discount_amount,
            tax_amount: checkoutAmounts.tax_amount,
            final_total: checkoutAmounts.final_total,
            total: checkoutAmounts.final_total
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                showSuccess('Order placed! Bill #' + response.order_id);
                lastOrderId = response.order_id;

                // Reset form
                $('.selectcust').val('').trigger('change');
                $('.selecttype').val('').trigger('change');
                hideWalletSection();

                // Reload cart
                loadCart();

                // Auto-open receipt
                setTimeout(function() {
                    viewOrderBill(response.order_id);
                }, 500);
            } else {
                showError(response.ResponseMsg);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error during checkout:', error);
            showError('Failed to place order');
        }
    });
});

// View Order Bill
function viewOrderBill(orderId) {
    $.ajax({
        url: 'sapi/pos_get_order.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            order_id: orderId
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                displayOrderBill(response);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading order:', error);
        }
    });
}

// Display Order Bill - proper thermal receipt
function displayOrderBill(orderData) {
    const cur = orderData.currency || '';
    const subTotal    = parseFloat(orderData.sub_total    || orderData.total || 0);
    const discountAmt = parseFloat(orderData.discount_amount || 0);
    const taxAmt      = parseFloat(orderData.tax_amount   || 0);
    const total       = parseFloat(orderData.total        || 0);

    const discountType  = (orderData.discount_type  || 'flat').toLowerCase();
    const discountValue = parseFloat(orderData.discount_value || 0);
    const taxType       = (orderData.tax_type  || 'flat').toLowerCase();
    const taxValue      = parseFloat(orderData.tax_value || 0);

    const discountLabel = discountAmt > 0
        ? 'Discount (' + (discountType === 'percentage' ? discountValue + '%' : 'Flat') + ')'
        : 'Discount';
    const taxLabel = taxAmt > 0
        ? 'Tax (' + (taxType === 'percentage' ? taxValue + '%' : 'Flat') + ')'
        : 'Tax';

    let itemsHtml = '';
    orderData.items.forEach(function(item) {
        const addonLine = item.addon ? '<div style="font-size:10px;color:#555;padding-left:4px;">(' + item.addon + ')</div>' : '';
        const lineTotal = (parseFloat(item.price) * parseInt(item.quantity)).toFixed(2);
        itemsHtml += `
            <div style="display:flex;justify-content:space-between;margin:4px 0;align-items:flex-start;">
                <div style="flex:1;padding-right:6px;">
                    <div>${item.product_name}</div>${addonLine}
                </div>
                <div style="width:28px;text-align:center;">${item.quantity}</div>
                <div style="width:72px;text-align:right;">${cur} ${lineTotal}</div>
            </div>`;
    });

    const html = `<!DOCTYPE html>
<html><head>
<meta charset="UTF-8">
<title>Bill #${orderData.order_id}</title>
<style>
*{box-sizing:border-box;margin:0;padding:0;}
body{font-family:'Courier New',Courier,monospace;font-size:12px;color:#000;background:#fff;}
.receipt{width:310px;margin:0 auto;padding:14px 10px;}
.center{text-align:center;}
.bold{font-weight:700;}
.dash{border:none;border-top:1px dashed #000;margin:8px 0;}
.solid{border:none;border-top:2px solid #000;margin:8px 0;}
.row{display:flex;justify-content:space-between;margin:3px 0;}
.items-header{display:flex;justify-content:space-between;font-weight:700;font-size:11px;}
.items-header .h-name{flex:1;}
.items-header .h-qty{width:28px;text-align:center;}
.items-header .h-amt{width:72px;text-align:right;}
.total-row{display:flex;justify-content:space-between;font-weight:700;font-size:15px;margin:4px 0;}
.discount-row{display:flex;justify-content:space-between;color:#c00;margin:3px 0;}
.btn-print{display:block;width:100%;padding:10px;font-size:14px;background:#28a745;color:#fff;border:none;border-radius:6px;cursor:pointer;margin-top:12px;}
.btn-close{display:block;width:100%;padding:8px;font-size:13px;background:#6c757d;color:#fff;border:none;border-radius:6px;cursor:pointer;margin-top:6px;}
@media print{
  .no-print{display:none!important;}
  body{margin:0;}
  .receipt{width:100%;}
}
</style>
</head>
<body>
<div class="receipt">

  <!-- Restaurant Header -->
  <div class="center bold" style="font-size:16px;line-height:1.4;">${orderData.rest_name || 'Restaurant'}</div>
  ${orderData.rest_address ? `<div class="center" style="font-size:11px;margin-top:2px;">${orderData.rest_address}</div>` : ''}
  ${orderData.rest_phone   ? `<div class="center" style="font-size:11px;">Tel: ${orderData.rest_phone}</div>` : ''}

  <hr class="solid">

  <!-- Order Meta -->
  <div class="row"><span>Bill No:</span><span class="bold">#${orderData.order_id}</span></div>
  <div class="row"><span>Date:</span><span>${orderData.order_date}</span></div>
  ${orderData.customer_name   ? `<div class="row"><span>Customer:</span><span>${orderData.customer_name}</span></div>` : ''}
  ${orderData.customer_mobile ? `<div class="row"><span>Mobile:</span><span>${orderData.customer_mobile}</span></div>` : ''}
  <div class="row"><span>Payment:</span><span>${orderData.payment_type}</span></div>

  <hr class="dash">

  <!-- Items Header -->
  <div class="items-header">
    <span class="h-name">ITEM</span>
    <span class="h-qty">QTY</span>
    <span class="h-amt">AMOUNT</span>
  </div>
  <hr class="dash">

  <!-- Items -->
  ${itemsHtml}

  <hr class="dash">

  <!-- Totals -->
  <div class="row"><span>Subtotal:</span><span>${cur} ${subTotal.toFixed(2)}</span></div>
  ${discountAmt > 0 ? `<div class="discount-row"><span>${discountLabel}:</span><span>- ${cur} ${discountAmt.toFixed(2)}</span></div>` : ''}
  ${taxAmt > 0      ? `<div class="row"><span>${taxLabel}:</span><span>+ ${cur} ${taxAmt.toFixed(2)}</span></div>` : ''}

  <hr class="solid">
  <div class="total-row"><span>TOTAL:</span><span>${cur} ${total.toFixed(2)}</span></div>
  <hr class="solid">

  <div class="center" style="margin-top:10px;font-size:12px;">Thank you for your visit!</div>
  <div class="center" style="margin-top:4px;font-size:11px;color:#555;">Please come again &#x1F60A;</div>

  <button class="btn-print no-print" onclick="window.print();">&#x1F5A8; Print Receipt</button>
  <button class="btn-close no-print" onclick="window.close();">&#x2715; Close</button>

</div>
</body></html>`;

    const billWindow = window.open('', 'POS_Bill_' + orderData.order_id, 'width=370,height=700,left=200,top=100');
    if(billWindow) {
        billWindow.document.open();
        billWindow.document.write(html);
        billWindow.document.close();
    }
}

// Setup Event Handlers
function setupEventHandlers() {
    // Load customers on dropdown click
    $('.selectcust').on('select2:opening', function() {
        loadCustomers();
    });
    
    // Fetch wallet balance when customer is selected
    $('.selectcust').on('change', function() {
        const customerId = $(this).val();
        if(customerId) {
            fetchCustomerWallet(customerId);
        } else {
            hideWalletSection();
        }
    });
    
    // Validate wallet payment before checkout
    $('.selecttype').on('change', function() {
        const paymentType = $(this).val();
        const customerId = $('.selectcust').val();
        
        if(paymentType === 'Wallet') {
            if(!customerId) {
                showError('Please select a customer for wallet payment!');
                $(this).val('');
                return;
            }
            validateWalletBalance();
        } else {
            $('#wallet-insufficient-msg').hide();
        }
    });

    $(document).on('input change', '#POS_discount_value, #POS_tax_value, #POS_discount_type, #POS_tax_type', function() {
        recalculateCartTotals();
        if($('.selecttype').val() === 'Wallet') {
            validateWalletBalance();
        }
    });
}

function parseAmount(value) {
    const parsed = parseFloat(value);
    if(isNaN(parsed) || parsed < 0) {
        return 0;
    }
    return parsed;
}

function recalculateCartTotals() {
    const gross = parseAmount(cartSummary.gross || cartTotal || 0);
    const discountType = ($('#POS_discount_type').val() || 'flat').toLowerCase();
    const taxType = ($('#POS_tax_type').val() || 'flat').toLowerCase();
    let discountValue = parseAmount($('#POS_discount_value').val());
    let taxValue = parseAmount($('#POS_tax_value').val());

    if(discountType === 'percentage' && discountValue > 100) {
        discountValue = 100;
        $('#POS_discount_value').val('100');
    }

    if(taxType === 'percentage' && taxValue > 100) {
        taxValue = 100;
        $('#POS_tax_value').val('100');
    }

    let discountAmount = discountType === 'percentage'
        ? (gross * discountValue) / 100
        : discountValue;

    if(discountAmount > gross) {
        discountAmount = gross;
    }

    const taxableBase = Math.max(0, gross - discountAmount);
    let taxAmount = taxType === 'percentage'
        ? (taxableBase * taxValue) / 100
        : taxValue;

    if(taxAmount < 0) {
        taxAmount = 0;
    }

    const net = Math.max(0, taxableBase + taxAmount);

    cartSummary = {
        gross: gross,
        discount: parseFloat(discountAmount.toFixed(2)),
        tax: parseFloat(taxAmount.toFixed(2)),
        net: parseFloat(net.toFixed(2)),
        discountType: discountType,
        taxType: taxType,
        discountValue: parseFloat(discountValue.toFixed(2)),
        taxValue: parseFloat(taxValue.toFixed(2))
    };

    $('#POS_gross_total').text(gross.toFixed(2) + ' ' + (currentCurrency || ''));
    $('#POS_net_total').text(net.toFixed(2) + ' ' + (currentCurrency || ''));
}

function getCheckoutAmounts() {
    recalculateCartTotals();
    return {
        sub_total: parseFloat(cartSummary.gross.toFixed(2)),
        discount_amount: parseFloat(cartSummary.discount.toFixed(2)),
        tax_amount: parseFloat(cartSummary.tax.toFixed(2)),
        final_total: parseFloat(cartSummary.net.toFixed(2)),
        discount_type: cartSummary.discountType || 'flat',
        tax_type: cartSummary.taxType || 'flat',
        discount_value: parseFloat((cartSummary.discountValue || 0).toFixed(2)),
        tax_value: parseFloat((cartSummary.taxValue || 0).toFixed(2))
    };
}

// Load Customers
function loadCustomers() {
    $.ajax({
        url: 'sapi/pos_get_customers.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                updateCustomerDropdown(response.CustomerList);
            }
        },
        error: function(xhr, status, error) {
            console.error('Error loading customers:', error);
        }
    });
}

// Update Customer Dropdown
function updateCustomerDropdown(customers) {
    const $select = $('.selectcust');
    const currentVal = $select.val();
    
    $select.empty();
    $select.append('<option value="">Select A Customer</option>');
    
    customers.forEach(function(customer) {
        $select.append(`<option value="${customer.customer_id}">${customer.name} (${customer.mobile})</option>`);
    });
    
    if(currentVal) {
        $select.val(currentVal);
    }
    
    $select.trigger('change');
}

// Helper: Show Success Message
function showSuccess(message) {
    toastr.success(message, "Success", {
        timeOut: 3000,
        closeButton: true,
        progressBar: true
    });
}

// Helper: Show Error Message
function showError(message) {
    toastr.error(message, "Error", {
        timeOut: 5000,
        closeButton: true,
        progressBar: true
    });
}

// Wallet Management Functions

let customerWalletBalance = 0;

// Fetch Customer Wallet Balance
function fetchCustomerWallet(customerId) {
    $.ajax({
        url: 'sapi/pos_get_customer_wallet.php',
        type: 'POST',
        contentType: 'application/json',
        data: JSON.stringify({
            rest_id: selectedRestId,
            customer_id: customerId
        }),
        success: function(response) {
            if(response.ResponseCode === "200") {
                customerWalletBalance = parseFloat(response.wallet_balance);
                displayWalletBalance(response.wallet_balance, response.currency);
            } else {
                console.error('Error fetching wallet:', response.ResponseMsg);
                hideWalletSection();
            }
        },
        error: function(xhr, status, error) {
            console.error('Error fetching wallet:', error);
            hideWalletSection();
        }
    });
}

// Display Wallet Balance Section
function displayWalletBalance(balance, currency) {
    $('#customer-wallet-balance').text(balance + ' ' + currency);
    $('#wallet-display-section').slideDown();
}

// Hide Wallet Balance Section
function hideWalletSection() {
    $('#wallet-display-section').slideUp();
    customerWalletBalance = 0;
    $('#wallet-insufficient-msg').hide();
}

// Validate Wallet Balance
function validateWalletBalance() {
    const requiredAmount = getCheckoutAmounts().final_total;

    if(requiredAmount > customerWalletBalance) {
        $('#wallet-insufficient-msg').show();
        $('#POS_CheckOut').prop('disabled', true);
        showError('Insufficient wallet balance! Required: ' + requiredAmount.toFixed(2) + ', Available: ' + customerWalletBalance.toFixed(2));
        return false;
    } else {
        $('#wallet-insufficient-msg').hide();
        $('#POS_CheckOut').prop('disabled', false);
        return true;
    }
}

