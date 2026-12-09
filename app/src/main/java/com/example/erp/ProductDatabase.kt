package com.example.erp

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- جداول المنتجات ---
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val barcode: String = "",
    val category: String = "عام",
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val quantity: Double = 0.0,
    val imageUri: String? = null
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>
    @Insert
    suspend fun insertProduct(product: Product)
}

// --- جداول الموردين وكشف الحساب ---
@Entity(tableName = "suppliers")
data class Supplier(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String = ""
)

@Entity(tableName = "ledger_transactions")
data class LedgerTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val supplierId: Int,
    val date: Long = System.currentTimeMillis(),
    val description: String, // مثلاً: "شراء بضاعة" أو "دفعة نقدية"
    val amount: Double,
    val isDebit: Boolean // true = أحمر (عليه/مدين)، false = أخضر (له/دائن)
)

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    fun getAllSuppliers(): Flow<List<Supplier>>
    @Insert
    suspend fun insertSupplier(supplier: Supplier)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledger_transactions WHERE supplierId = :supplierId ORDER BY date DESC")
    fun getTransactionsForSupplier(supplierId: Int): Flow<List<LedgerTransaction>>
    @Insert
    suspend fun insertTransaction(transaction: LedgerTransaction)
}

@Database(
    entities = [Product::class, Supplier::class, LedgerTransaction::class], 
    version = 4, 
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun supplierDao(): SupplierDao
    abstract fun ledgerDao(): LedgerDao
}
