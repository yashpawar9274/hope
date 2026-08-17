package com.example.service

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.PixelCopy
import android.view.View
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ScreenVisionManager(private val context: Context) {

    private val _isSharingActive = MutableStateFlow(false)
    val isSharingActive: StateFlow<Boolean> = _isSharingActive

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused

    private val _lastCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val lastCapturedBitmap: StateFlow<Bitmap?> = _lastCapturedBitmap

    private val _lastAnalysis = MutableStateFlow<String?>(null)
    val lastAnalysis: StateFlow<String?> = _lastAnalysis

    fun startSharing() {
        _isSharingActive.value = true
        _isPaused.value = false
    }

    fun pauseSharing() {
        _isPaused.value = true
    }

    fun resumeSharing() {
        _isPaused.value = false
    }

    fun stopSharing() {
        _isSharingActive.value = false
        _isPaused.value = false
    }

    suspend fun captureActivityScreen(activity: Activity): Bitmap? = withContext(Dispatchers.Main) {
        val window = activity.window ?: return@withContext null
        val view = window.decorView.rootView ?: return@withContext null
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val handler = Handler(Looper.getMainLooper())
            var copySuccess = false
            try {
                PixelCopy.request(window, bitmap, { copyResult ->
                    copySuccess = (copyResult == PixelCopy.SUCCESS)
                }, handler)
                // Small yield for copy completion
                kotlinx.coroutines.delay(100)
            } catch (e: Exception) {
                // Fallback to Canvas draw
                val canvas = Canvas(bitmap)
                view.draw(canvas)
            }
        } else {
            val canvas = Canvas(bitmap)
            view.draw(canvas)
        }

        _lastCapturedBitmap.value = bitmap
        bitmap
    }

    suspend fun captureViewScreenshot(view: View): Bitmap? = withContext(Dispatchers.Main) {
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        _lastCapturedBitmap.value = bitmap
        bitmap
    }

    fun setCapturedBitmap(bitmap: Bitmap) {
        _lastCapturedBitmap.value = bitmap
    }

    fun setAnalysis(analysis: String) {
        _lastAnalysis.value = analysis
    }

    companion object {
        fun bitmapToBase64(bitmap: Bitmap, quality: Int = 75): String {
            val outputStream = ByteArrayOutputStream()
            // Scale down if very large to optimize bandwidth and speed up Gemini response
            val maxDim = 1280
            val scaledBitmap = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
                val (newWidth, newHeight) = if (ratio > 1) {
                    Pair(maxDim, (maxDim / ratio).toInt())
                } else {
                    Pair((maxDim * ratio).toInt(), maxDim)
                }
                Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
            } else {
                bitmap
            }

            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            val bytes = outputStream.toByteArray()
            return Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }
}
