package com.example.data.repository

import com.example.data.local.CartItemEntity
import com.example.data.local.CartItemRelation
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderWithItemsRelation
import com.example.data.local.ProServeDao
import com.example.data.local.ProductEntity
import com.example.data.local.ProductReviewEntity
import com.example.data.local.SeedData
import com.example.data.local.ServiceRequestEntity
import com.example.data.model.AppConstants
import kotlinx.coroutines.flow.Flow
import java.util.Locale

class ProServeRepository(private val dao: ProServeDao) {

    val products: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val cartItems: Flow<List<CartItemRelation>> = dao.observeCart()
    val orders: Flow<List<OrderWithItemsRelation>> = dao.observeOrdersWithItems()
    val serviceRequests: Flow<List<ServiceRequestEntity>> = dao.observeServiceRequests()

    suspend fun ensureSeeded() {
        if (dao.countProducts() == 0) {
            dao.insertProducts(SeedData.products)
        }
    }

    suspend fun saveProduct(product: ProductEntity) {
        dao.upsertProductSafe(product)
    }

    suspend fun getLocalProductsOnce(): List<ProductEntity> = dao.getAllProductsOnce()

    suspend fun syncCloudProducts(cloudProducts: List<ProductEntity>) {
        if (cloudProducts.isEmpty()) return
        val existingById = dao.getAllProductsOnce().associateBy { it.id }
        val merged = cloudProducts.map { incoming ->
            val local = existingById[incoming.id]
            incoming.copy(
                customPhotoPath = if (!incoming.cloudPhotoBase64.isNullOrBlank()) null else local?.customPhotoPath
            )
        }
        dao.upsertProductsSafe(merged)
    }

    suspend fun deleteProduct(productId: String) {
        dao.deleteProductById(productId)
    }

    suspend fun addToCart(product: ProductEntity, quantity: Int, includeInstallation: Boolean) {
        val existing = dao.getCartItem(product.id)
        if (existing != null) {
            val newQty = (existing.quantity + quantity).coerceAtMost(product.stockCount)
            dao.upsertCartItem(
                existing.copy(
                    quantity = newQty,
                    includeInstallation = existing.includeInstallation || includeInstallation
                )
            )
        } else {
            dao.upsertCartItem(
                CartItemEntity(
                    productId = product.id,
                    quantity = quantity.coerceIn(1, product.stockCount),
                    includeInstallation = if (product.installationEligible) includeInstallation else false
                )
            )
        }
    }

    suspend fun setCartQuantity(productId: String, quantity: Int) {
        if (quantity <= 0) {
            dao.removeCartItem(productId)
        } else {
            dao.updateCartQuantity(productId, quantity)
        }
    }

    suspend fun setCartInstallation(productId: String, include: Boolean) {
        dao.updateCartInstallation(productId, include)
    }

    suspend fun removeFromCart(productId: String) {
        dao.removeCartItem(productId)
    }

    suspend fun placeOrder(
        cart: List<CartItemRelation>,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        deliveryPincode: String,
        paymentMethod: String,
        customerNote: String = ""
    ): OrderEntity {
        val subtotal = cart.sumOf { it.product.price * it.cartItem.quantity }
        val installationTotal = cart.sumOf {
            if (it.cartItem.includeInstallation && it.product.installationEligible) {
                it.product.installationFee * it.cartItem.quantity
            } else {
                0.0
            }
        }
        val deliveryFee = if (subtotal >= AppConstants.FREE_DELIVERY_THRESHOLD) {
            0.0
        } else {
            AppConstants.STANDARD_DELIVERY_FEE
        }
        val total = subtotal + installationTotal + deliveryFee
        val itemCount = cart.sumOf { it.cartItem.quantity }
        val suffix = (System.currentTimeMillis() % 100000).toInt()
        val orderNumber = String.format(Locale.US, "PS-%05d", suffix)

        val orderEntity = OrderEntity(
            orderNumber = orderNumber,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            deliveryAddress = deliveryAddress.trim(),
            deliveryCity = deliveryCity.trim(),
            deliveryPincode = deliveryPincode.trim(),
            paymentMethod = paymentMethod,
            subtotal = subtotal,
            installationTotal = installationTotal,
            deliveryFee = deliveryFee,
            totalAmount = total,
            status = "Placed",
            itemCount = itemCount,
            customerNote = customerNote.trim()
        )

        val items = cart.map { relation ->
            OrderItemEntity(
                orderId = 0,
                productId = relation.product.id,
                productName = relation.product.name,
                brand = relation.product.brand,
                modelCode = relation.product.modelCode,
                imageKey = relation.product.imageKey,
                unitPrice = relation.product.price,
                quantity = relation.cartItem.quantity,
                includeInstallation = relation.cartItem.includeInstallation && relation.product.installationEligible,
                installationFee = if (relation.product.installationEligible) relation.product.installationFee else 0.0
            )
        }

        val generatedId = dao.placeOrderTransaction(orderEntity, items)
        return orderEntity.copy(id = generatedId)
    }

    suspend fun advanceOrderStatus(order: OrderEntity) {
        val steps = AppConstants.ORDER_STATUS_STEPS
        val idx = steps.indexOf(order.status)
        if (idx in 0 until steps.lastIndex) {
            dao.updateOrderStatus(order.id, steps[idx + 1])
        }
    }

    suspend fun cancelOrder(orderId: Long) {
        dao.updateOrderStatus(orderId, "Cancelled")
    }

    suspend fun submitServiceRequest(
        serviceType: String,
        applianceCategory: String,
        productName: String,
        brandModel: String,
        issueDescription: String,
        urgency: String,
        preferredDate: String,
        preferredSlot: String,
        customerName: String,
        customerPhone: String,
        address: String,
        photoUri: String?
    ): ServiceRequestEntity {
        val visitFee = when (serviceType) {
            "Battery Replace" -> AppConstants.BATTERY_FEE
            "Strap & Glass" -> AppConstants.STRAP_GLASS_FEE
            "Wall Clock Repair" -> AppConstants.WALL_CLOCK_REPAIR_FEE
            else -> if (urgency.startsWith("Priority")) AppConstants.PRIORITY_SERVICING_FEE else AppConstants.FULL_SERVICING_FEE
        }
        val suffix = (System.currentTimeMillis() % 100000).toInt()
        val ticketNumber = String.format(Locale.US, "SRV-%05d", suffix)

        val request = ServiceRequestEntity(
            ticketNumber = ticketNumber,
            serviceType = serviceType,
            applianceCategory = applianceCategory,
            productName = productName.trim(),
            brandModel = brandModel.trim(),
            issueDescription = issueDescription.trim(),
            urgency = urgency,
            preferredDate = preferredDate.trim(),
            preferredSlot = preferredSlot,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            address = address.trim(),
            estimatedVisitFee = visitFee,
            status = "Requested",
            technicianName = null,
            technicianPhone = null,
            technicianSpecialty = null,
            technicianRating = null,
            photoUri = photoUri
        )

        val generatedId = dao.insertServiceRequest(request)
        return request.copy(id = generatedId)
    }

    suspend fun advanceServiceStatus(request: ServiceRequestEntity) {
        val steps = AppConstants.SERVICE_STATUS_STEPS
        val idx = steps.indexOf(request.status)
        if (idx in 0 until steps.lastIndex) {
            val nextStatus = steps[idx + 1]
            if (nextStatus == "Technician Assigned" && request.technicianName == null) {
                val tech = SeedData.technicianForCategory(request.applianceCategory)
                dao.updateServiceRequestStatusAndTech(
                    requestId = request.id,
                    status = nextStatus,
                    techName = tech.name,
                    techPhone = tech.phone,
                    techSpecialty = tech.specialty,
                    techRating = tech.rating
                )
            } else {
                dao.updateServiceRequestStatus(request.id, nextStatus)
            }
        }
    }

    suspend fun cancelServiceRequest(requestId: Long) {
        dao.updateServiceRequestStatus(requestId, "Cancelled")
    }

    fun observeReviewsForProduct(productId: String): Flow<List<ProductReviewEntity>> {
        return dao.observeReviewsForProduct(productId)
    }

    suspend fun submitProductReview(
        productId: String,
        reviewerName: String,
        rating: Int,
        comment: String,
        photoPath: String?
    ): ProductReviewEntity {
        val review = ProductReviewEntity(
            productId = productId,
            reviewerName = reviewerName.trim(),
            rating = rating.coerceIn(1, 5),
            comment = comment.trim(),
            photoPath = photoPath
        )
        val generatedId = dao.addReviewAndUpdateRating(review)
        return review.copy(id = generatedId)
    }
}

