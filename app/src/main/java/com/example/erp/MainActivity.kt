package com.example.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.room.Room
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// دالة لتحويل الأرقام العربية إلى إنجليزية
fun convertArabicToEnglishNumbers(input: String): String {
    return input.replace('٠', '0').replace('١', '1').replace('٢', '2')
        .replace('٣', '3').replace('٤', '4').replace('٥', '5')
        .replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
}

object DatabaseProvider {
    private var instance: AppDatabase? = null
    fun getDatabase(context: android.content.Context): AppDatabase {
        return instance ?: synchronized(this) {
            val newInstance = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "erp_database"
            ).fallbackToDestructiveMigration() // مسح البيانات القديمة عند تحديث الجداول
            .build()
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
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertProduct(product)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // إجبار التطبيق على الاتجاه من اليمين لليسار
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme(
                    colorScheme = lightColorScheme(
                        primary = Color(0xFFD71936),
                        background = Color(0xFFF2F2F5)
                    )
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
                NavigationBarItem(icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") }, selected = true, onClick = { })
                NavigationBarItem(icon = { Icon(Icons.Default.List, null) }, label = { Text("الأصناف") }, selected = false, onClick = { })
                FloatingActionButton(
                    onClick = { navController.navigate("add_product") },
                    containerColor = Color(0xFFD71936),
                    contentColor = Color.White,
                    modifier = Modifier.offset(y = (-15).dp)
                ) { Icon(Icons.Default.Add, contentDescription = "إضافة") }
                NavigationBarItem(icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text("الطلبات") }, selected = false, onClick = { })
                NavigationBarItem(icon = { Icon(Icons.Default.Menu, null) }, label = { Text("المزيد") }, selected = false, onClick = { })
            }
        }
    ) { paddingValues ->
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(paddingValues)) {
            
            // الشاشة الرئيسية
            composable("home") { 
                val productList by viewModel.products.collectAsState()
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text("لوحة التحكم", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // رأس الجدول
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("التسعيرة", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text("الصنف", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    Divider(color = Color.Gray, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))
                    
                    LazyColumn {
                        items(productList) { product ->
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    // السعر على اليمين (بسبب RTL)
                                    Text("${product.salePrice} ر.ي", color = Color(0xFFD71936), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                    // اسم الصنف على اليسار
                                    Text(product.name, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }
            
            // شاشة إضافة صنف
            composable("add_product") { 
                var name by remember { mutableStateOf("") }
                var barcode by remember { mutableStateOf("") }
                var category by remember { mutableStateOf("") }
                var purchasePrice by remember { mutableStateOf("") }
                var salePrice by remember { mutableStateOf("") }
                var quantity by remember { mutableStateOf("") }

                Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("إضافة صنف جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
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
                                val finalSalePrice = convertArabicToEnglishNumbers(salePrice).toDoubleOrNull() ?: 0.0
                                val finalPurchasePrice = convertArabicToEnglishNumbers(purchasePrice).toDoubleOrNull() ?: 0.0
                                val finalQuantity = convertArabicToEnglishNumbers(quantity).toDoubleOrNull() ?: 0.0
                                
                                viewModel.addProduct(
                                    Product(
                                        name = name, 
                                        barcode = barcode, 
                                        category = if(category.isBlank()) "عام" else category, 
                                        purchasePrice = finalPurchasePrice, 
                                        salePrice = finalSalePrice, 
                                        quantity = finalQuantity
                                    )
                                )
                                navController.popBackStack()
                            }
                        }, 
                        modifier = Modifier.fillMaxWidth(), 
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))
                    ) {
                        Text("حفظ الصنف")
                    }
                }
            }
        }
    }
}
