package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.ProServeDatabase
import com.example.data.local.ShopSettingsStore
import com.example.data.repository.ProServeRepository
import com.example.ui.ActiveScreen
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.ShopQrSettingsDialog
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.OrderConfirmationScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OwnerAdminScreen
import com.example.ui.screens.OwnerPinDialog
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ServiceBookingScreen
import com.example.ui.screens.ServiceConfirmationScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.screens.ServiceScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.ProServeTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProServeTheme {
                AppContent()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppContent() {
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val viewModel: MainViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        val cloudRepo = CloudSyncRepository(db)
                        val localRepo = ProServeRepository(
                            ProServeDatabase.getDatabase(app).proServeDao()
                        )
                        val settingsStore = ShopSettingsStore(app)
                        MainViewModel(
                            repository = localRepo,
                            settingsStore = settingsStore,
                            cloudRepository = cloudRepo,
                            currentUserId = user.uid,
                            currentUserEmail = user.email.orEmpty(),
                            isOwnerCloudConnected = cloudRepo.isVerifiedOwner(user)
                        )
                    }
                }
            )
            ProServeApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProServeApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartPricing by viewModel.cartPricing.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val serviceRequests by viewModel.serviceRequests.collectAsStateWithLifecycle()
    val shopSettings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var showShopQrDialog by remember { mutableStateOf(false) }
    var showOwnerPinDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val overlay = activeScreen) {
            is ActiveScreen.ProductDetail -> {
                val product = allProducts.find { it.id == overlay.productId }
                val reviews by remember(overlay.productId) {
                    viewModel.observeReviewsForProduct(overlay.productId)
                }.collectAsStateWithLifecycle(initialValue = emptyList())
                if (product != null) {
                    ProductDetailScreen(
                        product = product,
                        reviews = reviews,
                        onBack = viewModel::navigateBack,
                        onAddToCart = { qty, install ->
                            viewModel.addToCart(product, qty, install, goToCheckout = false)
                        },
                        onBuyNow = { qty, install ->
                            viewModel.addToCart(product, qty, install, goToCheckout = true)
                        },
                        onRequestServiceForModel = {
                            viewModel.openServiceBooking(
                                category = product.category,
                                productName = product.name,
                                brandModel = "${product.brand} ${product.modelCode}",
                                serviceType = if (product.category == "Wall Clocks") "Wall Clock Repair" else "Battery Replace"
                            )
                        },
                        onSubmitReview = { name, rating, comment, photoUri ->
                            viewModel.submitProductReview(product.id, name, rating, comment, photoUri)
                        }
                    )
                }
            }

            ActiveScreen.Checkout -> {
                CheckoutScreen(
                    cartItems = cartItems,
                    pricing = cartPricing,
                    shopSettings = shopSettings,
                    isSubmitting = isSubmitting,
                    onBack = viewModel::navigateBack,
                    onEditShopQr = { showShopQrDialog = true },
                    onCopiedMessage = viewModel::showMessage,
                    onPlaceOrder = viewModel::placeOrder
                )
            }

            is ActiveScreen.OrderConfirmation -> {
                OrderConfirmationScreen(
                    order = overlay.order,
                    shopSettings = shopSettings,
                    onTrackOrder = {
                        viewModel.selectTab(AppTab.ORDERS)
                        viewModel.openOrderDetail(overlay.order.id)
                    },
                    onContinueShopping = {
                        viewModel.selectTab(AppTab.SHOP)
                    }
                )
            }

            is ActiveScreen.OrderDetail -> {
                val relation = orders.find { it.order.id == overlay.orderId }
                if (relation != null) {
                    OrderDetailScreen(
                        relation = relation,
                        shopSettings = shopSettings,
                        onBack = viewModel::navigateBack,
                        onEditShopQr = { showShopQrDialog = true },
                        onCopiedMessage = viewModel::showMessage,
                        onAdvanceStatus = viewModel::advanceOrderStatus,
                        onCancelOrder = viewModel::cancelOrder,
                        onRequestInstallOrService = { name, brandModel ->
                            viewModel.openServiceBooking(
                                productName = name,
                                brandModel = brandModel,
                                serviceType = "Full Servicing"
                            )
                        }
                    )
                }
            }

            is ActiveScreen.ServiceBooking -> {
                ServiceBookingScreen(
                    prefillCategory = overlay.prefillCategory,
                    prefillProduct = overlay.prefillProduct,
                    prefillBrandModel = overlay.prefillBrandModel,
                    prefillServiceType = overlay.prefillServiceType,
                    isSubmitting = isSubmitting,
                    onBack = viewModel::navigateBack,
                    onSubmit = viewModel::submitServiceRequest
                )
            }

            is ActiveScreen.ServiceConfirmation -> {
                ServiceConfirmationScreen(
                    request = overlay.request,
                    shopSettings = shopSettings,
                    onViewTicket = {
                        viewModel.selectTab(AppTab.SERVICE)
                        viewModel.openServiceDetail(overlay.request.id)
                    },
                    onDone = {
                        viewModel.selectTab(AppTab.SERVICE)
                    }
                )
            }

            is ActiveScreen.ServiceDetail -> {
                val request = serviceRequests.find { it.id == overlay.requestId }
                if (request != null) {
                    ServiceDetailScreen(
                        request = request,
                        shopSettings = shopSettings,
                        onBack = viewModel::navigateBack,
                        onEditShopQr = { showShopQrDialog = true },
                        onCopiedMessage = viewModel::showMessage,
                        onAdvanceStatus = viewModel::advanceServiceStatus,
                        onCancelRequest = viewModel::cancelServiceRequest
                    )
                }
            }

            ActiveScreen.OwnerAdmin -> {
                OwnerAdminScreen(
                    shopSettings = shopSettings,
                    products = allProducts,
                    orders = orders,
                    serviceRequests = serviceRequests,
                    onBack = viewModel::navigateBack,
                    onOpenQrSettings = { showShopQrDialog = true },
                    onUpdatePin = viewModel::updateOwnerPin,
                    onSaveProduct = viewModel::saveProduct,
                    onDeleteProduct = viewModel::deleteProduct,
                    onOpenOrderDetail = viewModel::openOrderDetail,
                    onAdvanceOrder = viewModel::advanceOrderStatus,
                    onOpenServiceDetail = viewModel::openServiceDetail,
                    onAdvanceService = viewModel::advanceServiceStatus,
                    isOwnerCloudConnected = viewModel.isOwnerCloudConnected,
                    signedInEmail = viewModel.currentUserEmail,
                    onSignOut = {
                        signOutUser(context = context, scope = scope)
                    }
                )
            }

            ActiveScreen.None -> {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val logoPreview = if (LocalInspectionMode.current) {
                                        painterResource(R.drawable.ic_app_logo)
                                    } else {
                                        null
                                    }
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.ic_app_logo,
                                            contentDescription = "KGN Watch Co. logo",
                                            placeholder = logoPreview,
                                            error = logoPreview,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(2.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = when (selectedTab) {
                                            AppTab.SHOP -> stringResource(R.string.app_name)
                                            AppTab.SERVICE -> "Watch Servicing"
                                            AppTab.ORDERS -> "My Orders"
                                            AppTab.CART -> "Shopping Cart"
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showOwnerPinDialog = true },
                                    modifier = Modifier.testTag("topbar_owner_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Owner Control Panel"
                                    )
                                }
                                if (selectedTab != AppTab.CART) {
                                    IconButton(
                                        onClick = { viewModel.selectTab(AppTab.CART) },
                                        modifier = Modifier.testTag("topbar_cart_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (cartPricing.itemCount > 0) {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                                    ) {
                                                        Text("${cartPricing.itemCount}")
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ShoppingCart,
                                                contentDescription = "Open cart"
                                            )
                                        }
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = tab == selectedTab
                                val icon = when (tab) {
                                    AppTab.SHOP -> if (selected) Icons.Rounded.Storefront else Icons.Outlined.Storefront
                                    AppTab.SERVICE -> if (selected) Icons.Rounded.Build else Icons.Outlined.Build
                                    AppTab.ORDERS -> if (selected) Icons.Rounded.ReceiptLong else Icons.Outlined.ReceiptLong
                                    AppTab.CART -> if (selected) Icons.Rounded.ShoppingCart else Icons.Outlined.ShoppingCart
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        if (tab == AppTab.CART && cartPricing.itemCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.secondary,
                                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                                    ) {
                                                        Text("${cartPricing.itemCount}")
                                                    }
                                                }
                                            ) {
                                                Icon(imageVector = icon, contentDescription = tab.label)
                                            }
                                        } else {
                                            Icon(imageVector = icon, contentDescription = tab.label)
                                        }
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Crossfade(
                        targetState = selectedTab,
                        label = "tab_crossfade",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) { tab ->
                        when (tab) {
                            AppTab.SHOP -> ShopScreen(
                                products = filteredProducts,
                                shopSettings = shopSettings,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectCategory,
                                onProductClick = { viewModel.openProductDetail(it.id) },
                                onQuickAdd = { viewModel.addToCart(it, quantity = 1, includeInstallation = false) },
                                onOpenServiceQuickAction = { viewModel.selectTab(AppTab.SERVICE) },
                                onOpenShopQrSettings = { showShopQrDialog = true },
                                onCopiedMessage = viewModel::showMessage
                            )

                            AppTab.SERVICE -> ServiceScreen(
                                serviceRequests = serviceRequests,
                                shopSettings = shopSettings,
                                onBookService = { type ->
                                    viewModel.openServiceBooking(serviceType = type)
                                },
                                onTicketClick = { viewModel.openServiceDetail(it) },
                                onCopiedMessage = viewModel::showMessage
                            )

                            AppTab.ORDERS -> OrdersScreen(
                                orders = orders,
                                onOrderClick = { viewModel.openOrderDetail(it) },
                                onBrowseCatalog = { viewModel.selectTab(AppTab.SHOP) }
                            )

                            AppTab.CART -> CartScreen(
                                cartItems = cartItems,
                                pricing = cartPricing,
                                onIncrement = viewModel::incrementCartItem,
                                onDecrement = viewModel::decrementCartItem,
                                onToggleInstallation = viewModel::toggleCartInstallation,
                                onRemove = viewModel::removeFromCart,
                                onProductClick = { viewModel.openProductDetail(it) },
                                onBrowseCatalog = { viewModel.selectTab(AppTab.SHOP) },
                                onProceedToCheckout = viewModel::openCheckout
                            )
                        }
                    }
                }
            }
        }

        if (showShopQrDialog) {
            ShopQrSettingsDialog(
                initialSettings = shopSettings,
                onDismiss = { showShopQrDialog = false },
                onSave = viewModel::saveShopSettings,
                onPickQrImage = viewModel::saveQrImageFromUri,
                onRemoveQrImage = viewModel::removeQrImage
            )
        }

        if (showOwnerPinDialog) {
            OwnerPinDialog(
                isDefaultPin = viewModel.isUsingDefaultPin(),
                onDismiss = { showOwnerPinDialog = false },
                onVerify = viewModel::verifyOwnerPin,
                onUnlocked = {
                    showOwnerPinDialog = false
                    viewModel.openOwnerAdmin()
                }
            )
        }
    }
}
