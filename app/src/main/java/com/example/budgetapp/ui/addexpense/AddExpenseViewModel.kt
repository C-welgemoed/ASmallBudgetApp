package com.example.budgetapp.ui.addexpense

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.budgetapp.data.database.BudgetDatabase
import com.example.budgetapp.data.database.entities.Expense
import com.example.budgetapp.data.repository.ExpenseRepository
import com.example.budgetapp.utils.ImageUtils
import com.example.budgetapp.utils.OCRService
import kotlinx.coroutines.launch
import java.util.Date
import java.util.regex.Pattern

class AddExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ExpenseRepository
    private val ocrService = OCRService()

    private val _extractedText = MutableLiveData<String>()
    val extractedText: LiveData<String> = _extractedText

    private val _suggestedAmount = MutableLiveData<Double?>()
    val suggestedAmount: LiveData<Double?> = _suggestedAmount

    private val _suggestedDescription = MutableLiveData<String?>()
    val suggestedDescription: LiveData<String?> = _suggestedDescription

    private val _isProcessing = MutableLiveData<Boolean>()
    val isProcessing: LiveData<Boolean> = _isProcessing

    private val _expenseAdded = MutableLiveData<Boolean>()
    val expenseAdded: LiveData<Boolean> = _expenseAdded

    private val _processingStatus = MutableLiveData<String>()
    val processingStatus: LiveData<String> = _processingStatus

    init {
        val expenseDao = BudgetDatabase.getDatabase(application).expenseDao()
        repository = ExpenseRepository(expenseDao)
    }

    // In AddExpenseViewModel.kt - Updated processReceiptImage method

    fun processReceiptImage(bitmap: Bitmap) = viewModelScope.launch {
        _isProcessing.value = true
        _processingStatus.value = "Processing thin portrait image for OCR..."

        try {
            // The bitmap is already preprocessed to be thin/portrait from ImageUtils
            // Now just focus on OCR extraction
            _processingStatus.value = "Extracting text from optimized image..."

            val structuredText = ocrService.extractTextFromImage(bitmap)
            _extractedText.value = structuredText

            _processingStatus.value = "Analyzing extracted text for suggestions..."

            // Parse the structured text for suggestions
            parseStructuredTextForSuggestions(structuredText)

            _processingStatus.value = "Receipt processed successfully!"

        } catch (e: Exception) {
            _extractedText.value = "Error processing image: ${e.message}"
            _processingStatus.value = "Error: ${e.message}"
        } finally {
            _isProcessing.value = false
            // Clear status after a delay to show success message briefly
            kotlinx.coroutines.delay(2000)
            _processingStatus.value = ""
        }
    }

    private fun parseStructuredTextForSuggestions(structuredText: String) {
        try {
            // Extract recommended total from the structured output
            val recommendedTotalPattern = Pattern.compile("""Recommended Total:\s*R?(\d+(?:[.,]\d{2})?)""", Pattern.CASE_INSENSITIVE)
            val recommendedMatcher = recommendedTotalPattern.matcher(structuredText)

            if (recommendedMatcher.find()) {
                val amountStr = recommendedMatcher.group(1)?.replace(",", ".")
                val amount = amountStr?.toDoubleOrNull()
                _suggestedAmount.value = amount
            } else {
                // Fallback: Look for any total in the totals section
                val lines = structuredText.lines()
                var inTotalsSection = false
                var foundAmount: Double? = null

                for (line in lines) {
                    when {
                        line.contains("SUMMED TOTALS") -> inTotalsSection = true
                        line.contains("PROGRAMMED") -> inTotalsSection = false
                        inTotalsSection && line.contains("R") -> {
                            val pricePattern = Pattern.compile("""R\s*(\d+(?:[.,]\d{2})?)""")
                            val matcher = pricePattern.matcher(line)
                            if (matcher.find()) {
                                val amountStr = matcher.group(1)?.replace(",", ".")
                                foundAmount = amountStr?.toDoubleOrNull()
                                break // Use the first total found in the totals section
                            }
                        }
                    }
                }

                _suggestedAmount.value = foundAmount
            }

            // Extract potential description from merchant name or first item
            val description = extractDescriptionFromStructuredText(structuredText)
            _suggestedDescription.value = description

        } catch (e: Exception) {
            // If parsing fails, just leave suggestions empty
            _suggestedAmount.value = null
            _suggestedDescription.value = null
        }
    }

    private fun extractDescriptionFromStructuredText(structuredText: String): String? {
        val lines = structuredText.lines()

        // Look for merchant name or store name (usually in the first few lines)
        for (i in 0..minOf(5, lines.size - 1)) {
            val line = lines[i].trim()
            if (line.isNotEmpty() &&
                !line.startsWith("=") &&
                !line.contains("RECEIPT") &&
                !line.contains("Raw Text") &&
                !line.matches(Regex(""".*R\s*\d+.*""")) // Avoid lines with prices
            ) {
                // Clean up the line and use it as description
                val cleanLine = line.replace(Regex("""[^\w\s]"""), "").trim()
                if (cleanLine.length > 3) {
                    return cleanLine.take(50) // Limit description length
                }
            }
        }

        // Fallback: Look for item names in the items section
        var inItemsSection = false
        for (line in lines) {
            when {
                line.contains("Items:") -> inItemsSection = true
                line.contains("SUMMED TOTALS") -> inItemsSection = false
                inItemsSection && line.trim().isNotEmpty() && !line.matches(Regex(""".*R\s*\d+.*""")) -> {
                    val cleanLine = line.trim().replace(Regex("""[^\w\s]"""), "").trim()
                    if (cleanLine.length > 3) {
                        return "Receipt: $cleanLine".take(50)
                    }
                }
            }
        }

        return null
    }

    fun applySuggestions() {
        // This method can be called from the UI to apply the suggested values
        // The UI can then populate the amount and description fields
    }

    fun addExpense(amount: Double, description: String, bitmap: Bitmap?) = viewModelScope.launch {
        try {
            val imagePath = bitmap?.let {
                ImageUtils.saveImageToInternalStorage(
                    getApplication(),
                    it,
                    "receipt_${System.currentTimeMillis()}"
                )
            }

            val expense = Expense(
                amount = amount,
                description = description,
                receiptImagePath = imagePath,
                extractedText = _extractedText.value,
                date = Date()
            )

            repository.insertExpense(expense)
            _expenseAdded.value = true
        } catch (e: Exception) {
            _expenseAdded.value = false
        }
    }

    fun clearSuggestions() {
        _suggestedAmount.value = null
        _suggestedDescription.value = null
    }
}