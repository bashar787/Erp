package com.example.erp

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.room.Room
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun convertArabicToEnglishNumbers(input: String): String {
    return input.replace('٠', '0').replace('١', '1').replace('٢', '2')
        .replace('٣', '3').replace('٤', '4').replace('٥', '5')
        .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
}

// دالة المشاركة المتعددة (مرة واحدة لكل الصور)
fun shareProducts(context: Context, products: List<Product>) {
    val imageUris = ArrayList<Uri>()
    val textBuilder = StringBuilder()
    textBuilder.append("🛍️ *عرض المنتجات:*\n\n")

    products.forEach { product ->
        textBuilder.append("📌 اسم الصنف: ${product.name}\n")
        if (product.salePrice > 0) textBuilder.append("💰 السعر: ${product.salePrice} ر.ي\n")
        textBuilder.append("-------------------\n")
        
        if (product.imageUri != null) {
            imageUris.add(Uri.parse(product.imageUri))
        }
    }

    val intent = if (imageUris.isNotEmpty()) {
        // إرسال متعدد (كل الصور مرة واحدة)
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, imageUris)
            putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        // نص فقط
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
        }
    }

    intent.setPackage("com.whatsapp")
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        intent.setPackage(null)
        context.startActivity(Intent.createChooser(intent, "مشاركة عبر"))
    }
}

object DatabaseProvider {
    private var instance: AppDatabase? = null
    fun getDatabase(context: android.content.Context): AppDatabase {
        return instance ?: synchronized(this) {
            val newInstance = Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "erp_database"
            ).fallbackToDestructiveMigration().build()
            instance = newInstance; newInstance
        }
    }
}

class AppViewModel(context: android.content.Context) : ViewModel() {
    private val db = DatabaseProvider.getDatabase(context)
    
    val products: StateFlow<List<Product>> = db.productDao().getAllProducts().let { flow ->
        val state = MutableStateFlow<List<Product>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addProduct(product: Product) { viewModelScope.launch(Dispatchers.IO) { db.productDao().insertProduct(product) } }

    val suppliers: StateFlow<List<Supplier>> = db.supplierDao().getAllSuppliers().let { flow ->
        val state = MutableStateFlow<List<Supplier>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addSupplier(supplier: Supplier) { viewModelScope.launch(Dispatchers.IO) { db.supplierDao().insertSupplier(supplier) } }

    fun getLedger(supplierId: Int): Flow<List<LedgerTransaction>> = db.ledgerDao().getTransactionsForSupplier(supplierId)
    fun addTransaction(transaction: LedgerTransaction) { viewModelScope.launch(Dispatchers.IO) { db.ledgerDao().insertTransaction(transaction) } }

    // دوال الطلبات
    val orders: StateFlow<List<OrderWithItems>> = db.orderDao().getAllOrdersWithItems().let { flow ->
        val state = MutableStateFlow<List<OrderWithItems>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }

    fun createOrder(customerName: String, cart: Map<Product, Double>) {
        viewModelScope.launch(Dispatchers.IO) {
            val total = cart.entries.sumOf { it.key.salePrice * it.value }
            val orderId = db.orderDao().insertOrder(OrderEntity(customerName = customerName, totalAmount = total)).toInt()
            
            val items = cart.map { (product, qty) ->
                OrderItemEntity(orderId = orderId, productName = product.name, price = product.salePrice, quantity = qty)
            }
            db.orderDao().insertOrderItems(items)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFD71936), background = Color(0xFFF2F2F5))) {
                    MainScreen()
                }
            }
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val viewModel: AppViewModel = viewModel { AppViewModel(context) }
    
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") }, selected = navController.currentDestination?.route == "home", onClick = { navController.navigate("home") { popUpTo("home") } })
                NavigationBarItem(icon = { Icon(Icons.Default.List, null) }, label = { Text("الأصناف") }, selected = navController.currentDestination?.route == "products", onClick = { navController.navigate("products") { popUpTo("home") } })
                FloatingActionButton(onClick = { navController.navigate("add_product") }, containerColor = Color(0xFFD71936), contentColor = Color.White, modifier = Modifier.offset(y = (-15).dp)) { Icon(Icons.Default.Add, contentDescription = "إضافة") }
                NavigationBarItem(icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text("الطلبات") }, selected = navController.currentDestination?.route == "orders", onClick = { navController.navigate("orders") { popUpTo("home") } })
                NavigationBarItem(icon = { Icon(Icons.Default.People, null) }, label = { Text("الموردين") }, selected = navController.currentDestination?.route == "suppliers", onClick = { navController.navigate("suppliers") { popUpTo("home") } })
            }
        }
    ) { paddingValues ->
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(paddingValues)) {
            composable("home") { HomeScreen(viewModel) }
            composable("products") { AllProductsScreen(viewModel) }
            composable("add_product") { AddProductScreen(viewModel) { navController.popBackStack() } }
            composable("orders") { OrdersScreen(viewModel, navController) }
            composable("create_order") { CreateOrderScreen(viewModel) { navController.popBackStack() } }
            composable("suppliers") { SuppliersScreen(viewModel, navController) }
            composable("add_supplier") { AddSupplierScreen(viewModel) { navController.popBackStack() } }
            composable("ledger/{supplierId}/{supplierName}") { backStackEntry ->
                val supplierId = backStackEntry.arguments?.getString("supplierId")?.toInt() ?: 0
                val supplierName = backStackEntry.arguments?.getString("supplierName") ?: ""
                LedgerScreen(supplierId, supplierName, viewModel)
            }
        }
    }
}

// --- شاشة الطلبات ---
@Composable
fun OrdersScreen(viewModel: AppViewModel, navController: androidx.navigation.NavController) {
    val orderList by viewModel.orders.collectAsState()
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate("create_order") }, containerColor = Color(0xFFD71936), contentColor = Color.White) { Icon(Icons.Default.Add, contentDescription = "طلب جديد") }
        }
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
                            orderWithItems.items.forEach { item ->
                                Text("• ${item.productName} (${item.quantity} × ${item.price})", fontSize = 14.sp)
                            }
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
    // خريطة لحفظ (المنتج -> الكمية)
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
        
        Button(
            onClick = { 
                if (customerName.isNotBlank() && cart.isNotEmpty()) {
                    viewModel.createOrder(customerName, cart)
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            enabled = customerName.isNotBlank() && cart.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))
        ) { Text("حفظ الطلب") }
    }
}

// --- باقي الشاشات السابقة (الرئيسية، الأصناف، إضافة صنف، الموردين) تبقى كما هي ---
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

@Composable
fun AddProductScreen(viewModel: AppViewModel, onSaveSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }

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
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("القسم") }, modifier = Modifier.fillMaxWidth())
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
                    viewModel.addProduct(Product(name = name, barcode = barcode, category = if(category.isBlank()) "عام" else category, purchasePrice = pVal, salePrice = sVal, quantity = convertArabicToEnglishNumbers(quantity).toDoubleOrNull() ?: 0.0, imageUri = imageUri))
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            enabled = name.isNotBlank() && !isPriceInvalid,
            colors = ButtonDefaults.buttonColors(containerColor = if (isPriceInvalid) Color.Gray else Color(0xFFD71936))
        ) { Text("حفظ الصنف") }
    }
}

@Composable
fun SuppliersScreen(viewModel: AppViewModel, navController: androidx.navigation.NavController) {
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
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { navController.navigate("ledger/${supplier.id}/${supplier.name}") },
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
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
        Button(onClick = { 
            if (name.isNotBlank()) { viewModel.addSupplier(Supplier(name = name, phone = phone)); onSaveSuccess() }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("حفظ المورد") }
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
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("التفاصيل (مثال: شراء بضاعة، دفعة)") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = isDebit, onClick = { isDebit = true })
                        Text("عليه (شراء / استحقاق)")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !isDebit, onClick = { isDebit = false })
                        Text("له (دفعة / سداد)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { 
                    if (desc.isNotBlank() && amount.isNotBlank()) {
                        viewModel.addTransaction(LedgerTransaction(supplierId = supplierId, description = desc, amount = convertArabicToEnglishNumbers(amount).toDoubleOrNull() ?: 0.0, isDebit = isDebit))
                        showAddDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}
