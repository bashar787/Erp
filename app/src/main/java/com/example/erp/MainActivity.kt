package com.example.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

// --- إعداد قاعدة البيانات ---
val db = lazy { 
    Room.databaseBuilder(
        com.example.erp.AppContext.context, 
        AppDatabase::class.java, "erp_database"
    ).build() 
}

// سنستخدم هذا الكائن للوصول للسياق (Context) في التطبيق
object AppContext {
    lateinit var context: android.content.Context
}

// --- ViewModel لإدارة البيانات ---
class ProductViewModel : ViewModel() {
    private val dao = db.value.productDao()
    
    val products: StateFlow<List<Product>> = dao.getAllProducts().let { flow ->
        val state = MutableStateFlow<List<Product>>(emptyList())
        viewModelScope.launch {
            flow.collect { list -> state.value = list }
        }
        state
    }

    fun addProduct(name: String, price: Double) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertProduct(Product(name = name, price = price))
        }
    }
}

// --- الواجهة الرئيسية ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppContext.context = applicationContext // تهيئة السياق
        
        setContent {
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

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val viewModel: ProductViewModel = viewModel()
    
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                NavigationBarItem(icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") }, selected = true, onClick = { navController.navigate("home") })
                NavigationBarItem(icon = { Icon(Icons.Default.List, null) }, label = { Text("الأصناف") }, selected = false, onClick = { navController.navigate("products") })
                FloatingActionButton(
                    onClick = { navController.navigate("add_product") },
                    containerColor = Color(0xFFD71936),
                    contentColor = Color.White,
                    modifier = Modifier.offset(y = (-15).dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "إضافة")
                }
                NavigationBarItem(icon = { Icon(Icons.Default.ShoppingCart, null) }, label = { Text("الطلبات") }, selected = false, onClick = { })
                NavigationBarItem(icon = { Icon(Icons.Default.Menu, null) }, label = { Text("المزيد") }, selected = false, onClick = { })
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(paddingValues)
        ) {
            composable("home") { HomeScreen(viewModel) }
            composable("add_product") { AddProductScreen(viewModel) { navController.popBackStack() } }
        }
    }
}

// --- شاشة العرض ---
@Composable
fun HomeScreen(viewModel: ProductViewModel) {
    val products by viewModel.products.collectAsState()
    
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("لوحة التحكم", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("الأصناف المضافة حديثاً:", color = Color.Gray)
        Spacer(modifier = Modifier.height(8.dp))
        
        LazyColumn {
            items(products) { product ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(product.name, style = MaterialTheme.typography.bodyLarge)
                        Text("${product.price} ر.ي", color = Color(0xFFD71936))
                    }
                }
            }
        }
    }
}

// --- شاشة إضافة صنف ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProductScreen(viewModel: ProductViewModel, onSaveSuccess: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("إضافة صنف جديد", style = MaterialTheme.typography.headlineMedium, color = Color(0xFF29292D))
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = name, 
            onValueChange = { name = it }, 
            label = { Text("اسم الصنف (إلزامي)") }, 
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = price, 
            onValueChange = { price = it }, 
            label = { Text("سعر البيع") }, 
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { 
                if (name.isNotBlank()) {
                    viewModel.addProduct(name, price.toDoubleOrNull() ?: 0.0)
                    onSaveSuccess()
                }
            }, 
            modifier = Modifier.fillMaxWidth(), 
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD71936))
        ) {
            Text("حفظ الصنف")
        }
    }
}
