package com.example.data.local

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object ServiceArea {
    const val CORRIDOR_LABEL = "Panvel to CST"
    const val CORRIDOR_SUBTITLE = "Harbour Line • Navi Mumbai & South Mumbai"

    val STATIONS: List<String> = listOf(
        "Panvel",
        "Khandeshwar",
        "Mansarovar",
        "Kharghar",
        "Belapur CBD",
        "Seawoods",
        "Nerul",
        "Juinagar",
        "Sanpada",
        "Vashi",
        "Mankhurd",
        "Govandi",
        "Chembur",
        "Tilak Nagar",
        "Kurla",
        "Chunabhatti",
        "GTB Nagar",
        "Wadala Road",
        "Sewri",
        "Cotton Green",
        "Reay Road",
        "Dockyard Road",
        "Sandhurst Road",
        "Masjid",
        "CST (CSMT)"
    )

    fun cityForStation(station: String): String {
        val naviMumbaiStations = setOf(
            "Panvel", "Khandeshwar", "Mansarovar", "Kharghar",
            "Belapur CBD", "Seawoods", "Nerul", "Juinagar", "Sanpada", "Vashi"
        )
        return if (station in naviMumbaiStations) "Navi Mumbai" else "Mumbai"
    }
}

data class ShopSettings(
    val shopName: String = "KGN Watch Co.",
    val shopAddress: String = DEFAULT_SHOP_ADDRESS,
    val upiId: String = "",
    val contactPhone: String = "+91 98201 44510",
    val qrImagePath: String? = null
) {
    val isUpiConfigured: Boolean
        get() = true

    fun buildUpiUri(amount: Double, note: String): String {
        val payee = upiId.trim()
        val encodedName = Uri.encode(shopName.ifBlank { "ProServe Shop" })
        val encodedNote = Uri.encode(note.ifBlank { "Watch Order Payment" })
        val formattedAmt = String.format(java.util.Locale.US, "%.2f", amount)
        return "upi://pay?pa=$payee&pn=$encodedName&am=$formattedAmt&cu=INR&tn=$encodedNote"
    }
}

class ShopSettingsStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("proserve_shop_settings", Context.MODE_PRIVATE)

    fun load(): ShopSettings {
        val savedPath = prefs.getString(KEY_QR_PATH, null)
        val validPath = savedPath?.takeIf { File(it).exists() }
        return ShopSettings(
            shopName = prefs.getString(KEY_SHOP_NAME, "KGN Watch Co.") ?: "KGN Watch Co.",
            shopAddress = prefs.getString(KEY_SHOP_ADDRESS, DEFAULT_SHOP_ADDRESS) ?: DEFAULT_SHOP_ADDRESS,
            upiId = prefs.getString(KEY_UPI_ID, "") ?: "",
            contactPhone = prefs.getString(KEY_PHONE, "+91 98201 44510") ?: "+91 98201 44510",
            qrImagePath = validPath
        )
    }

    fun save(settings: ShopSettings) {
        prefs.edit()
            .putString(KEY_SHOP_NAME, settings.shopName.trim().ifBlank { "KGN Watch Co." })
            .putString(KEY_SHOP_ADDRESS, settings.shopAddress.trim().ifBlank { DEFAULT_SHOP_ADDRESS })
            .putString(KEY_UPI_ID, settings.upiId.trim())
            .putString(KEY_PHONE, settings.contactPhone.trim())
            .putString(KEY_QR_PATH, settings.qrImagePath)
            .apply()
    }

    fun saveQrImageFromUri(uri: Uri): String? {
        return try {
            val destFile = File(context.filesDir, "shop_payment_qr.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            prefs.edit().putString(KEY_QR_PATH, destFile.absolutePath).apply()
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun clearQrImage() {
        val savedPath = prefs.getString(KEY_QR_PATH, null)
        if (!savedPath.isNullOrBlank()) {
            runCatching { File(savedPath).delete() }
        }
        prefs.edit().remove(KEY_QR_PATH).apply()
    }

    fun isUsingDefaultPin(): Boolean {
        return prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()
    }

    fun verifyPin(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_PIN_HASH, null)
        return if (storedHash.isNullOrBlank()) {
            pin == DEFAULT_PIN
        } else {
            sha256(pin) == storedHash
        }
    }

    fun updatePin(newPin: String) {
        prefs.edit().putString(KEY_PIN_HASH, sha256(newPin)).apply()
    }

    fun saveProductPhotoFromUri(productId: String, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "product_photos").apply { mkdirs() }
            val destFile = File(dir, "prod_${productId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveReviewPhotoFromUri(productId: String, uri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "review_photos").apply { mkdirs() }
            val destFile = File(dir, "rev_${productId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun encodeCompressedProductPhotoBase64(uri: Uri): String? {
        return try {
            val boundsOpts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcWidth = boundsOpts.outWidth
            val srcHeight = boundsOpts.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) return null

            val maxDimension = 640
            var sampleSize = 1
            while ((srcWidth / sampleSize) > maxDimension * 2 || (srcHeight / sampleSize) > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                android.graphics.BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = minOf(
                1f,
                maxDimension.toFloat() / decoded.width.coerceAtLeast(1),
                maxDimension.toFloat() / decoded.height.coerceAtLeast(1)
            )
            val scaled = if (scale < 1f) {
                android.graphics.Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val baos = java.io.ByteArrayOutputStream()
            var quality = 80
            val maxRawBytes = 140_000
            while (quality >= 30) {
                baos.reset()
                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, quality, baos)
                if (baos.size() <= maxRawBytes) break
                quality -= 10
            }
            val rawBytes = baos.toByteArray()
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            if (rawBytes.size > 185_000) return null
            android.util.Base64.encodeToString(rawBytes, android.util.Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_SHOP_ADDRESS = "shop_address"
        private const val KEY_UPI_ID = "upi_id"
        private const val KEY_PHONE = "contact_phone"
        private const val KEY_QR_PATH = "qr_image_path"
        private const val KEY_PIN_HASH = "owner_pin_hash"
        const val DEFAULT_PIN = "1234"
    }
}

const val DEFAULT_SHOP_ADDRESS = "Shell Colony, Shop No. 12, Near Kamal Hotel, Chembur, Mumbai 400071"
