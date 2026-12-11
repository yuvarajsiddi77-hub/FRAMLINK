package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.DrawableRes
import com.example.R
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CropImageUtils {
    @DrawableRes
    fun resolveDrawableForToken(token: String?, category: String = ""): Int {
        return when {
            token == "asset:paddy" -> R.drawable.img_crop_paddy_1796994216068
            token == "asset:vegetables" -> R.drawable.img_crop_vegetables_1796994214204
            token == "asset:turmeric" -> R.drawable.img_crop_turmeric_1796994217009
            token == "asset:farm" -> R.drawable.img_hero_farm_1796994215084
            category.equals("Grains", ignoreCase = true) ||
                category.equals("Grains and Cereals", ignoreCase = true) ||
                category.equals("Pulses", ignoreCase = true) -> R.drawable.img_crop_paddy_1796994216068
            category.equals("Vegetables", ignoreCase = true) ||
                category.equals("Common Vegetables", ignoreCase = true) ||
                category.equals("Leafy Vegetables", ignoreCase = true) ||
                category.equals("Fruits", ignoreCase = true) ||
                category.equals("Common Fruits", ignoreCase = true) ||
                category.equals("Flowers", ignoreCase = true) ->
                R.drawable.img_crop_vegetables_1796994214204
            category.equals("Spices", ignoreCase = true) ||
                category.equals("Cotton", ignoreCase = true) ||
                category.equals("Oilseeds", ignoreCase = true) ||
                category.equals("Root and Tuber Vegetables", ignoreCase = true) ->
                R.drawable.img_crop_turmeric_1796994217009
            else -> R.drawable.img_crop_paddy_1796994216068
        }
    }

    fun decodeBase64Bitmap(token: String?): Bitmap? {
        if (token.isNullOrBlank() || !token.startsWith("data:image")) return null
        return try {
            val base64Part = token.substringAfter("base64,", "")
            if (base64Part.isBlank()) return null
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeUriToCompactDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmap(context, uri, maxDimension = 480) ?: return@withContext null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 55, out)
            val bytes = out.toByteArray()
            if (bytes.size > 150_000) {
                out.reset()
                bitmap.compress(Bitmap.CompressFormat.JPEG, 35, out)
            }
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$encoded"
        } catch (_: Exception) {
            null
        }
    }

    suspend fun decodeBitmapForAi(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        decodeScaledBitmap(context, uri, maxDimension = 768)
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return null

            var sampleSize = 1
            while (width / sampleSize > maxDimension * 2 || height / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return null

            val scale = minOf(
                maxDimension.toFloat() / decoded.width.toFloat(),
                maxDimension.toFloat() / decoded.height.toFloat(),
                1.0f
            )
            if (scale < 1.0f) {
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            } else {
                decoded
            }
        } catch (_: Exception) {
            null
        }
    }
}
