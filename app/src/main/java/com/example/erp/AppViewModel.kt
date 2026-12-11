package com.example.erp

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.erp.data.* // استيراد شامل لجميع الجداول
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppViewModel(context: Context) : ViewModel() {
    private val db = DatabaseProvider.getDatabase(context)
    
    val products: StateFlow<List<Product>> = db.productDao().getAllProducts().let { flow ->
        val state = MutableStateFlow<List<Product>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state

    val categories: StateFlow<List<CategoryEntity>> = db.categoryDao().getAllCategories().let { flow ->
    val state = MutableStateFlow<List<CategoryEntity>>(emptyList())
    viewModelScope.launch { flow.collect { list -> state.value = list } }
    state
}

fun addCategory(name: String) {
    viewModelScope.launch(Dispatchers.IO) { db.categoryDao().insertCategory(CategoryEntity(name = name)) }
}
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

    // --- الأقسام (جديد) ---
    val categories: StateFlow<List<CategoryEntity>> = db.categoryDao().getAllCategories().let { flow ->
        val state = MutableStateFlow<List<CategoryEntity>>(emptyList())
        viewModelScope.launch { flow.collect { list -> state.value = list } }
        state
    }
    fun addCategory(name: String) {
        viewModelScope.launch(Dispatchers.IO) { db.categoryDao().insertCategory(CategoryEntity(name = name)) }
    }
}
