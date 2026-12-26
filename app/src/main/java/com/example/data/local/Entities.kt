package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brand: String,
    val modelCode: String,
    val category: String,
    val description: String,
    val price: Double,
    val originalPrice: Double,
    val rating: Double,
    val reviewCount: Int,
    val stockCount: Int,
    val warrantyMonths: Int,
    val installationEligible: Boolean,
    val installationFee: Double,
    val imageKey: String,
    val badge: String?,
    val specsPacked: String,
    val customPhotoPath: String? = null,
    val cloudPhotoBase64: String? = null
)

@Entity(
    tableName = "cart_items",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class CartItemEntity(
    @PrimaryKey val productId: String,
    val quantity: Int,
    val includeInstallation: Boolean,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val deliveryCity: String,
    val deliveryPincode: String,
    val paymentMethod: String,
    val subtotal: Double,
    val installationTotal: Double,
    val deliveryFee: Double,
    val totalAmount: Double,
    val status: String,
    val itemCount: Int,
    val customerNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "order_items",
    foreignKeys = [
        ForeignKey(
            entity = OrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("orderId")]
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val orderId: Long,
    val productId: String,
    val productName: String,
    val brand: String,
    val modelCode: String,
    val imageKey: String,
    val unitPrice: Double,
    val quantity: Int,
    val includeInstallation: Boolean,
    val installationFee: Double
)

@Entity(tableName = "service_requests")
data class ServiceRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ticketNumber: String,
    val serviceType: String,
    val applianceCategory: String,
    val productName: String,
    val brandModel: String,
    val issueDescription: String,
    val urgency: String,
    val preferredDate: String,
    val preferredSlot: String,
    val customerName: String,
    val customerPhone: String,
    val address: String,
    val estimatedVisitFee: Double,
    val status: String,
    val technicianName: String?,
    val technicianPhone: String?,
    val technicianSpecialty: String?,
    val technicianRating: Double?,
    val photoUri: String?,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "product_reviews",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId")]
)
data class ProductReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: String,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

