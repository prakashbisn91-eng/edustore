package com.edustore.app.core.database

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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Singleton

@Entity(tableName = "cart_items")
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "wishlist_items")
data class WishlistItemEntity(
    @PrimaryKey val productId: String,
    val savedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_progress")
data class PlaybackProgressEntity(
    @PrimaryKey val lectureId: String,
    val positionMs: Long,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface EduStoreDao {
    @Query("SELECT productId FROM cart_items ORDER BY addedAtMs DESC")
    fun observeCartProductIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToCart(item: CartItemEntity)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun removeFromCart(productId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    @Query("SELECT productId FROM wishlist_items ORDER BY savedAtMs DESC")
    fun observeWishlistProductIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToWishlist(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist_items WHERE productId = :productId")
    suspend fun removeFromWishlist(productId: String)

    @Query("SELECT positionMs FROM playback_progress WHERE lectureId = :lectureId LIMIT 1")
    suspend fun getPlaybackPosition(lectureId: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlaybackPosition(entity: PlaybackProgressEntity)
}

@Database(
    entities = [CartItemEntity::class, WishlistItemEntity::class, PlaybackProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class EduStoreDatabase : RoomDatabase() {
    abstract fun eduStoreDao(): EduStoreDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EduStoreDatabase =
        Room.databaseBuilder(context, EduStoreDatabase::class.java, "edustore_local.db").build()

    @Provides
    fun provideDao(db: EduStoreDatabase): EduStoreDao = db.eduStoreDao()
}
