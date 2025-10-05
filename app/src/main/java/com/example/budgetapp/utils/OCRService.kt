package com.example.budgetapp.utils

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.roundToInt

class OCRService {
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    // Enhanced patterns for detecting prices with both comma and period decimal separators
    private val pricePattern = Pattern.compile("""R?\s*(\d{1,3}(?:[.,]\d{3})*[.,]\d{2,3}|\d+[.,]\d{2,3}|\d+)\s*[AR]?""", Pattern.CASE_INSENSITIVE)
    private val totalKeywords = listOf("total", "amount", "sum", "subtotal", "grand total", "pay", "due", "tendered")

    // Pattern for detecting item lines (item name followed by price)
    private val itemLinePattern = Pattern.compile("""^(.+?)\s+.*?R?\s*(\d+[.,]\d{2})\s*[AR]?\s*$""", Pattern.CASE_INSENSITIVE)

    suspend fun extractTextFromImage(bitmap: Bitmap): String {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = textRecognizer.process(image).await()
            extractFormattedReceiptText(result, bitmap.width)
        } catch (e: Exception) {
            "Error extracting text: ${e.message}"
        }
    }

    private fun extractFormattedReceiptText(visionText: Text, imageWidth: Int): String {
        val output = StringBuilder()

        // Header
        output.append("========== RECEIPT SCAN ==========\n")
        output.append("Raw Text (Exact Format):\n\n")

        // Extract all text elements with their positions
        val allTextElements = mutableListOf<PositionedTextElement>()
        val lineHeight = estimateLineHeight(visionText)

        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val boundingBox = line.boundingBox
                if (boundingBox != null) {
                    for (element in line.elements) {
                        val elementBounds = element.boundingBox
                        if (elementBounds != null) {
                            allTextElements.add(
                                PositionedTextElement(
                                    text = element.text,
                                    x = elementBounds.centerX(),
                                    y = elementBounds.centerY(),
                                    width = elementBounds.width(),
                                    height = elementBounds.height()
                                )
                            )
                        }
                    }
                }
            }
        }

        // Group elements into lines based on Y position
        val groupedLines = groupIntoLines(allTextElements, lineHeight)

        // Sort lines by Y position (top to bottom)
        val sortedLines = groupedLines.sortedBy { it.averageY }

        // Format each line to preserve horizontal spacing
        for (line in sortedLines) {
            val formattedLine = formatLineWithSpacing(line.elements, imageWidth)
            output.append(formattedLine).append("\n")
        }

        // Add processing summary at the end
        output.append("\n")
        addProcessingSummary(output, sortedLines)

        return output.toString()
    }

    private fun estimateLineHeight(visionText: Text): Int {
        val heights = mutableListOf<Int>()

        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                line.boundingBox?.let { box ->
                    heights.add(box.height())
                }
            }
        }

        return if (heights.isNotEmpty()) {
            heights.sorted()[heights.size / 2] // Use median
        } else {
            50 // Default fallback
        }
    }

    private fun groupIntoLines(elements: List<PositionedTextElement>, lineHeight: Int): List<TextLine> {
        if (elements.isEmpty()) return emptyList()

        val lines = mutableListOf<TextLine>()
        val tolerance = lineHeight * 0.6 // Allow some vertical tolerance

        val sortedElements = elements.sortedBy { it.y }

        for (element in sortedElements) {
            var addedToLine = false

            // Try to add to existing line
            for (line in lines) {
                if (abs(line.averageY - element.y) <= tolerance) {
                    line.elements.add(element)
                    line.averageY = line.elements.map { it.y }.average().toInt()
                    addedToLine = true
                    break
                }
            }

            // Create new line if not added to existing one
            if (!addedToLine) {
                lines.add(TextLine(mutableListOf(element), element.y))
            }
        }

        // Sort elements within each line by X position (left to right)
        for (line in lines) {
            line.elements.sortBy { it.x }
        }

        return lines
    }

    private fun formatLineWithSpacing(elements: List<PositionedTextElement>, imageWidth: Int): String {
        if (elements.isEmpty()) return ""
        if (elements.size == 1) return elements[0].text

        // Calculate the character width based on image width
        // Assuming approximately 40-60 characters can fit across a typical receipt
        val estimatedCharWidth = imageWidth / 50.0

        val result = StringBuilder()

        for (i in elements.indices) {
            val currentElement = elements[i]
            result.append(currentElement.text)

            // Add spacing to next element if there is one
            if (i < elements.size - 1) {
                val nextElement = elements[i + 1]
                val gap = nextElement.x - (currentElement.x + currentElement.width / 2)
                val spacesToAdd = maxOf(1, (gap / estimatedCharWidth).roundToInt())

                // Add spaces, but limit to reasonable amount
                val actualSpaces = minOf(spacesToAdd, 20)
                result.append(" ".repeat(actualSpaces))
            }
        }

        return result.toString().trimEnd()
    }


    private fun addProcessingSummary(output: StringBuilder, textLines: List<TextLine>) {
        // Extract items and prices with better parsing
        val detectedItems = mutableListOf<DetectedReceiptItem>()
        var recommendedTotal: Double? = null

        for (line in textLines) {
            val lineText = formatLineWithSpacing(line.elements, 500) // Use fixed width for analysis

            // Check if this line contains a price with enhanced parsing
            val priceMatcher = pricePattern.matcher(lineText)
            val pricesInLine = mutableListOf<Double>()

            while (priceMatcher.find()) {
                val priceStr = priceMatcher.group(1)
                val price = parseAmountString(priceStr)
                if (price != null && price > 0) {
                    pricesInLine.add(price)
                }
            }

            if (pricesInLine.isNotEmpty()) {
                // Check if this is a total line
                val isTotal = totalKeywords.any { keyword ->
                    lineText.lowercase().contains(keyword.lowercase())
                }

                if (isTotal) {
                    val totalAmount = pricesInLine.maxOrNull() ?: 0.0
                    detectedItems.add(
                        DetectedReceiptItem(
                            description = extractTotalDescription(lineText),
                            price = totalAmount,
                            isTotal = true,
                            originalLine = lineText
                        )
                    )

                    if (recommendedTotal == null || totalAmount > recommendedTotal) {
                        recommendedTotal = totalAmount
                    }
                } else {
                    val itemInfo = extractItemInfo(lineText, pricesInLine.first())
                    if (itemInfo != null) {
                        detectedItems.add(itemInfo)
                    }
                }
            }
        }

        if (recommendedTotal == null) {
            val nonTotalItems = detectedItems.filter { !it.isTotal }
            recommendedTotal = nonTotalItems.filter { it.price > 10 }.maxByOrNull { it.price }?.price
        }

        // Add summary section
        output.append("======= PROCESSING SUMMARY =======\n")
        output.append("Lines processed: ${textLines.size}\n")
        output.append("Items detected: ${detectedItems.size}\n")

        if (detectedItems.isNotEmpty()) {
            output.append("\nDetected Items & Prices:\n")

            // Find longest description for alignment
            val maxDescLength = detectedItems.maxOf { it.description.length }

            for (item in detectedItems) {
                val indicator = if (item.isTotal) " (TOTAL)" else ""
                val paddedDesc = item.description.padEnd(maxDescLength + 2, ' ')
                output.append("• $paddedDesc R${String.format("%.2f", item.price)}$indicator\n")
            }
        }

        recommendedTotal?.let { total ->
            output.append("\nRecommended Total: R${String.format("%.2f", total)}\n")
        }

        output.append("===============================\n")
    }


    /**
     * Enhanced amount parsing that handles both comma and period decimal separators
     * Supports formats: 123.45, 123,45, 1,234.50, 1.234,50, etc.
     */
    private fun parseAmountString(amountStr: String?): Double? {
        if (amountStr.isNullOrBlank()) return null

        return try {
            val cleaned = amountStr.trim()

            when {
                // Format: 1,234.50 (US/UK format - thousands separator comma, decimal period)
                cleaned.matches(Regex("""\d{1,3}(,\d{3})+\.\d{2,3}""")) -> {
                    cleaned.replace(",", "").toDouble()
                }

                // Format: 1.234,50 (European format - thousands separator period, decimal comma)
                cleaned.matches(Regex("""\d{1,3}(\.\d{3})+,\d{2,3}""")) -> {
                    cleaned.replace(".", "").replace(",", ".").toDouble()
                }

                // Simple decimal with period (12.34)
                cleaned.matches(Regex("""\d+\.\d{2,3}""")) -> {
                    cleaned.toDouble()
                }

                // Simple decimal with comma (12,34)
                cleaned.matches(Regex("""\d+,\d{2,3}""")) -> {
                    cleaned.replace(",", ".").toDouble()
                }

                // Just digits (assume whole number)
                cleaned.matches(Regex("""\d+""")) -> {
                    cleaned.toDouble()
                }

                else -> {
                    // Last resort: assume comma is decimal separator if no period exists
                    val withNormalizedDecimal = if (cleaned.contains(",") && !cleaned.contains(".")) {
                        cleaned.replace(",", ".")
                    } else {
                        cleaned.replace(",", "") // Remove thousands separators if period exists
                    }
                    withNormalizedDecimal.toDoubleOrNull()
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun extractItemInfo(lineText: String, price: Double): DetectedReceiptItem? {
        // Remove the price from the line to get the item name
        val priceStr = String.format("%.2f", price)
        val pricePattern = """R?\s*${priceStr.replace(".", "[.,]")}\s*[AR]?\s*$"""
        val cleanLine = lineText.replace(Regex(pricePattern, RegexOption.IGNORE_CASE), "").trim()

        if (cleanLine.isNotEmpty() && cleanLine.length > 1) {
            // Clean up the item name
            val itemName = cleanLine
                .replace(Regex("""^\d+\s*[x*]\s*"""), "") // Remove quantity prefix like "2x"
                .replace(Regex("""\s+"""), " ") // Normalize spaces
                .trim()

            if (itemName.isNotEmpty() && itemName.length > 2) {
                return DetectedReceiptItem(
                    description = itemName,
                    price = price,
                    isTotal = false,
                    originalLine = lineText
                )
            }
        }

        return null
    }

    private fun extractTotalDescription(lineText: String): String {
        // Extract a clean description for total lines
        val totalKeyword = totalKeywords.find { keyword ->
            lineText.lowercase().contains(keyword.lowercase())
        }

        return when {
            totalKeyword != null -> totalKeyword.uppercase()
            lineText.lowercase().contains("tender") -> "TENDERED"
            lineText.lowercase().contains("credit") -> "CREDIT CARD"
            lineText.lowercase().contains("cash") -> "CASH"
            else -> "TOTAL"
        }
    }

    fun processReceiptText(rawText: String): String {
        return rawText
    }

    // Data classes for positioning and item detection
    private data class PositionedTextElement(
        val text: String,
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int
    )

    private data class TextLine(
        val elements: MutableList<PositionedTextElement>,
        var averageY: Int
    )

    private data class DetectedReceiptItem(
        val description: String,
        val price: Double,
        val isTotal: Boolean,
        val originalLine: String
    )

    // Legacy data classes (kept for compatibility)
    data class ItemLine(
        val name: String,
        val price: Double,
        val originalText: String
    )

    data class TotalLine(
        val label: String,
        val amount: Double,
        val originalText: String
    )

    data class TextLineData(
        val originalText: String,
        val parts: List<String>,
        val yPosition: Int,
        val hasPrice: Boolean,
        val isTotalLine: Boolean
    )

    data class PriceData(
        val text: String,
        val value: Double,
        val yPosition: Int,
        val isTotal: Boolean,
        val context: String
    )

    private data class WordData(
        val text: String,
        val x: Int,
        val y: Int,
        val width: Int,
        val height: Int
    )

    private data class ProcessedLine(
        val originalText: String,
        val itemText: String,
        val prices: List<String>,
        val lineType: LineType,
        val yPosition: Int
    )

    private enum class LineType {
        TEXT,
        ITEM_WITH_PRICE,
        TOTAL,
        TAX_INFO,
        METADATA
    }
}