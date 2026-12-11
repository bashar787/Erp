package com.example.erp.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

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
    @Insert suspend fun insertProduct(product: Product)
}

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
    val description: String,
    val amount: Double,
    val isDebit: Boolean
)

@Dao
interface SupplierDao {
    @Query("SELECT * FROM suppliers ORDER BY id DESC")
    fun getAllSuppliers(): Flow<List<Supplier>>
    @Insert suspend fun insertSupplier(supplier: Supplier)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledger_transactions WHERE supplierId = :supplierId ORDER BY date DESC")
    fun getTransactionsForSupplier(supplierId: Int): Flow<List<LedgerTransaction>>
    @Insert suspend fun insertTransaction(transaction: LedgerTransaction)
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerName: String,
    val date: Long = System.currentTimeMillis(),
    val totalAmount: Double
)

@Entity(tableName = "order_items")
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val productName: String,
    val price: Double,
    val quantity: Double
)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "orderId") val items: List<OrderItemEntity>
)

@Dao
interface OrderDao {
    @Transaction @Query("SELECT * FROM orders ORDER BY date DESC")
    fun getAllOrdersWithItems(): Flow<List<OrderWithItems>>
    @Insert suspend fun insertOrder(order: OrderEntity): Long
    @Insert suspend fun insertOrderItems(items: List<OrderItemEntity>)
}


@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>
    
    @Insert
    suspend fun insertCategory(category: CategoryEntity)
}
@Database(
    entities = [Product::class, Supplier::class, LedgerTransaction::class, OrderEntity::class, OrderItemEntity::class, CategoryEntity::class], 
    version = 6, exportSchema = false
)
{

abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun supplierDao(): SupplierDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun orderDao(): OrderDao
    abstract fun categoryDao(): CategoryDao
}

object DatabaseProvider {
    private var instance: AppDatabase? = null
    fun getDatabase(context: Context): AppDatabase {
        return instance ?: synchronized(this) {
            val newInstance = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "erp_database")
                .fallbackToDestructiveMigration().build()
            instance = newInstance; newInstance
        }
    }
}
