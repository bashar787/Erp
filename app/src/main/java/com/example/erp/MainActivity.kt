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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.room.Room
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

fun convertArabicToEnglishNumbers(input: String): String {
    return input.replace('٠', '0').replace('١', '1').replace('٢', '2')
        .replace('٣', '3').replace('٤', '4').replace('٥', '5')
        .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
}

// دالة المشاركة المحدثة (تدعم الصور والنصوص)
fun shareProducts(context: Context, products: List<Product>) {
    val textBuilder = StringBuilder()
    products.forEach { product ->
        textBuilder.append("📌 اسم الصنف: ${product.name}\n")
        if (product.salePrice > 0) textBuilder.append("💰 السعر: ${product.salePrice} ر.ي\n")
        textBuilder.append("-------------------\n")
    }

    val intent = if (products.size == 1 && products.first().imageUri != null) {
        // إذا كان منتجاً واحداً وله صورة، نرسل الصورة مع النص
        Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(products.first().imageUri))
            putExtra(Intent.EXTRA_TEXT, textBuilder.toString())
        }
    } else {
        // إذا كانت عدة منتجات أو بدون صور، نرسل النص فقط (لتجنب مشاكل واتساب)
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
                context.applicationContext,
                AppDatabase::class.java,
                "erp_database"
            ).fallbackToDestructiveMigration().build()
            instance = newInstance
            newInstance
        }
    }
}

class ProductViewModel(context: android.content.Context) : ViewModel() {
    private val dao = DatabaseProvider.getDatabase(context).productDao()
    val products: StateFlow<List<Product>> = dao.getAllProducts().let { flow ->
        val state = MutableStateFlow<List<Product>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addProduct(product: Product) {
        viewModelScope.launch(Dispatchers.IO) { dao.insertProduct(product) }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(primary = Color(0xFFD71936), background = Color(0xFFF2F2F5))
                ) {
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
    val viewModel: ProductViewModel = viewModel { ProductViewModel(context) }
    
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") }, selected = navController.currentDestination?.route == "home", onClick = { navController.navigate("home") { popUpTo("home") } })
                NavigationBarItem(icon = { Icon(Icons.Default.List, null) }, label = { Text("الأصناف") }, selected = navController.currentDestination?.route == "products", onClick = { navController.navigate("products") { popUpTo("home") } })
                FloatingActionButton(onClick = { navController.navigate("add_product") }, containerColor = Color(0xFFD71936), contentColor = Color.White, modifier = Modifier.offset(y = (-15).dp)) { Icon(Icons.Default.Add, contentDescription = "إضافة") }
                NavigationBarItem(icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text("الطلبات") }, selected = false, onClick = { })
                NavigationBarItem(icon = { Icon(Icons.Default.Menu, null) }, label = { Text("المزيد") }, selected = false, onClick = { })
            }
        }
    ) { paddingValues ->
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(paddingValues)) {
            composable("home") { HomeScreen(viewModel) }
            composable("products") { AllProductsScreen(viewModel) }
            composable("add_product") { AddProductScreen(viewModel) { navController.popBackStack() } }
        }
    }
}

@Composable
fun HomeScreen(viewModel: ProductViewModel) {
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
fun AllProductsScreen(viewModel: ProductViewModel) {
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
                    IconButton(onClick = { if (selectedProducts.isNotEmpty()) shareProducts(context, selectedProducts) }) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة", tint = Color(0xFFD71936))
                    }
                    IconButton(onClick = { isSelectionMode = false; selectedProducts.clear() }) {
                        Icon(Icons.Default.Close, contentDescription = "إلغاء")
                    }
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
                            if (isSelectionMode) {
                                Checkbox(checked = isSelected, onCheckedChange = { if (isSelected) selectedProducts.remove(product) else selectedProducts.add(product) })
                            }
                            if (product.imageUri != null) {
                                AsyncImage(model = product.imageUri, contentDescription = null, modifier = Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)).padding(end = 8.dp), contentScale = ContentScale.Crop)
                            }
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
                if (product.imageUri != null) {
                    AsyncImage(model = product.imageUri, contentDescription = null, modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).padding(end = 8.dp), contentScale = ContentScale.Crop)
                }
                Text(product.name, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun AddProductScreen(viewModel: ProductViewModel, onSaveSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var purchasePrice by remember { mutableStateOf("") }
    var salePrice by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<String?>(null) }

    // مشغل اختيار الصور من المعرض
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        imageUri = uri?.toString()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text("إضافة صنف جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        
        // عرض الصورة المختارة أو زر الاختيار
        Box(modifier = Modifier.fillMaxWidth().height(150.dp).background(Color.LightGray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).clickable { launcher.launch("image/*") }, contentAlignment = Alignment.Center) {
            if (imageUri != null) {
                AsyncImage(model = imageUri, contentDescription = "صورة الصنف", modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.Gray)
                    Text("إضافة صورة للمنتج", color = Color.Gray)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الصنف (إلزامي)") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("الباركود") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("القسم") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = purchasePrice, onValueChange = { purchasePrice = it }, label = { Text("سعر الشراء") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = salePrice, onValueChange = { salePrice = it }, label = { Text("سعر البيع") }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("الكمية") }, modifier = Modifier.fillMaxWidth())
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { 
                if (name.isNotBlank()) {
                    viewModel.addProduct(
                        Product(
                            name = name, 
                            barcode = barcode, 
                            category = if(category.isBlank()) "عام" else category, 
                            purchasePrice = convertArabicToEnglishNumbers(purchasePrice).toDoubleOrNull() ?: 0.0, 
                            salePrice = convertArabicToEnglishNumbers(salePrice).toDoubleOrNull() ?: 0.0, 
                            quantity = convertArabicToEnglishNumbers(quantity).toDoubleOrNull() ?: 0.0,
                            imageUri = imageUri
                        )
                    )
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))
        ) { Text("حفظ الصنف") }
    }
}
