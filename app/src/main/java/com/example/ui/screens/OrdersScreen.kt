package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OrderEntity
import com.example.data.local.OrderWithItemsRelation
import com.example.data.local.ShopSettings
import com.example.data.model.AppConstants
import com.example.data.model.formatCurrency
import com.example.data.model.formatDateTime
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalModeNoticeBanner
import com.example.ui.components.ProductVisual
import com.example.ui.components.ProgressTimeline
import com.example.ui.components.StatusChip
import com.example.ui.components.SummaryLine
import com.example.ui.components.UpiQrPaymentCard

@Composable
fun OrdersScreen(
    orders: List<OrderWithItemsRelation>,
    onOrderClick: (Long) -> Unit,
    onBrowseCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (orders.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.ReceiptLong,
            title = "No orders yet",
            subtitle = "Products you order will appear here with live status tracking and receipts.",
            modifier = modifier
        ) {
            Button(
                onClick = onBrowseCatalog,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("orders_browse_button")
            ) {
                Text("Shop Products")
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { LocalModeNoticeBanner() }

        items(orders, key = { it.order.id }) { relation ->
            OrderSummaryCard(
                relation = relation,
                onClick = { onOrderClick(relation.order.id) }
            )
        }
    }
}

@Composable
private fun OrderSummaryCard(
    relation: OrderWithItemsRelation,
    onClick: () -> Unit
) {
    val order = relation.order
    val firstItem = relation.items.firstOrNull()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDateTime(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusChip(status = order.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (firstItem != null) {
                    ProductVisual(
                        imageKey = firstItem.imageKey,
                        contentDescription = firstItem.productName,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (firstItem != null) {
                            if (relation.items.size > 1) {
                                "${firstItem.productName} +${relation.items.size - 1} more"
                            } else {
                                firstItem.productName
                            }
                        } else {
                            "${order.itemCount} items"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${order.itemCount} items  •  ${order.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatCurrency(order.totalAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (order.status != "Cancelled") {
                Spacer(modifier = Modifier.height(14.dp))
                ProgressTimeline(
                    steps = AppConstants.ORDER_STATUS_STEPS,
                    currentStatus = order.status
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    relation: OrderWithItemsRelation,
    shopSettings: ShopSettings,
    onBack: () -> Unit,
    onEditShopQr: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    onAdvanceStatus: (OrderEntity) -> Unit,
    onCancelOrder: (OrderEntity) -> Unit,
    onRequestInstallOrService: (productName: String, brandModel: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val order = relation.order
    val steps = AppConstants.ORDER_STATUS_STEPS
    val stepIdx = steps.indexOf(order.status)
    val canAdvance = order.status != "Cancelled" && stepIdx in 0 until steps.lastIndex
    val nextLabel = if (canAdvance) steps[stepIdx + 1] else ""
    val canCancel = order.status == "Placed" || order.status == "Confirmed"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(order.orderNumber, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("order_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    StatusChip(
                        status = order.status,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Order Progress", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Placed on ${formatDateTime(order.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ProgressTimeline(
                        steps = steps,
                        currentStatus = order.status
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Items (${order.itemCount})", style = MaterialTheme.typography.titleMedium)
                    relation.items.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductVisual(
                                imageKey = item.imageKey,
                                contentDescription = item.productName,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Qty ${item.quantity} • ${item.brand} ${item.modelCode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.includeInstallation) {
                                    Text(
                                        text = "+ Sizing / Wall Mount included",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Text(
                                text = formatCurrency(
                                    (item.unitPrice + if (item.includeInstallation) item.installationFee else 0.0) * item.quantity
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (index < relation.items.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SummaryLine("Subtotal", formatCurrency(order.subtotal))
                    if (order.installationTotal > 0) {
                        SummaryLine("Sizing / Setup", formatCurrency(order.installationTotal))
                    }
                    SummaryLine(
                        "Delivery",
                        if (order.deliveryFee == 0.0) "FREE" else formatCurrency(order.deliveryFee)
                    )
                    SummaryLine("Total (${order.paymentMethod})", formatCurrency(order.totalAmount), emphasize = true)
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(order.customerName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            order.customerPhone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${order.deliveryAddress}, ${order.deliveryCity} - ${order.deliveryPincode}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (order.customerNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Customer Comment: ${order.customerNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (order.paymentMethod.contains("UPI") && order.status != "Cancelled") {
                UpiQrPaymentCard(
                    settings = shopSettings,
                    amount = order.totalAmount,
                    note = "Order ${order.orderNumber}",
                    onEditShopQr = onEditShopQr,
                    onCopiedMessage = onCopiedMessage
                )
            }

            val primaryItem = relation.items.firstOrNull()
            if (primaryItem != null) {
                OutlinedButton(
                    onClick = {
                        onRequestInstallOrService(
                            primaryItem.productName,
                            "${primaryItem.brand} ${primaryItem.modelCode}"
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("order_detail_service_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Handyman,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Request Watchmaker Support")
                }
            }

            if (canAdvance) {
                Button(
                    onClick = { onAdvanceStatus(order) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("order_detail_advance_button")
                ) {
                    Text("Update Status to \"$nextLabel\"")
                }
            }

            if (canCancel) {
                OutlinedButton(
                    onClick = { onCancelOrder(order) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("order_detail_cancel_button")
                ) {
                    Text("Cancel Order")
                }
            }
        }
    }
}
