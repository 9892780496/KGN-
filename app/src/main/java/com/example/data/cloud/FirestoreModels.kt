package com.example.data.cloud

import androidx.annotation.Keep
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceRequestEntity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudProduct(
    @DocumentId val id: String = "",
    val name: String = "",
    val brand: String = "",
    val modelCode: String = "",
    val category: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val rating: Double = 4.5,
    val reviewCount: Long = 0L,
    val stockCount: Long = 0L,
    val warrantyMonths: Long = 12L,
    val installationEligible: Boolean = false,
    val installationFee: Double = 0.0,
    val imageKey: String = "wrist",
    val badge: String? = null,
    val specsPacked: String = "",
    val photoBase64: String? = null,
    val catalogPublic: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toProductEntity(): ProductEntity = ProductEntity(
        id = id,
        name = name.ifBlank { "Watch" },
        brand = brand.ifBlank { "KGN" },
        modelCode = modelCode.ifBlank { id },
        category = category.ifBlank { "Wristwatches" },
        description = description,
        price = price.coerceAtLeast(1.0),
        originalPrice = originalPrice.coerceAtLeast(price),
        rating = rating.coerceIn(0.0, 5.0),
        reviewCount = reviewCount.toInt().coerceAtLeast(0),
        stockCount = stockCount.toInt().coerceAtLeast(0),
        warrantyMonths = warrantyMonths.toInt().coerceAtLeast(0),
        installationEligible = installationEligible,
        installationFee = installationFee.coerceAtLeast(0.0),
        imageKey = imageKey.ifBlank { "wrist" },
        badge = badge?.takeIf { it.isNotBlank() },
        specsPacked = specsPacked,
        customPhotoPath = null,
        cloudPhotoBase64 = photoBase64?.takeIf { it.isNotBlank() }
    )
}

fun ProductEntity.toCloudCreateMap(adminUid: String, photoBase64: String?): Map<String, Any> {
    val cleanBadge = badge?.trim()?.take(40)?.takeIf { it.isNotBlank() }
    val cleanPhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 260_000 }
    val raw = linkedMapOf<String, Any?>(
        "name" to name.trim().take(120).ifBlank { "Watch" },
        "brand" to brand.trim().take(80).ifBlank { "KGN" },
        "modelCode" to modelCode.trim().take(60).ifBlank { id.take(60) },
        "category" to category.trim().take(60).ifBlank { "Wristwatches" },
        "description" to description.trim().take(1500),
        "price" to price.coerceIn(1.0, 5_000_000.0),
        "originalPrice" to originalPrice.coerceIn(0.0, 5_000_000.0),
        "rating" to rating.coerceIn(0.0, 5.0),
        "reviewCount" to reviewCount.coerceIn(0, 1_000_000).toLong(),
        "stockCount" to stockCount.coerceIn(0, 100_000).toLong(),
        "warrantyMonths" to warrantyMonths.coerceIn(0, 120).toLong(),
        "installationEligible" to installationEligible,
        "installationFee" to installationFee.coerceIn(0.0, 100_000.0),
        "imageKey" to imageKey.trim().take(40).ifBlank { "wrist" },
        "badge" to cleanBadge,
        "specsPacked" to specsPacked.take(1500),
        "photoBase64" to cleanPhoto,
        "catalogPublic" to true,
        "updatedByUid" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
}

fun ProductEntity.toCloudUpdateMap(adminUid: String, photoBase64: String?): Map<String, Any> {
    val cleanBadge = badge?.trim()?.take(40)?.takeIf { it.isNotBlank() }
    val cleanPhoto = photoBase64?.takeIf { it.isNotBlank() && it.length <= 260_000 }
    val raw = linkedMapOf<String, Any?>(
        "name" to name.trim().take(120).ifBlank { "Watch" },
        "brand" to brand.trim().take(80).ifBlank { "KGN" },
        "modelCode" to modelCode.trim().take(60).ifBlank { id.take(60) },
        "category" to category.trim().take(60).ifBlank { "Wristwatches" },
        "description" to description.trim().take(1500),
        "price" to price.coerceIn(1.0, 5_000_000.0),
        "originalPrice" to originalPrice.coerceIn(0.0, 5_000_000.0),
        "rating" to rating.coerceIn(0.0, 5.0),
        "reviewCount" to reviewCount.coerceIn(0, 1_000_000).toLong(),
        "stockCount" to stockCount.coerceIn(0, 100_000).toLong(),
        "warrantyMonths" to warrantyMonths.coerceIn(0, 120).toLong(),
        "installationEligible" to installationEligible,
        "installationFee" to installationFee.coerceIn(0.0, 100_000.0),
        "imageKey" to imageKey.trim().take(40).ifBlank { "wrist" },
        "badge" to cleanBadge,
        "specsPacked" to specsPacked.take(1500),
        "photoBase64" to cleanPhoto,
        "catalogPublic" to true,
        "updatedByUid" to adminUid,
        "updatedAt" to FieldValue.serverTimestamp()
    )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
}

fun OrderEntity.toCloudCreateMap(userId: String, items: List<OrderItemEntity>): Map<String, Any> {
    val summary = items.joinToString(", ") { "${it.quantity}x ${it.productName}" }
        .ifBlank { "$itemCount item(s)" }
        .take(1500)
    val cleanNote = customerNote.trim().take(500).takeIf { it.isNotBlank() }
    val raw = linkedMapOf<String, Any?>(
        "userId" to userId,
        "orderNumber" to orderNumber.trim().take(40).ifBlank { "PS-ORDER" },
        "customerName" to customerName.trim().take(100).ifBlank { "Customer" },
        "customerPhone" to customerPhone.trim().take(25).ifBlank { "000000" },
        "deliveryAddress" to deliveryAddress.trim().take(400).ifBlank { "Mumbai" },
        "deliveryCity" to deliveryCity.trim().take(80).ifBlank { "Mumbai" },
        "deliveryPincode" to deliveryPincode.trim().take(12).ifBlank { "400071" },
        "paymentMethod" to paymentMethod.trim().take(60).ifBlank { "UPI QR Pay" },
        "subtotal" to subtotal.coerceIn(0.0, 10_000_000.0),
        "installationTotal" to installationTotal.coerceIn(0.0, 500_000.0),
        "deliveryFee" to deliveryFee.coerceIn(0.0, 50_000.0),
        "totalAmount" to totalAmount.coerceIn(0.0, 10_550_000.0),
        "status" to "Placed",
        "itemCount" to itemCount.coerceIn(1, 500).toLong(),
        "customerNote" to cleanNote,
        "itemsSummary" to summary,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
    @Suppress("UNCHECKED_CAST")
    return raw.filterValues { it != null } as Map<String, Any>
}

fun ServiceRequestEntity.toCloudCreateMap(userId: String): Map<String, Any> {
    return mapOf(
        "userId" to userId,
        "ticketNumber" to ticketNumber.trim().take(40).ifBlank { "SRV-TICKET" },
        "serviceType" to serviceType.trim().take(80).ifBlank { "Servicing" },
        "applianceCategory" to applianceCategory.trim().take(60).ifBlank { "Wristwatches" },
        "productName" to productName.trim().take(120).ifBlank { "Watch" },
        "brandModel" to brandModel.trim().take(120),
        "issueDescription" to issueDescription.trim().take(1000),
        "urgency" to urgency.trim().take(40).ifBlank { "Standard" },
        "preferredDate" to preferredDate.trim().take(40).ifBlank { "Today" },
        "preferredSlot" to preferredSlot.trim().take(60).ifBlank { "Afternoon" },
        "customerName" to customerName.trim().take(100).ifBlank { "Customer" },
        "customerPhone" to customerPhone.trim().take(25).ifBlank { "000000" },
        "address" to address.trim().take(400).ifBlank { "Mumbai" },
        "estimatedVisitFee" to estimatedVisitFee.coerceIn(0.0, 100_000.0),
        "status" to "Requested",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

fun sanitizeFirestoreId(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return cleaned.take(100).ifBlank { "doc_${System.currentTimeMillis()}" }
}
