package com.example.erp

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. جدول الصنف
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val price: Double
)

// 2. واجهة التحكم بالبيانات (إضافة وقراءة)
@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<Product>>

    @Insert
    suspend fun insertProduct(product: Product)
}

// 3. إنشاء قاعدة البيانات
@Database(entities = [Product::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
