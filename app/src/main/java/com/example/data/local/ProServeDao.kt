package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class CartItemRelation(
    @Embedded val cartItem: CartItemEntity,
    @Relation(
        parentColumn = "productId",
        entityColumn = "id"
    )
    val product: ProductEntity
)

data class OrderWithItemsRelation(
    @Embedded val order: OrderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "orderId"
    )
    val items: List<OrderItemEntity>
)

@Dao
interface ProServeDao {

    // Products
    @Query("SELECT * FROM products ORDER BY id ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllProductsOnce(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Upsert
    suspend fun upsertProductsSafe(products: List<ProductEntity>)

    @Upsert
    suspend fun upsertProductSafe(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(product: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: String)

    // Cart
    @Transaction
    @Query("SELECT * FROM cart_items ORDER BY addedAt DESC")
    fun observeCart(): Flow<List<CartItemRelation>>

    @Query("SELECT * FROM cart_items WHERE productId = :productId LIMIT 1")
    suspend fun getCartItem(productId: String): CartItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCartItem(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :quantity WHERE productId = :productId")
    suspend fun updateCartQuantity(productId: String, quantity: Int)

    @Query("UPDATE cart_items SET includeInstallation = :include WHERE productId = :productId")
    suspend fun updateCartInstallation(productId: String, include: Boolean)

    @Query("DELETE FROM cart_items WHERE productId = :productId")
    suspend fun removeCartItem(productId: String)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    // Orders
    @Transaction
    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeOrdersWithItems(): Flow<List<OrderWithItemsRelation>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(order: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrderItems(items: List<OrderItemEntity>)

    @Query("UPDATE orders SET status = :status WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: Long, status: String)

    @Transaction
    suspend fun placeOrderTransaction(order: OrderEntity, items: List<OrderItemEntity>): Long {
        val orderId = insertOrder(order)
        val withOrderId = items.map { it.copy(orderId = orderId) }
        insertOrderItems(withOrderId)
        clearCart()
        return orderId
    }

    // Service Requests
    @Query("SELECT * FROM service_requests ORDER BY createdAt DESC")
    fun observeServiceRequests(): Flow<List<ServiceRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertServiceRequest(request: ServiceRequestEntity): Long

    @Query(
        """
        UPDATE service_requests 
        SET status = :status,
            technicianName = :techName,
            technicianPhone = :techPhone,
            technicianSpecialty = :techSpecialty,
            technicianRating = :techRating
        WHERE id = :requestId
        """
    )
    suspend fun updateServiceRequestStatusAndTech(
        requestId: Long,
        status: String,
        techName: String?,
        techPhone: String?,
        techSpecialty: String?,
        techRating: Double?
    )

    @Query("UPDATE service_requests SET status = :status WHERE id = :requestId")
    suspend fun updateServiceRequestStatus(requestId: Long, status: String)

    // Product Reviews
    @Query("SELECT * FROM product_reviews WHERE productId = :productId ORDER BY createdAt DESC")
    fun observeReviewsForProduct(productId: String): Flow<List<ProductReviewEntity>>

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getProductById(productId: String): ProductEntity?

    @Query("UPDATE products SET rating = :rating, reviewCount = :reviewCount WHERE id = :productId")
    suspend fun updateProductRating(productId: String, rating: Double, reviewCount: Int)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProductReview(review: ProductReviewEntity): Long

    @Transaction
    suspend fun addReviewAndUpdateRating(review: ProductReviewEntity): Long {
        val id = insertProductReview(review)
        val product = getProductById(review.productId)
        if (product != null) {
            val newCount = product.reviewCount + 1
            val rawAvg = ((product.rating * product.reviewCount) + review.rating) / newCount
            val roundedAvg = kotlin.math.round(rawAvg * 10.0) / 10.0
            updateProductRating(product.id, roundedAvg.coerceIn(1.0, 5.0), newCount)
        }
        return id
    }
}

