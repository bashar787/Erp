package com.example.erp.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.erp.AppViewModel
import com.example.erp.data.* // الاستيراد الصحيح
import com.example.erp.utils.convertArabicToEnglishNumbers
import com.example.erp.utils.shareProducts
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(viewModel: AppViewModel) {
    val productList by viewModel.products.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("لوحة التحكم", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("التسعيرة", fontWeight = FontWeight.Bold)
            Text("الصنف", fontWeight = FontWeight.Bold)
        }
        Divider(color = Color.Gray, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))
        LazyColumn {
            items(productList.take(5)) { product -> ProductCard(product) }
        }
    }
}

@Composable
fun AllProductsScreen(viewModel: AppViewModel) {
    val productList by viewModel.products.collectAsState()
    val context = LocalContext.current
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedProducts = remember { mutableStateListOf<Product>() }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF2F2F5))) {
        TopAppBar(
            title = { Text(if (isSelectionMode) "تم تحديد ${selectedProducts.size}" else "جميع الأصناف") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
            actions = {
                if (isSelectionMode) {
                    IconButton(onClick = { if (selectedProducts.isNotEmpty()) shareProducts(context, selectedProducts) }) { Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = Color(0xFFD71936)) }
                    IconButton(onClick = { isSelectionMode = false; selectedProducts.clear() }) { Icon(Icons.Default.Close, contentDescription = "إلغاء") }
                } else {
                    TextButton(onClick = { isSelectionMode = true }) { Text("تحديد للمشاركة", color = Color(0xFFD71936)) }
                }
            }
        )
        LazyColumn(modifier = Modifier.padding(16.dp)) {
            items(productList) { product ->
                val isSelected = selectedProducts.contains(product)
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                        if (isSelectionMode) { if (isSelected) selectedProducts.remove(product) else selectedProducts.add(product) }
                    },
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFFFEBEE) else Color.White)
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSelectionMode) Checkbox(checked = isSelected, onCheckedChange = { if (isSelected) selectedProducts.remove(product) else selectedProducts.add(product) })
                            if (product.imageUri != null) AsyncImage(model = product.imageUri, contentDescription = null, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)).padding(end = 8.dp), contentScale = ContentScale.Crop)
                            Text(product.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                        Text("${product.salePrice} ر.ي", color = Color(0xFFD71936), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(product: Product) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${product.salePrice} ر.ي", color = Color(0xFFD71936), fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (product.imageUri != null) AsyncImage(model = product.imageUri, contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).padding(end = 8.dp), contentScale = ContentScale.Crop)
                Text(product.name, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(viewModel: AppViewModel, onSaveSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }

    // متغيرات القسم
    val categories by viewModel.categories.collectAsState()
    var selectedCategory by remember { mutableStateOf("عام") }
    var expanded by remember { mutableStateOf(false) }
    
    // متغيرات نافذة إضافة قسم جديد
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? -> imageUri = uri?.toString() }

    val pVal = convertArabicToEnglishNumbers(purchasePrice).toDoubleOrNull() ?: 0.0
    val sVal = convertArabicToEnglishNumbers(salePrice).toDoubleOrNull() ?: 0.0
    val isPriceInvalid = purchasePrice.isNotBlank() && salePrice.isNotBlank() && sVal <= pVal

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("إضافة صنف جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).clickable { launcher.launch("image/*") }, contentAlignment = Alignment.Center) {
            if (imageUri != null) AsyncImage(model = imageUri, contentDescription = "صورة الصنف", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            else Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Add, contentDescription = null, tint = Color.Gray); Text("إضافة صورة للمنتج", color = Color.Gray) }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف (إلزامي)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("الباركود") }, modifier = Modifier.fillMaxWidth())
        
        Spacer(modifier = Modifier.height(8.dp))
        // --- القائمة المنسدلة للأقسام ---
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("القسم") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("عام") }, onClick = { selectedCategory = "عام"; expanded = false })
                    categories.forEach { category ->
                        DropdownMenuItem(text = { Text(category.name) }, onClick = { selectedCategory = category.name; expanded = false })
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = { showAddCategoryDialog = true }, modifier = Modifier.background(Color(0xFFD71936), RoundedCornerShape(8.dp))) {
                Icon(Icons.Default.Add, contentDescription = "إضافة قسم", tint = Color.White)
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("سعر الشراء") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = salePrice, onValueChange = { salePrice = it }, label = { Text("سعر البيع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), isError = isPriceInvalid)
        
        if (isPriceInvalid) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("⚠️ خطأ: سعر البيع يجب أن يكون أكبر من سعر الشراء!", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { 
                if (name.isNotBlank() && !isPriceInvalid) {
                    viewModel.addProduct(Product(name = name, barcode = barcode, category = selectedCategory, purchasePrice = pVal, salePrice = sVal, quantity = convertArabicToEnglishNumbers(quantity).toDoubleOrNull() ?: 0.0, imageUri = imageUri))
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            enabled = name.isNotBlank() && !isPriceInvalid,
            colors = ButtonDefaults.buttonColors(containerColor = if (isPriceInvalid) Color.Gray else Color(0xFFD71936))
        ) { Text("حفظ الصنف") }
    }

    // نافذة إضافة قسم جديد
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("إضافة قسم جديد") },
            text = {
                OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text("اسم القسم") }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { 
                    if (newCategoryName.isNotBlank()) {
                        viewModel.addCategory(newCategoryName)
                        selectedCategory = newCategoryName // اختياره تلقائياً بعد الإضافة
                        newCategoryName = ""
                        showAddCategoryDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("إلغاء") } }
        )
    }
}
        
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف (إلزامي)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("الباركود") }, modifier = Modifier.fillMaxWidth())
        
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = selectedCategory,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("القسم") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("عام") }, onClick = { selectedCategory = "عام"; expanded = false })
                    categories.forEach { category ->
                        DropdownMenuItem(text = { Text(category.name) }, onClick = { selectedCategory = category.name; expanded = false })
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(onClick = { showAddCategoryDialog = true }, modifier = Modifier.background(Color(0xFFD71936), RoundedCornerShape(8.dp))) {
                Icon(Icons.Default.Add, contentDescription = "إضافة قسم", tint = Color.White)
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("سعر الشراء") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = salePrice, onValueChange = { salePrice = it }, label = { Text("سعر البيع") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(), isError = isPriceInvalid)
        
        if (isPriceInvalid) {
            Spacer(modifier = Modifier.height(4.dp))
            Text("⚠️ خطأ: سعر البيع يجب أن يكون أكبر من سعر الشراء!", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("الكمية") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { 
                if (name.isNotBlank() && !isPriceInvalid) {
                    viewModel.addProduct(Product(name = name, barcode = barcode, category = selectedCategory, purchasePrice = pVal, salePrice = sVal, quantity = convertArabicToEnglishNumbers(quantity).toDoubleOrNull() ?: 0.0, imageUri = imageUri))
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            enabled = name.isNotBlank() && !isPriceInvalid,
            colors = ButtonDefaults.buttonColors(containerColor = if (isPriceInvalid) Color.Gray else Color(0xFFD71936))
        ) { Text("حفظ الصنف") }
    }

    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("إضافة قسم جديد") },
            text = { OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text("اسم القسم") }, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = { 
                    if (newCategoryName.isNotBlank()) {
                        viewModel.addCategory(newCategoryName)
                        selectedCategory = newCategoryName
                        newCategoryName = ""
                        showAddCategoryDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("إلغاء") } }
        )
    }
}

// باقي الشاشات (الموردين، الطلبات، كشف الحساب) كما هي بدون تغيير
@Composable
fun SuppliersScreen(viewModel: AppViewModel, navController: NavController) {
    val supplierList by viewModel.suppliers.collectAsState()
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("add_supplier") }, containerColor = Color(0xFFD71936), contentColor = Color.White) { Icon(Icons.Default.Add, contentDescription = "إضافة مورد") }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF2F2F5))) {
            TopAppBar(title = { Text("الموردين") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White))
            LazyColumn(modifier = Modifier.padding(16.dp)) {
                items(supplierList) { supplier ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { navController.navigate("ledger/${supplier.id}/${supplier.name}") }, colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(supplier.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, tint = Color.Gray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddSupplierScreen(viewModel: AppViewModel, onSaveSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("إضافة مورد جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المورد") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = { if (name.isNotBlank()) { viewModel.addSupplier(Supplier(name = name, phone = phone)); onSaveSuccess() } }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("حفظ المورد") }
    }
}

@Composable
fun LedgerScreen(supplierId: Int, supplierName: String, viewModel: AppViewModel) {
    val transactions by viewModel.getLedger(supplierId).collectAsState(initial = emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var totalBalance = 0.0
    transactions.forEach { if (it.isDebit) totalBalance += it.amount else totalBalance -= it.amount }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF2F2F5))) {
        TopAppBar(title = { Text("كشف حساب: $supplierName") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White))
        Card(modifier = Modifier.fillMaxWidth().padding(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("الرصيد الحالي", color = Color.Gray)
                Text("${String.format("%.2f", totalBalance)} ر.ي", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if(totalBalance >= 0) Color(0xFFD71936) else Color(0xFF4CAF50))
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("الرصيد", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("المبلغ", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("التفاصيل", fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), textAlign = TextAlign.Center)
            Text("التاريخ", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        }
        Divider(color = Color.Gray, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        LazyColumn(modifier = Modifier.weight(1f)) {
            var runningBalance = 0.0
            items(transactions.reversed()) { trx ->
                if (trx.isDebit) runningBalance += trx.amount else runningBalance -= trx.amount
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${String.format("%.2f", runningBalance)}", modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp)
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = if (trx.isDebit) Icons.Default.ArrowDropDown else Icons.Default.ArrowDropUp, contentDescription = null, tint = if (trx.isDebit) Color.Red else Color(0xFF4CAF50))
                        Text("${trx.amount}", color = if (trx.isDebit) Color.Red else Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                    }
                    Text(trx.description, modifier = Modifier.weight(2f), textAlign = TextAlign.Center)
                    val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                    Text(sdf.format(Date(trx.date)), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp)
                }
                Divider(color = Color.LightGray.copy(alpha = 0.5f))
            }
        }
        Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth().padding(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("إضافة حركة / دفعة جديدة") }
    }

    if (showAddDialog) {
        var desc by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var isDebit by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("إضافة حركة جديدة") },
            text = {
                Column {
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("التفاصيل") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = isDebit, onClick = { isDebit = true }); Text("عليه (شراء)") }
                    Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = !isDebit, onClick = { isDebit = false }); Text("له (دفعة)") }
                }
            },
            confirmButton = {
                Button(onClick = { if (desc.isNotBlank() && amount.isNotBlank()) { viewModel.addTransaction(LedgerTransaction(supplierId = supplierId, description = desc, amount = convertArabicToEnglishNumbers(amount).toDoubleOrNull() ?: 0.0, isDebit = isDebit)); showAddDialog = false } }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun OrdersScreen(viewModel: AppViewModel, navController: NavController) {
    val orderList by viewModel.orders.collectAsState()
    Scaffold(
        floatingActionButton = { FloatingActionButton(onClick = { navController.navigate("create_order") }, containerColor = Color(0xFFD71936), contentColor = Color.White) { Icon(Icons.Default.Add, contentDescription = "طلب جديد") } }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).background(Color(0xFFF2F2F5))) {
            TopAppBar(title = { Text("الطلبات والفواتير") }, colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White))
            LazyColumn(modifier = Modifier.padding(16.dp)) {
                items(orderList) { orderWithItems ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("العميل: ${orderWithItems.order.customerName}", fontWeight = FontWeight.Bold)
                                val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                                Text(sdf.format(Date(orderWithItems.order.date)), fontSize = 12.sp, color = Color.Gray)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            orderWithItems.items.forEach { item -> Text("• ${item.productName} (${item.quantity} × ${item.price})", fontSize = 14.sp) }
                            Divider(modifier = Modifier.padding(vertical = 8.dp))
                            Text("الإجمالي: ${orderWithItems.order.totalAmount} ر.ي", color = Color(0xFFD71936), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateOrderScreen(viewModel: AppViewModel, onSaveSuccess: () -> Unit) {
    val productList by viewModel.products.collectAsState()
    var customerName by remember { mutableStateOf("") }
    val cart = remember { mutableStateMapOf<Product, Double>() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).background(Color(0xFFF2F2F5))) {
        Text("إنشاء طلب جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = customerName, onValueChange = { customerName = it }, label = { Text("اسم العميل") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        Text("اختر الأصناف:", fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(productList) { product ->
                val qty = cart[product] ?: 0.0
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(product.name, fontWeight = FontWeight.Bold)
                        Text("${product.salePrice} ر.ي", color = Color(0xFFD71936))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (qty > 0) cart[product] = qty - 1 }) { Icon(Icons.Default.RemoveCircleOutline, null, tint = Color.Red) }
                            Text("$qty", modifier = Modifier.padding(horizontal = 8.dp))
                            IconButton(onClick = { cart[product] = qty + 1 }) { Icon(Icons.Default.AddCircleOutline, null, tint = Color(0xFF4CAF50)) }
                        }
                    }
                }
            }
        }
        val total = cart.entries.sumOf { it.key.salePrice * it.value }
        Text("الإجمالي: $total ر.ي", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFFD71936), modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick = { if (customerName.isNotBlank() && cart.isNotEmpty()) { viewModel.createOrder(customerName, cart); onSaveSuccess() } }, modifier = Modifier.fillMaxWidth(), enabled = customerName.isNotBlank() && cart.isNotEmpty(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("حفظ الطلب") }
    }
}
