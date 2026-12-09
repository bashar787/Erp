package com.example.erp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFFD71936),
                    background = Color(0xFFF2F2F5)
                )
            ) {
                Scaffold(
                    bottomBar = {
                        NavigationBar(containerColor = Color.White) {
                            NavigationBarItem(icon = { Icon(Icons.Default.Home, null) }, label = { Text("الرئيسية") }, selected = true, onClick = { })
                            NavigationBarItem(icon = { Icon(Icons.Default.List, null) }, label = { Text("الأصناف") }, selected = false, onClick = { })
                            FloatingActionButton(
                                onClick = { },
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
                    Column(modifier = Modifier.padding(paddingValues).fillMaxSize().padding(16.dp)) {
                        Text("لوحة التحكم", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("مرحباً بك في نظام ERP", color = Color.Gray)
                    }
                }
            }
        }
    }
}
