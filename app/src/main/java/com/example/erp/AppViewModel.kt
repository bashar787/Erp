package com.example.erp

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.erp.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppViewModel(context: Context) : ViewModel() {
    private val db = DatabaseProvider.getDatabase(context)
    
    val products: StateFlow<List<com.example.erp.data.Product>> = db.productDao().getAllProducts().let { flow ->
        val state = MutableStateFlow<List<com.example.erp.data.Product>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addProduct(product: com.example.erp.data.Product) { viewModelScope.launch(Dispatchers.IO) { db.productDao().insertProduct(product) } }

    val suppliers: StateFlow<List<com.example.erp.data.Supplier>> = db.supplierDao().getAllSuppliers().let { flow ->
        val state = MutableStateFlow<List<com.example.erp.data.Supplier>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addSupplier(supplier: com.example.erp.data.Supplier) { viewModelScope.launch(Dispatchers.IO) { db.supplierDao().insertSupplier(supplier) } }

    fun getLedger(supplierId: Int): Flow<List<com.example.erp.data.LedgerTransaction>> = db.ledgerDao().getTransactionsForSupplier(supplierId)
    fun addTransaction(transaction: com.example.erp.data.LedgerTransaction) { viewModelScope.launch(Dispatchers.IO) { db.ledgerDao().insertTransaction(transaction) } }

    val orders: StateFlow<List<com.example.erp.data.OrderWithItems>> = db.orderDao().getAllOrdersWithItems().let { flow ->
        val state = MutableStateFlow<List<com.example.erp.data.OrderWithItems>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    
    // هنا حددنا نوع المنتج بدقة لتفادي أي تضارب
    fun createOrder(customerName: String, cart: Map<com.example.erp.data.Product, Double>) {
        viewModelScope.launch(Dispatchers.IO) {
            val total = cart.entries.sumOf { it.key.salePrice * it.value }
            val orderId = db.orderDao().insertOrder(OrderEntity(customerName = customerName, totalAmount = total)).toInt()
            val items = cart.map { (product, qty) ->
                OrderItemEntity(orderId = orderId, productName = product.name, price = product.salePrice, quantity = qty)
            }
            db.orderDao().insertOrderItems(items)
        }
    }

    val categories: StateFlow<List<com.example.erp.data.CategoryEntity>> = db.categoryDao().getAllCategories().let { flow ->
        val state = MutableStateFlow<List<com.example.erp.data.CategoryEntity>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addCategory(name: String) {
        viewModelScope.launch(Dispatchers.IO) { db.categoryDao().insertCategory(CategoryEntity(name = name)) }
    }
}
