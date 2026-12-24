package com.example.data.model

import com.example.data.local.ProductEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppConstants {
    val CATEGORIES = listOf("All", "Wristwatches", "Wall Clocks", "Straps & Care", "Tools & Batteries")

    val PAYMENT_METHODS = listOf(
        "UPI QR Code (Pay Now)",
        "Cash on Delivery",
        "Card on Delivery"
    )

    val SERVICE_TYPES = listOf(
        "Battery Replace",
        "Full Servicing",
        "Strap & Glass",
        "Wall Clock Repair"
    )

    val SERVICE_TIME_SLOTS = listOf(
        "10:00 AM – 12:30 PM",
        "12:30 PM – 3:00 PM",
        "3:00 PM – 5:30 PM",
        "5:30 PM – 8:00 PM"
    )

    val ORDER_STATUS_STEPS = listOf("Placed", "Confirmed", "Out for Delivery", "Delivered")

    val SERVICE_STATUS_STEPS = listOf(
        "Requested",
        "Technician Assigned",
        "In Progress",
        "Completed"
    )

    const val FREE_DELIVERY_THRESHOLD = 1999.0
    const val STANDARD_DELIVERY_FEE = 99.0
    const val BATTERY_FEE = 150.0
    const val FULL_SERVICING_FEE = 699.0
    const val PRIORITY_SERVICING_FEE = 999.0
    const val STRAP_GLASS_FEE = 349.0
    const val WALL_CLOCK_REPAIR_FEE = 399.0
}

fun ProductEntity.parsedSpecs(): List<Pair<String, String>> {
    return specsPacked.split(";")
        .mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
        }
}

fun ProductEntity.discountPercent(): Int {
    if (originalPrice <= price || originalPrice <= 0.0) return 0
    return (((originalPrice - price) / originalPrice) * 100).toInt()
}

private val INDIA_LOCALE: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()

fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(INDIA_LOCALE)
    formatter.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    formatter.minimumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
    return formatter.format(amount)
        .replace("INR", "₹")
        .replace("Rs.", "₹")
        .replace("Rs", "₹")
        .replace("₹ ", "₹")
        .replace("₹\u00A0", "₹")
}

fun formatDateTime(millis: Long): String {
    val fmt = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
    return fmt.format(Date(millis))
}

fun formatShortDate(millis: Long): String {
    val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return fmt.format(Date(millis))
}
