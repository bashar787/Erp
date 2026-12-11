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
import com.example.erp.data.*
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

// ... (باقي الشاشات: SuppliersScreen, AddSupplierScreen, LedgerScreen, OrdersScreen, CreateOrderScreen)
// انسخها من الكود السابق بنفس الطريقة وضعها هنا
