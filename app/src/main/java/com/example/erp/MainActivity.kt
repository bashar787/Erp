package com.example.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.offset // <--- هذا هو السطر الذي كان ناقصاً
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.example.erp.ui.*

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
