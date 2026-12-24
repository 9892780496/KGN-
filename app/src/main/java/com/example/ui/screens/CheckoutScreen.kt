package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CartItemRelation
import com.example.data.local.OrderEntity
import com.example.data.local.ServiceArea
import com.example.data.local.ShopSettings
import com.example.data.model.AppConstants
import com.example.data.model.formatCurrency
import com.example.ui.CartPricing
import com.example.ui.components.ServiceAreaBanner
import com.example.ui.components.StationAreaPicker
import com.example.ui.components.SummaryLine
import com.example.ui.components.UpiQrPaymentCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    cartItems: List<CartItemRelation>,
    pricing: CartPricing,
    shopSettings: ShopSettings,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onEditShopQr: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onPlaceOrder: (
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryCity: String,
        deliveryPincode: String,
        paymentMethod: String,
        customerNote: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedStation by remember { mutableStateOf("Chembur") }
    var address by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("400071") }
    var paymentMethod by remember { mutableStateOf(AppConstants.PAYMENT_METHODS.first()) }
    var customerNote by remember { mutableStateOf("") }
    var showErrors by remember { mutableStateOf(false) }

    val derivedCity = remember(selectedStation) {
        "$selectedStation, ${ServiceArea.cityForStation(selectedStation)}"
    }

    val nameValid = name.trim().length >= 2
    val phoneValid = phone.filter { it.isDigit() }.length >= 7
    val addressValid = address.trim().length >= 6
    val pincodeValid = pincode.trim().length >= 4
    val isFormValid = nameValid && phoneValid && addressValid && pincodeValid

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Checkout", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("checkout_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            if (isFormValid) {
                                onPlaceOrder(name, phone, address, derivedCity, pincode, paymentMethod, customerNote)
                            } else {
                                showErrors = true
                            }
                        },
                        enabled = !isSubmitting && cartItems.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("checkout_place_order_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "${stringResource(R.string.place_order)} • ${formatCurrency(pricing.totalAmount)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ServiceAreaBanner(onConfigureClick = onEditShopQr)

            // Delivery Contact & Address
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Delivery Details",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        isError = showErrors && !nameValid,
                        supportingText = if (showErrors && !nameValid) {
                            { Text("Enter your full name") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        isError = showErrors && !phoneValid,
                        supportingText = if (showErrors && !phoneValid) {
                            { Text("Enter a valid phone number") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )
                    StationAreaPicker(
                        selectedStation = selectedStation,
                        onSelectStation = { selectedStation = it }
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Flat / Shop / Street / Landmark") },
                        minLines = 2,
                        maxLines = 3,
                        isError = showErrors && !addressValid,
                        supportingText = if (showErrors && !addressValid) {
                            { Text("Enter complete delivery address") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = derivedCity,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Station & City") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pincode,
                            onValueChange = { pincode = it },
                            label = { Text("PIN Code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = showErrors && !pincodeValid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.65f)
                                .testTag("checkout_pincode_input")
                        )
                    }
                    OutlinedTextField(
                        value = customerNote,
                        onValueChange = { customerNote = it },
                        label = { Text("Customer Comment / Note (Optional)") },
                        placeholder = { Text("e.g. Call before delivery, gift wrap, or timing") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_comment_input")
                    )
                }
            }

            // Payment Method (zero gateway fees!)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "No online transaction fees — pay directly on delivery or via UPI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AppConstants.PAYMENT_METHODS.forEach { method ->
                        val selected = paymentMethod == method
                        val icon = when {
                            method.contains("UPI") -> Icons.Rounded.QrCode2
                            method.contains("Card") -> Icons.Rounded.CreditCard
                            else -> Icons.Rounded.Payments
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = method }
                                .testTag("payment_option_${method.lowercase().replace(" ", "_").replace("/", "")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { paymentMethod = method }
                                )
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    if (paymentMethod.contains("UPI")) {
                        Spacer(modifier = Modifier.height(6.dp))
                        UpiQrPaymentCard(
                            settings = shopSettings,
                            amount = pricing.totalAmount,
                            note = "ProServe Watch Order",
                            onEditShopQr = onEditShopQr,
                            onCopiedMessage = onCopiedMessage
                        )
                    }
                }
            }

            // Order Summary
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Order Summary (${pricing.itemCount} items)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    cartItems.forEach { rel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${rel.cartItem.quantity}× ${rel.product.name}" +
                                    if (rel.cartItem.includeInstallation && rel.product.installationEligible) " (+Setup)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatCurrency(
                                    (rel.product.price + if (rel.cartItem.includeInstallation && rel.product.installationEligible) rel.product.installationFee else 0.0) * rel.cartItem.quantity
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                    SummaryLine("Subtotal", formatCurrency(pricing.subtotal))
                    if (pricing.installationTotal > 0) {
                        SummaryLine("Sizing / Setup", formatCurrency(pricing.installationTotal))
                    }
                    SummaryLine(
                        "Delivery",
                        if (pricing.deliveryFee == 0.0) "FREE" else formatCurrency(pricing.deliveryFee),
                        valueColor = if (pricing.deliveryFee == 0.0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    SummaryLine("Total Payable", formatCurrency(pricing.totalAmount), emphasize = true)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun OrderConfirmationScreen(
    order: OrderEntity,
    shopSettings: ShopSettings,
    onTrackOrder: () -> Unit,
    onContinueShopping: () -> Unit
) {
    BackHandler(onBack = onContinueShopping)
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Order confirmed",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(52.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Order Placed!",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Thank you, ${order.customerName}. Your order is saved and ready for dispatch.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                SummaryLine("Order ID", order.orderNumber, emphasize = true)
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SummaryLine("Items", "${order.itemCount}")
                SummaryLine("Payment", order.paymentMethod)
                SummaryLine("Deliver to", "${order.deliveryCity}, ${order.deliveryPincode}")
                if (order.customerNote.isNotBlank()) {
                    SummaryLine("Comment", order.customerNote)
                }
                SummaryLine("Total", formatCurrency(order.totalAmount), emphasize = true)
            }
        }
        Spacer(modifier = Modifier.height(26.dp))
        Button(
            onClick = {
                val shareText = buildString {
                    appendLine("New Order - ${shopSettings.shopName}")
                    appendLine("Shop Address: ${shopSettings.shopAddress}")
                    appendLine("Order ID: ${order.orderNumber}")
                    appendLine("Customer: ${order.customerName}")
                    appendLine("Phone: ${order.customerPhone}")
                    appendLine("Area: ${order.deliveryCity} (${order.deliveryPincode})")
                    appendLine("Address: ${order.deliveryAddress}")
                    appendLine("Items: ${order.itemCount}")
                    appendLine("Payment: ${order.paymentMethod}")
                    if (order.customerNote.isNotBlank()) {
                        appendLine("Customer Comment: ${order.customerNote}")
                    }
                    append("Total: ${formatCurrency(order.totalAmount)}")
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Send order via WhatsApp"))
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("order_confirm_share_button")
        ) {
            Text("Send Order to Shop (WhatsApp)")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onTrackOrder,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("order_confirm_track_button")
        ) {
            Text("Track Order")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onContinueShopping,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("order_confirm_shop_button")
        ) {
            Text("Continue Shopping")
        }
    }
}
