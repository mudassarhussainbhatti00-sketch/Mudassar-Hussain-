package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Bill
import com.example.data.model.BillItem
import com.example.data.model.Product
import com.example.ui.viewmodel.BillViewModel
import com.example.utils.PdfShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillMakerScreen(
    viewModel: BillViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(0) } // 0: Naya Bill, 1: Cheezein & Prices, 2: History

    // Observe DB lists
    val products by viewModel.products.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()

    // Observe active creation states
    val activeItems by viewModel.activeItems.collectAsStateWithLifecycle()
    val activeSubtotal by viewModel.activeSubtotal.collectAsStateWithLifecycle()
    val activeTotal by viewModel.activeTotal.collectAsStateWithLifecycle()
    val customerName by viewModel.activeCustomerName.collectAsStateWithLifecycle()
    val customerPhone by viewModel.activeCustomerPhone.collectAsStateWithLifecycle()
    val discount by viewModel.activeDiscount.collectAsStateWithLifecycle()
    val tax by viewModel.activeTax.collectAsStateWithLifecycle()
    val isPaid by viewModel.activeIsPaid.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "ASAN BILL MAKER",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Tab Row Navigation Selector
            TabRow(
                selectedTabIndex = currentTab,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().testTag("main_tabs")
            ) {
                Tab(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    text = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("Naya Bill", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    },
                    modifier = Modifier.testTag("tab_new_bill")
                )
                Tab(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    text = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("Cheezein", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    },
                    modifier = Modifier.testTag("tab_products")
                )
                Tab(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    text = { 
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text("Purane Bills", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    },
                    modifier = Modifier.testTag("tab_history")
                )
            }

            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    slideInHorizontally { width -> if (targetState > initialState) width else -width } togetherWith
                    slideOutHorizontally { width -> if (targetState > initialState) -width else width }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "TabTransition"
            ) { targetTab ->
                when (targetTab) {
                    0 -> CreateBillTab(
                        viewModel = viewModel,
                        activeItems = activeItems,
                        products = products,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        discount = discount,
                        tax = tax,
                        isPaid = isPaid,
                        activeSubtotal = activeSubtotal,
                        activeTotal = activeTotal
                    )
                    1 -> ProductsTab(
                        viewModel = viewModel,
                        products = products
                    )
                    2 -> HistoryTab(
                        viewModel = viewModel,
                        bills = bills
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateBillTab(
    viewModel: BillViewModel,
    activeItems: List<BillItem>,
    products: List<Product>,
    customerName: String,
    customerPhone: String,
    discount: Double,
    tax: Double,
    isPaid: Boolean,
    activeSubtotal: Double,
    activeTotal: Double
) {
    val context = LocalContext.current

    // Local states for inputs for manually adding an item
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }
    var itemQty by remember { mutableStateOf("1") }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    var localDiscountStr by remember { mutableStateOf(if (discount > 0) discount.toString() else "") }
    var localTaxStr by remember { mutableStateOf(if (tax > 0) tax.toString() else "") }

    LaunchedEffect(discount, tax) {
        if (discount == 0.0) localDiscountStr = ""
        if (tax == 0.0) localTaxStr = ""
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Customer details card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Customer Detail (Grahak ki Tafseel)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { viewModel.setCustomerInfo(it, customerPhone) },
                            label = { Text("Naam (Customer Name)") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            modifier = Modifier.weight(1f).testTag("customer_name_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = customerPhone,
                            onValueChange = { viewModel.setCustomerInfo(customerName, it) },
                            label = { Text("Phone Number") },
                            leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f).testTag("customer_phone_input"),
                            singleLine = true
                        )
                    }
                }
            }
        }

        // 2. Add item builder
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Cheez Shamil Karein (Add Item)",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 14.sp
                        )

                        // Dropdown trigger (shortcut to select preconfigured product pricing)
                        if (products.isNotEmpty()) {
                            Box {
                                Button(
                                    onClick = { isDropdownExpanded = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp).testTag("quick_select_dropdown_trigger")
                                ) {
                                    Text("Cheez Select Karein ▾", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                DropdownMenu(
                                    expanded = isDropdownExpanded,
                                    onDismissRequest = { isDropdownExpanded = false }
                                ) {
                                    products.forEach { prod ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(prod.name, fontWeight = FontWeight.SemiBold)
                                                    Text("Rs. ${prod.price}", color = MaterialTheme.colorScheme.primary)
                                                }
                                            },
                                            onClick = {
                                                itemName = prod.name
                                                itemPrice = prod.price.toString()
                                                isDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Fields for Name and price
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = itemName,
                            onValueChange = { itemName = it },
                            label = { Text("Naam (Item Name)") },
                            modifier = Modifier.weight(1.5f).testTag("item_name_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = itemPrice,
                            onValueChange = { itemPrice = it },
                            label = { Text("Price (Rs.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("item_price_input"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = itemQty,
                            onValueChange = { itemQty = it },
                            label = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f).testTag("item_qty_input"),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            val price = itemPrice.toDoubleOrNull() ?: 0.0
                            val qty = itemQty.toIntOrNull() ?: 1
                            if (itemName.isNotBlank() && price >= 0 && qty > 0) {
                                viewModel.addItemToBill(itemName, price, qty)
                                // Reset inputs
                                itemName = ""
                                itemPrice = ""
                                itemQty = "1"
                            } else {
                                Toast.makeText(context, "Sahi details likhein!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_item_to_bill_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bill me Shamil Karein (Add To Bill)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 3. Current Live Invoice Items list
        item {
            Text(
                text = "Bill Items (Cheezon ki List):",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }

        if (activeItems.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Abhi koi cheez shamil nahi ki.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            "Upar se details likh kar plus karein.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        } else {
            items(activeItems) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("active_bill_item_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Prominent delete button on the far left to immediately correct any mistakes
                        IconButton(
                            onClick = { viewModel.removeItemFromBill(item) },
                            modifier = Modifier.size(48.dp).testTag("delete_item_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Item",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }

                        // 2. Main list item detail column
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = item.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Rs. ${item.price} each",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        // 3. Counter and quantities controls inside a modern pill shape
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(18.dp))
                        ) {
                            TextButton(
                                onClick = { viewModel.updateItemQuantity(item, item.quantity - 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(32.dp).testTag("decrease_qty_btn")
                            ) {
                                Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                text = item.quantity.toString(),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = { viewModel.updateItemQuantity(item, item.quantity + 1) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(32.dp).testTag("increase_qty_btn")
                            ) {
                                Text("+", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        // 4. Item Total Price
                        Text(
                            text = "Rs. ${item.total}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }
        }

        // 4. Calculations panel
        if (activeItems.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Bill Calculation (Raqam ki Tafseel)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Subtotal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Subtotal:", fontSize = 12.sp)
                            Text("Rs. $activeSubtotal", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }

                        // Inputs for Discount and Tax
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = localDiscountStr,
                                onValueChange = {
                                    localDiscountStr = it
                                    val d = it.toDoubleOrNull() ?: 0.0
                                    viewModel.setDiscount(d)
                                },
                                label = { Text("Discount (Rs.)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("discount_input"),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = localTaxStr,
                                onValueChange = {
                                    localTaxStr = it
                                    val t = it.toDoubleOrNull() ?: 0.0
                                    viewModel.setTax(t)
                                },
                                label = { Text("Extra Tax (Rs.)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("tax_input"),
                                singleLine = true
                            )
                        }

                        // Status Row: Paid / Unpaid Custom highlight Toggle
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.setPaidStatus(!isPaid) }
                                .testTag("paid_status_wrapper"),
                            color = if (isPaid) Color(0xDDF1F8E9) else Color(0xFFFFEBEE)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPaid) "Status: VASOOL SHUDA (PAID)" else "Status: UDHAAR (UNPAID)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isPaid) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )
                                Switch(
                                    checked = isPaid,
                                    onCheckedChange = { viewModel.setPaidStatus(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = Color(0xFF4CAF50),
                                        uncheckedTrackColor = Color(0xFFE57373)
                                    ),
                                    modifier = Modifier.graphicsLayer(scaleX = 0.85f, scaleY = 0.85f).testTag("paid_status_switch")
                                )
                            }
                        }

                        Divider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Total Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Total Price (Kul Raqam):",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 16.sp
                            )
                            Text(
                                "Rs. $activeTotal",
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 18.sp
                            )
                        }

                        // CTA Buttons
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        ) {
                            // Primary Save & Share
                            Button(
                                onClick = {
                                    viewModel.saveActiveBill(onSuccess = { savedBill ->
                                        // Auto generate and Share PDF
                                        val pdfFile = PdfShareHelper.generatePdf(context, savedBill)
                                        if (pdfFile != null) {
                                            PdfShareHelper.sharePdf(context, pdfFile)
                                            Toast.makeText(context, "Bill Tayyar or Shared successful!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "PDF banane me masla hua!", Toast.LENGTH_SHORT).show()
                                        }
                                    })
                                },
                                modifier = Modifier.fillMaxWidth().testTag("save_and_share_pdf_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bill Save Karein & PDF Share Karein", fontWeight = FontWeight.Black)
                            }

                            // Secondary actions row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveActiveBill(onSuccess = {
                                            Toast.makeText(context, "Bill Database me Save ho gaya!", Toast.LENGTH_SHORT).show()
                                        })
                                    },
                                    modifier = Modifier.weight(1f).testTag("save_only_btn")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sirf Save Karein", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { viewModel.clearActiveBill() },
                                    modifier = Modifier.weight(1f).testTag("clear_bill_btn"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Bill Saaf Karein", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}



@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductsTab(
    viewModel: BillViewModel,
    products: List<Product>
) {
    var prodName by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("") }
    var prodCategory by remember { mutableStateOf("") }
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Form to add a pricing setup product
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Nayi Cheez set karein (Add Product & Price)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                    Text(
                        "Yahan cheezo ki prices set karein taake bill banate waqt jaldi auto-fill ho sakein.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.outline
                    )

                    OutlinedTextField(
                        value = prodName,
                        onValueChange = { prodName = it },
                        label = { Text("Cheez ka Naam (Product Name)") },
                        modifier = Modifier.fillMaxWidth().testTag("product_name_entry"),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = prodPrice,
                            onValueChange = { prodPrice = it },
                            label = { Text("Set Price (Rs.)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("product_price_entry"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = prodCategory,
                            onValueChange = { prodCategory = it },
                            label = { Text("Category (Optional)") },
                            modifier = Modifier.weight(1f).testTag("product_category_entry"),
                            singleLine = true
                        )
                    }

                    Button(
                        onClick = {
                            val price = prodPrice.toDoubleOrNull() ?: 0.0
                            if (prodName.isNotBlank() && price >= 0) {
                                val cat = if (prodCategory.isBlank()) "General" else prodCategory
                                viewModel.addProduct(prodName.trim(), price, cat)
                                Toast.makeText(context, "${prodName.trim()} saved!", Toast.LENGTH_SHORT).show()
                                prodName = ""
                                prodPrice = ""
                                prodCategory = ""
                            } else {
                                Toast.makeText(context, "Munasib details daakhil karein!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("add_product_to_catalog_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Price Set Karein (Save Product)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // List Header
        item {
            Text(
                "Save ki hui Cheezein (Saved Catalog):",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        if (products.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Koi cheez save nahi ki gayi.",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            "Apne products aur unki prices upar daakhil karein.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(products) { prod ->
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("product_catalog_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = prod.category,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text("Rs. ${prod.price}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                            }
                        }

                        IconButton(
                            onClick = { viewModel.deleteProduct(prod) },
                            modifier = Modifier.testTag("delete_product_catalog_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Product", tint = Color.Red)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryTab(
    viewModel: BillViewModel,
    bills: List<Bill>
) {
    val context = LocalContext.current
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Tamam Purane Bills (Invoice History):",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        if (bills.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Abhi tak koi bill nahi banaya gaya.",
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            "'Naya Bill' tab me ja kar pehla invoice banayein.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(bills) { bill ->
                // Basic decoding to find total items count
                val itemsList: List<BillItem> = try {
                    viewModel.billItemsAdapter.fromJson(bill.itemsJson) ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }

                Card(
                    modifier = Modifier.fillMaxWidth().testTag("history_bill_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bill #100${bill.id}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 15.sp
                            )

                            // Status badge
                            Surface(
                                color = if (bill.isPaid) Color(0xFFC8E6C9) else Color(0xFFFFCDD2),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (bill.isPaid) "PAID" else "UNPAID",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bill.isPaid) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Customer: ${bill.customerName.ifBlank { "Walking Customer" }}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )

                        if (bill.customerPhone.isNotBlank()) {
                            Text(
                                text = "Phone: ${bill.customerPhone}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Text(
                            text = "Items: ${itemsList.size} items",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.outline
                        )

                        Text(
                            text = "Date: ${sdf.format(Date(bill.timestamp))}",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
                        )

                        Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                val invoiceSubtotal = itemsList.sumOf { it.price * it.quantity }
                                val invoiceTotal = invoiceSubtotal - bill.discount + bill.tax

                                Text("Total Raqam:", fontSize = 10.sp, color = MaterialTheme.colorScheme.outline)
                                Text("Rs. $invoiceTotal", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val pdfFile = PdfShareHelper.generatePdf(context, bill)
                                        if (pdfFile != null) {
                                            PdfShareHelper.sharePdf(context, pdfFile)
                                        } else {
                                            Toast.makeText(context, "PDF share me masla hua!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp).testTag("history_share_pdf_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share PDF", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("PDF Bhejein", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                IconButton(
                                    onClick = { viewModel.deleteBill(bill) },
                                    modifier = Modifier.size(34.dp).testTag("history_delete_bill_btn")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Record", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
