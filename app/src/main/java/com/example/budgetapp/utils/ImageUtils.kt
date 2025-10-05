package com.example.budgetapp.utils

import android.content.Context
import android.graphics.*
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min

object ImageUtils {

    /**
     * Preprocesses the bitmap to make it thin/portrait oriented and optimized for OCR
     */
    fun preprocessForOCR(bitmap: Bitmap): Bitmap {
        // Step 1: Ensure portrait orientation
        val portraitBitmap = ensurePortraitOrientation(bitmap)

        // Step 2: Make it "thin" by cropping to focus on receipt content
        val croppedBitmap = cropToReceiptArea(portraitBitmap)

        // Step 3: Enhance for OCR (contrast, sharpness)
        val enhancedBitmap = enhanceForOCR(croppedBitmap)

        return enhancedBitmap
    }

    /**
     * Ensures the bitmap is in portrait orientation
     */
    private fun ensurePortraitOrientation(bitmap: Bitmap): Bitmap {
        return if (bitmap.width > bitmap.height) {
            // Rotate 90 degrees to make it portrait
            val matrix = Matrix().apply {
                postRotate(90f)
            }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } else {
            bitmap
        }
    }

    /**
     * Crops the bitmap to focus on the receipt area (makes it "thin")
     * This removes excess background and focuses on the central receipt area
     */
    private fun cropToReceiptArea(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        // For receipts, typically we want to crop horizontally to remove background
        // Keep the central 70-80% of the width to focus on the receipt
        val cropMarginHorizontal = (width * 0.15).toInt() // 15% margin on each side
        val cropMarginVertical = (height * 0.05).toInt()  // 5% margin on top/bottom

        val startX = cropMarginHorizontal
        val startY = cropMarginVertical
        val cropWidth = width - (2 * cropMarginHorizontal)
        val cropHeight = height - (2 * cropMarginVertical)

        // Ensure we don't exceed bitmap bounds
        val finalStartX = max(0, startX)
        val finalStartY = max(0, startY)
        val finalWidth = min(cropWidth, width - finalStartX)
        val finalHeight = min(cropHeight, height - finalStartY)

        return if (finalWidth > 0 && finalHeight > 0) {
            Bitmap.createBitmap(bitmap, finalStartX, finalStartY, finalWidth, finalHeight)
        } else {
            bitmap // Return original if cropping would result in invalid dimensions
        }
    }

    /**
     * Enhances the bitmap for better OCR results
     */
    private fun enhanceForOCR(bitmap: Bitmap): Bitmap {
        // Create a mutable bitmap for processing
        val enhanced = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(enhanced)

        // Apply color matrix for better contrast
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply {
                // Increase contrast and reduce color noise
                setSaturation(0f) // Convert to grayscale
                set(floatArrayOf(
                    1.5f, 0f, 0f, 0f, -50f,  // Red channel: increase contrast
                    0f, 1.5f, 0f, 0f, -50f,  // Green channel: increase contrast  
                    0f, 0f, 1.5f, 0f, -50f,  // Blue channel: increase contrast
                    0f, 0f, 0f, 1f, 0f       // Alpha channel: keep as is
                ))
            })
        }

        canvas.drawBitmap(enhanced, 0f, 0f, paint)

        return enhanced
    }

    /**
     * Creates a thin, portrait-optimized bitmap specifically for receipt OCR
     */
    fun createThinPortraitForOCR(bitmap: Bitmap, targetWidth: Int = 600): Bitmap {
        val preprocessed = preprocessForOCR(bitmap)

        // Scale to optimal width for OCR while maintaining aspect ratio
        val aspectRatio = preprocessed.height.toFloat() / preprocessed.width.toFloat()
        val targetHeight = (targetWidth * aspectRatio).toInt()

        return Bitmap.createScaledBitmap(preprocessed, targetWidth, targetHeight, true)
    }

    fun saveImageToInternalStorage(context: Context, bitmap: Bitmap, filename: String): String? {
        return try {
            val directory = File(context.filesDir, "receipt_images")
            if (!directory.exists()) {
                directory.mkdirs()
            }

            val file = File(directory, "$filename.jpg")
            val outputStream = FileOutputStream(file)

            // Use higher quality for processed images
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            outputStream.close()

            file.absolutePath
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }

    fun loadImageFromPath(path: String): Bitmap? {
        return try {
            BitmapFactory.decodeFile(path)
        } catch (e: Exception) {
            null
        }
    }

    fun getBitmapFromUri(context: Context, uri: Uri): Bitmap? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            null
        }
    }
}