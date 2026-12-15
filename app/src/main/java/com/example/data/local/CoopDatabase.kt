package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0L,
    val productId: String,
    val sizeId: String,
    val extraIdsCsv: String,
    val quantity: Int,
    val specialInstructions: String,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_categories")
data class LocalCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val sortOrder: Int,
    val enabled: Boolean
)

@Entity(tableName = "guest_orders")
data class GuestOrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: String,
    val customerName: String,
    val phone: String,
    val email: String,
    val fulfillmentType: String,
    val deliveryAddress: String,
    val suburb: String,
    val deliveryInstructions: String,
    val paymentMethod: String,
    val orderNotes: String,
    val itemsEncoded: String,
    val subtotalCents: Int,
    val deliveryFeeCents: Int,
    val totalCents: Int,
    val status: String,
    val estimatedMinutes: Int,
    val createdAtEpochMs: Long
)

@Entity(tableName = "guest_profile")
data class GuestProfileEntity(
    @PrimaryKey val id: Int = 1,
    val fullName: String,
    val phone: String,
    val email: String,
    val defaultSuburb: String,
    val defaultAddress: String,
    val dietaryNote: String
)

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY addedAtEpochMs ASC")
    fun observeCartItems(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE productId = :productId AND sizeId = :sizeId AND extraIdsCsv = :extraIdsCsv AND specialInstructions = :specialInstructions LIMIT 1")
    suspend fun findMatchingItem(
        productId: String,
        sizeId: String,
        extraIdsCsv: String,
        specialInstructions: String
    ): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :quantity WHERE rowId = :rowId")
    suspend fun updateQuantity(rowId: Long, quantity: Int)

    @Query("DELETE FROM cart_items WHERE rowId = :rowId")
    suspend fun deleteCartItem(rowId: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()
}

@Dao
interface LocalCategoryDao {
    @Query("SELECT * FROM local_categories ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<LocalCategoryEntity>>

    @Query("SELECT COUNT(*) FROM local_categories")
    suspend fun countCategories(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(categories: List<LocalCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategory(category: LocalCategoryEntity)

    @Query("DELETE FROM local_categories WHERE id = :id")
    suspend fun deleteCategory(id: String)
}

@Dao
interface GuestOrderDao {
    @Query("SELECT * FROM guest_orders ORDER BY createdAtEpochMs DESC")
    fun observeGuestOrders(): Flow<List<GuestOrderEntity>>

    @Query("SELECT * FROM guest_orders WHERE id = :orderId LIMIT 1")
    fun observeGuestOrder(orderId: String): Flow<GuestOrderEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuestOrder(order: GuestOrderEntity)

    @Query("UPDATE guest_orders SET status = :status, estimatedMinutes = :estimatedMinutes WHERE id = :orderId")
    suspend fun updateGuestOrderStatus(orderId: String, status: String, estimatedMinutes: Int)

    @Query("SELECT * FROM guest_profile WHERE id = 1 LIMIT 1")
    fun observeGuestProfile(): Flow<GuestProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGuestProfile(profile: GuestProfileEntity)
}

@Database(
    entities = [
        CartItemEntity::class,
        LocalCategoryEntity::class,
        GuestOrderEntity::class,
        GuestProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CoopDatabase : RoomDatabase() {
    abstract fun cartDao(): CartDao
    abstract fun localCategoryDao(): LocalCategoryDao
    abstract fun guestOrderDao(): GuestOrderDao

    companion object {
        @Volatile
        private var instance: CoopDatabase? = null

        fun getInstance(context: Context): CoopDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoopDatabase::class.java,
                    "cozy_coop_corner.db"
                ).build().also { instance = it }
            }
        }
    }
}
