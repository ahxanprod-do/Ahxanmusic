package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

sealed interface UploadOutcome {
    data class Success(val secureUrl: String, val publicId: String) : UploadOutcome
    data class NotConfigured(val message: String) : UploadOutcome
    data class Error(val message: String) : UploadOutcome
}

/**
 * Cloudinary Free Tier media uploader (replaces Firebase Storage completely).
 * Free tier: 25 credits/month (~25 GB storage/bandwidth pool), automatic f_auto/q_auto
 * WebP/AVIF optimization, and NO credit card required.
 * Uses unsigned upload preset so no private API secret is ever embedded in the APK.
 */
class CloudinaryStorageService(
    private val client: OkHttpClient = NetworkModule.okHttpClient
) {
    val cloudName: String
        get() = try {
            BuildConfig.CLOUDINARY_CLOUD_NAME.trim().takeUnless { it.startsWith("MY_") }.orEmpty()
        } catch (_: Exception) { "" }

    val uploadPreset: String
        get() = try {
            BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim().takeUnless { it.startsWith("MY_") }.orEmpty()
        } catch (_: Exception) { "" }

    val isConfigured: Boolean
        get() = cloudName.isNotBlank() && uploadPreset.isNotBlank()

    suspend fun uploadImage(
        context: Context,
        imageUri: Uri,
        folder: String = "ahxan_music",
        onProgress: (Float) -> Unit = {}
    ): UploadOutcome = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext UploadOutcome.NotConfigured(
                "Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET in AI Studio Secrets to enable cloud uploads."
            )
        }
        try {
            onProgress(0.15f)
            val optimizedBytes = compressImage(context, imageUri, maxDim = 1080, quality = 82)
                ?: return@withContext UploadOutcome.Error("Unable to read selected image.")
            onProgress(0.45f)

            val url = "https://api.cloudinary.com/v1_1/$cloudName/image/upload"
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    "cover_${System.currentTimeMillis()}.jpg",
                    optimizedBytes.toRequestBody("image/jpeg".toMediaType())
                )
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart("folder", folder)
                .build()

            val request = Request.Builder().url(url).post(requestBody).build()
            onProgress(0.75f)
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(body).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty().ifBlank { "Upload failed (HTTP ${response.code})" }
                    return@withContext UploadOutcome.Error(errMsg)
                }
                val json = JSONObject(body)
                val secureUrl = json.optString("secure_url")
                val publicId = json.optString("public_id")
                if (secureUrl.isBlank()) {
                    return@withContext UploadOutcome.Error("Cloudinary did not return an image URL.")
                }
                val optimizedUrl = secureUrl.replace("/upload/", "/upload/f_auto,q_auto,w_900/")
                onProgress(1f)
                UploadOutcome.Success(optimizedUrl, publicId)
            }
        } catch (e: IOException) {
            UploadOutcome.Error(e.localizedMessage ?: "Network error while uploading image.")
        } catch (e: Exception) {
            UploadOutcome.Error(e.localizedMessage ?: "Unexpected upload error.")
        }
    }

    private fun compressImage(context: Context, uri: Uri, maxDim: Int, quality: Int): ByteArray? {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
        val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height))
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else decoded
        val out = ByteArrayOutputStream()
        target.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (target !== decoded) target.recycle()
        decoded.recycle()
        return out.toByteArray()
    }
}
