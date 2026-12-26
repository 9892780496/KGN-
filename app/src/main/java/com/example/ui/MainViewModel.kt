package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.CartItemRelation
import com.example.data.local.OrderEntity
import com.example.data.local.OrderItemEntity
import com.example.data.local.OrderWithItemsRelation
import com.example.data.local.ProductEntity
import com.example.data.local.ServiceRequestEntity
import com.example.data.local.ShopSettings
import com.example.data.local.ShopSettingsStore
import com.example.data.model.AppConstants
import com.example.data.repository.ProServeRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(val label: String) {
    SHOP("Shop"),
    SERVICE("Service"),
    ORDERS("Orders"),
    CART("Cart")
}

sealed interface ActiveScreen {
    data object None : ActiveScreen
    data class ProductDetail(val productId: String) : ActiveScreen
    data object Checkout : ActiveScreen
    data class OrderConfirmation(val order: OrderEntity) : ActiveScreen
    data class OrderDetail(val orderId: Long) : ActiveScreen
    data class ServiceBooking(
        val prefillCategory: String = "Wristwatches",
        val prefillProduct: String = "",
        val prefillBrandModel: String = "",
        val prefillServiceType: String = "Battery Replace"
    ) : ActiveScreen
    data class ServiceConfirmation(val request: ServiceRequestEntity) : ActiveScreen
    data class ServiceDetail(val requestId: Long) : ActiveScreen
    data object OwnerAdmin : ActiveScreen
}

data class CartPricing(
    val subtotal: Double = 0.0,
    val installationTotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val itemCount: Int = 0,
    val amountToFreeDelivery: Double = AppConstants.FREE_DELIVERY_THRESHOLD
)

class MainViewModel(
    private val repository: ProServeRepository,
    private val settingsStore: ShopSettingsStore,
    private val cloudRepository: CloudSyncRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val isOwnerCloudConnected: Boolean
) : ViewModel() {

    private val _shopSettings = MutableStateFlow(settingsStore.load())
    val shopSettings: StateFlow<ShopSettings> = _shopSettings.asStateFlow()

    private val _selectedTab = MutableStateFlow(AppTab.SHOP)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _activeScreen = MutableStateFlow<ActiveScreen>(ActiveScreen.None)
    val activeScreen: StateFlow<ActiveScreen> = _activeScreen.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val allProducts: StateFlow<List<ProductEntity>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        repository.products,
        _selectedCategory,
        _searchQuery
    ) { products, category, query ->
        val trimmed = query.trim().lowercase()
        products.filter { product ->
            val matchesCategory = category == "All" || product.category == category
            val matchesQuery = trimmed.isEmpty() ||
                product.name.lowercase().contains(trimmed) ||
                product.brand.lowercase().contains(trimmed) ||
                product.modelCode.lowercase().contains(trimmed) ||
                product.category.lowercase().contains(trimmed)
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartItems: StateFlow<List<CartItemRelation>> = repository.cartItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartPricing: StateFlow<CartPricing> = repository.cartItems.map { items ->
        if (items.isEmpty()) {
            CartPricing()
        } else {
            val subtotal = items.sumOf { it.product.price * it.cartItem.quantity }
            val installTotal = items.sumOf {
                if (it.cartItem.includeInstallation && it.product.installationEligible) {
                    it.product.installationFee * it.cartItem.quantity
                } else 0.0
            }
            val delivery = if (subtotal >= AppConstants.FREE_DELIVERY_THRESHOLD) {
                0.0
            } else {
                AppConstants.STANDARD_DELIVERY_FEE
            }
            CartPricing(
                subtotal = subtotal,
                installationTotal = installTotal,
                deliveryFee = delivery,
                totalAmount = subtotal + installTotal + delivery,
                itemCount = items.sumOf { it.cartItem.quantity },
                amountToFreeDelivery = (AppConstants.FREE_DELIVERY_THRESHOLD - subtotal).coerceAtLeast(0.0)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CartPricing())

    val orders: StateFlow<List<OrderWithItemsRelation>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceRequests: StateFlow<List<ServiceRequestEntity>> = repository.serviceRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            if (isOwnerCloudConnected) {
                val localSeed = repository.getLocalProductsOnce()
                cloudRepository.seedCatalogIfEmpty(localSeed)
            }
        }
        startCloudCatalogSync()
    }

    private fun startCloudCatalogSync() {
        viewModelScope.launch {
            cloudRepository.observeCatalogProducts()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Cloud catalog sync paused", firestoreError ?: error)
                }
                .collect { cloudProducts ->
                    if (cloudProducts.isNotEmpty()) {
                        repository.syncCloudProducts(cloudProducts)
                    }
                }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        _activeScreen.value = ActiveScreen.None
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
    }

    fun openProductDetail(productId: String) {
        _activeScreen.value = ActiveScreen.ProductDetail(productId)
    }

    fun openCheckout() {
        if (cartItems.value.isNotEmpty()) {
            _activeScreen.value = ActiveScreen.Checkout
        }
    }

    fun openOrderDetail(orderId: Long) {
        _activeScreen.value = ActiveScreen.OrderDetail(orderId)
    }

    fun openServiceBooking(
        category: String = "Wristwatches",
        productName: String = "",
        brandModel: String = "",
        serviceType: String = "Battery Replace"
    ) {
        _activeScreen.value = ActiveScreen.ServiceBooking(
            prefillCategory = category,
            prefillProduct = productName,
            prefillBrandModel = brandModel,
            prefillServiceType = serviceType
        )
    }

    fun openServiceDetail(requestId: Long) {
        _activeScreen.value = ActiveScreen.ServiceDetail(requestId)
    }

    fun navigateBack() {
        _activeScreen.value = ActiveScreen.None
    }

    fun addToCart(
        product: ProductEntity,
        quantity: Int = 1,
        includeInstallation: Boolean = false,
        goToCheckout: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addToCart(product, quantity, includeInstallation)
            if (goToCheckout) {
                _selectedTab.value = AppTab.CART
                _activeScreen.value = ActiveScreen.Checkout
            } else {
                _snackbarEvents.emit("${product.name} added to cart")
            }
        }
    }

    fun incrementCartItem(item: CartItemRelation) {
        if (item.cartItem.quantity < item.product.stockCount) {
            viewModelScope.launch {
                repository.setCartQuantity(item.product.id, item.cartItem.quantity + 1)
            }
        } else {
            _snackbarEvents.tryEmit("Maximum available stock reached")
        }
    }

    fun decrementCartItem(item: CartItemRelation) {
        viewModelScope.launch {
            repository.setCartQuantity(item.product.id, item.cartItem.quantity - 1)
        }
    }

    fun toggleCartInstallation(productId: String, include: Boolean) {
        viewModelScope.launch {
            repository.setCartInstallation(productId, include)
        }
    }

    fun removeFromCart(productId: String, productName: String) {
        viewModelScope.launch {
            repository.removeFromCart(productId)
            _snackbarEvents.emit("Removed $productName")
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        deliveryPincode: String,
        paymentMethod: String,
        customerNote: String = ""
    ) {
        val currentCart = cartItems.value
        if (currentCart.isEmpty() || _isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val created = repository.placeOrder(
                    cart = currentCart,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    deliveryAddress = deliveryAddress,
                    deliveryCity = deliveryCity,
                    deliveryPincode = deliveryPincode,
                    paymentMethod = paymentMethod,
                    customerNote = customerNote
                )
                val orderItems = currentCart.map { relation ->
                    OrderItemEntity(
                        orderId = created.id,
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
                cloudRepository.uploadOrder(created, orderItems)
                _activeScreen.value = ActiveScreen.OrderConfirmation(created)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarEvents.emit("Could not place order: ${e.message ?: "Please try again"}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun advanceOrderStatus(order: OrderEntity) {
        viewModelScope.launch {
            repository.advanceOrderStatus(order)
            _snackbarEvents.emit("Order ${order.orderNumber} updated")
        }
    }

    fun cancelOrder(order: OrderEntity) {
        viewModelScope.launch {
            repository.cancelOrder(order.id)
            cloudRepository.cancelOrder(order.orderNumber)
            _snackbarEvents.emit("Order ${order.orderNumber} cancelled")
        }
    }

    fun submitServiceRequest(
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
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val created = repository.submitServiceRequest(
                    serviceType = serviceType,
                    applianceCategory = applianceCategory,
                    productName = productName,
                    brandModel = brandModel,
                    issueDescription = issueDescription,
                    urgency = urgency,
                    preferredDate = preferredDate,
                    preferredSlot = preferredSlot,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    address = address,
                    photoUri = photoUri
                )
                cloudRepository.uploadServiceRequest(created)
                _activeScreen.value = ActiveScreen.ServiceConfirmation(created)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _snackbarEvents.emit("Could not submit request: ${e.message ?: "Please try again"}")
            } finally {
                _isSubmitting.value = false
            }
        }
    }

    fun advanceServiceStatus(request: ServiceRequestEntity) {
        viewModelScope.launch {
            repository.advanceServiceStatus(request)
            _snackbarEvents.emit("Ticket ${request.ticketNumber} updated")
        }
    }

    fun cancelServiceRequest(requestId: ServiceRequestEntity) {
        viewModelScope.launch {
            repository.cancelServiceRequest(requestId.id)
            _snackbarEvents.emit("Ticket ${requestId.ticketNumber} cancelled")
        }
    }

    fun saveShopSettings(shopName: String, shopAddress: String, upiId: String, phone: String) {
        val updated = _shopSettings.value.copy(
            shopName = shopName.trim().ifBlank { "KGN Watch Co." },
            shopAddress = shopAddress.trim().ifBlank { _shopSettings.value.shopAddress },
            upiId = upiId.trim(),
            contactPhone = phone.trim()
        )
        settingsStore.save(updated)
        _shopSettings.value = updated
        _snackbarEvents.tryEmit("Shop details & UPI QR saved")
    }

    fun saveQrImageFromUri(uri: Uri) {
        val savedPath = settingsStore.saveQrImageFromUri(uri)
        if (savedPath != null) {
            _shopSettings.value = _shopSettings.value.copy(qrImagePath = savedPath)
            _snackbarEvents.tryEmit("Shop QR photo uploaded")
        } else {
            _snackbarEvents.tryEmit("Could not read selected QR image")
        }
    }

    fun removeQrImage() {
        settingsStore.clearQrImage()
        _shopSettings.value = _shopSettings.value.copy(qrImagePath = null)
        _snackbarEvents.tryEmit("Uploaded QR photo removed")
    }

    fun showMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun openOwnerAdmin() {
        _activeScreen.value = ActiveScreen.OwnerAdmin
    }

    fun isUsingDefaultPin(): Boolean = settingsStore.isUsingDefaultPin()

    fun verifyOwnerPin(pin: String): Boolean = settingsStore.verifyPin(pin)

    fun updateOwnerPin(newPin: String) {
        settingsStore.updatePin(newPin)
        _snackbarEvents.tryEmit("Owner PIN updated")
    }

    fun saveProduct(product: ProductEntity, pickedPhotoUri: Uri?) {
        viewModelScope.launch {
            val photoPath: String?
            val cloudPhotoBase64: String?
            if (pickedPhotoUri != null) {
                photoPath = withContext(Dispatchers.IO) {
                    settingsStore.saveProductPhotoFromUri(product.id, pickedPhotoUri)
                } ?: product.customPhotoPath
                cloudPhotoBase64 = withContext(Dispatchers.IO) {
                    settingsStore.encodeCompressedProductPhotoBase64(pickedPhotoUri)
                } ?: product.cloudPhotoBase64
            } else {
                photoPath = product.customPhotoPath
                cloudPhotoBase64 = product.cloudPhotoBase64
            }

            val updatedProduct = product.copy(
                customPhotoPath = photoPath,
                cloudPhotoBase64 = cloudPhotoBase64
            )
            repository.saveProduct(updatedProduct)

            if (isOwnerCloudConnected) {
                val result = cloudRepository.publishProduct(updatedProduct, cloudPhotoBase64)
                if (result.isSuccess) {
                    _snackbarEvents.emit("Published ${product.name} live to all customers")
                } else {
                    _snackbarEvents.emit("Saved locally. Cloud error: ${result.exceptionOrNull()?.message ?: "Check internet"}")
                }
            } else {
                _snackbarEvents.emit("Saved locally. Sign in with ${CloudSyncRepository.OWNER_EMAIL} to publish live.")
            }
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product.id)
            if (isOwnerCloudConnected) {
                val result = cloudRepository.deleteProduct(product.id)
                if (result.isSuccess) {
                    _snackbarEvents.emit("Deleted ${product.name} live from store")
                } else {
                    _snackbarEvents.emit("Deleted locally. Cloud error: ${result.exceptionOrNull()?.message ?: "Check internet"}")
                }
            } else {
                _snackbarEvents.emit("Deleted ${product.name} locally")
            }
        }
    }

    fun observeReviewsForProduct(productId: String) = repository.observeReviewsForProduct(productId)

    fun submitProductReview(
        productId: String,
        reviewerName: String,
        rating: Int,
        comment: String,
        photoUri: Uri?
    ) {
        viewModelScope.launch {
            val savedPhotoPath = photoUri?.let { settingsStore.saveReviewPhotoFromUri(productId, it) }
            repository.submitProductReview(
                productId = productId,
                reviewerName = reviewerName,
                rating = rating,
                comment = comment,
                photoPath = savedPhotoPath
            )
            _snackbarEvents.emit("Thank you! Your review has been posted.")
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
