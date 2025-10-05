package com.example.budgetapp.ui.addexpense

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.budgetapp.databinding.FragmentAddExpenseBinding
import com.example.budgetapp.utils.ImageUtils
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import android.widget.TextView
import android.widget.ScrollView
import androidx.appcompat.app.AlertDialog

class AddExpenseFragment : Fragment() {
    private var _binding: FragmentAddExpenseBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AddExpenseViewModel by viewModels()

    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private var capturedBitmap: Bitmap? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            Toast.makeText(requireContext(), "Camera permission required", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddExpenseBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        cameraExecutor = Executors.newSingleThreadExecutor()

        setupClickListeners()
        observeViewModel()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun setupClickListeners() {
        binding.buttonCapture.setOnClickListener {
            takePhoto()
        }

        binding.buttonAddExpense.setOnClickListener {
            addExpense()
        }

        // Add button to apply OCR suggestions
        binding.buttonApplySuggestions?.setOnClickListener {
            applySuggestions()
        }

        // Add button to view full extracted text
        binding.buttonViewExtractedText?.setOnClickListener {
            showExtractedTextDialog()
        }
    }

    private fun observeViewModel() {
        viewModel.extractedText.observe(viewLifecycleOwner) { text ->
            // Show that text has been extracted
            binding.textExtractedPreview?.text = "Text extracted (${text.lines().size} lines)"
            binding.textExtractedPreview?.visibility = if (text.isNotEmpty()) View.VISIBLE else View.GONE
            binding.buttonViewExtractedText?.visibility = if (text.isNotEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.suggestedAmount.observe(viewLifecycleOwner) { amount ->
            if (amount != null && amount > 0) {
                binding.textSuggestedAmount?.text = "Suggested: R${String.format("%.2f", amount)}"
                binding.textSuggestedAmount?.visibility = View.VISIBLE
                binding.buttonApplySuggestions?.visibility = View.VISIBLE
            } else {
                binding.textSuggestedAmount?.visibility = View.GONE
                binding.buttonApplySuggestions?.visibility = View.GONE
            }
        }

        viewModel.suggestedDescription.observe(viewLifecycleOwner) { description ->
            if (!description.isNullOrBlank()) {
                binding.textSuggestedDescription?.text = "Suggested: $description"
                binding.textSuggestedDescription?.visibility = View.VISIBLE
            } else {
                binding.textSuggestedDescription?.visibility = View.GONE
            }
        }

        viewModel.isProcessing.observe(viewLifecycleOwner) { isProcessing ->
            binding.progressBar.visibility = if (isProcessing) View.VISIBLE else View.GONE
            binding.buttonCapture.isEnabled = !isProcessing
        }

        viewModel.processingStatus.observe(viewLifecycleOwner) { status ->
            if (status.isNotEmpty()) {
                binding.textProcessingStatus?.text = status
                binding.textProcessingStatus?.visibility = View.VISIBLE
            } else {
                binding.textProcessingStatus?.visibility = View.GONE
            }
        }

        viewModel.expenseAdded.observe(viewLifecycleOwner) { success ->
            if (success) {
                Toast.makeText(requireContext(), "Expense added successfully", Toast.LENGTH_SHORT).show()
                clearForm()
            } else {
                Toast.makeText(requireContext(), "Error adding expense", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder().build()

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )
            } catch (exc: Exception) {
                Toast.makeText(requireContext(), "Camera initialization failed", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    // In AddExpenseFragment.kt - Updated takePhoto() method

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        // Create output options object with callback for capture result
        val outputFileOptions = ImageCapture.OutputFileOptions.Builder(
            requireContext().cacheDir.resolve("temp_receipt.jpg")
        ).build()

        imageCapture.takePicture(
            outputFileOptions,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exception: ImageCaptureException) {
                    Toast.makeText(requireContext(), "Photo capture failed", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedFile = requireContext().cacheDir.resolve("temp_receipt.jpg")
                    val originalBitmap = ImageUtils.loadImageFromPath(savedFile.absolutePath)

                    originalBitmap?.let { bitmap ->
                        // Step 1: Create thin portrait version optimized for OCR
                        val ocrOptimizedBitmap = ImageUtils.createThinPortraitForOCR(bitmap)

                        // Step 2: Display the optimized version (optional - you might want to show original)
                        binding.imageViewReceipt.setImageBitmap(ocrOptimizedBitmap)
                        binding.cardReceiptPreview?.visibility = View.VISIBLE

                        // Step 3: Process the optimized image with OCR
                        viewModel.processReceiptImage(ocrOptimizedBitmap)

                        // Store both versions - original for display, optimized for processing
                        capturedBitmap = ocrOptimizedBitmap
                    }
                }
            }
        )
    }

    // Updated applySuggestions() method to format amounts consistently
    private fun applySuggestions() {
        viewModel.suggestedAmount.value?.let { amount ->
            // Format with period as decimal separator for consistency
            binding.editTextAmount.setText(String.format("%.2f", amount))
        }

        viewModel.suggestedDescription.value?.let { description ->
            binding.editTextDescription.setText(description)
        }

        Toast.makeText(requireContext(), "Suggestions applied!", Toast.LENGTH_SHORT).show()
    }


    private fun showExtractedTextDialog() {
        val extractedText = viewModel.extractedText.value ?: return

        // Create a custom dialog with monospace font and preserved formatting
        val dialogView = LayoutInflater.from(requireContext()).inflate(android.R.layout.select_dialog_singlechoice, null)

        // Create a custom TextView with monospace font
        val textView = TextView(requireContext()).apply {
            text = extractedText
            typeface = android.graphics.Typeface.MONOSPACE
            textSize = 12f
            setPadding(32, 32, 32, 32)
            setTextIsSelectable(true)
            setSingleLine(false)
            setHorizontallyScrolling(true)
            setTextColor(ContextCompat.getColor(context, android.R.color.black))
        }

        // Wrap in ScrollView for long text
        val scrollView = ScrollView(requireContext()).apply {
            addView(textView)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                resources.displayMetrics.heightPixels / 2
            )
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Extracted Text (Exact Format)")
            .setView(scrollView)
            .setPositiveButton("OK", null)
            .setNeutralButton("Copy") { _, _ ->
                // Copy text to clipboard
                val clipboard = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Receipt Text", extractedText)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(requireContext(), "Text copied to clipboard", Toast.LENGTH_SHORT).show()
            }
            .create()
            .apply {
                // Make dialog wider to accommodate monospace text
                setOnShowListener {
                    window?.setLayout(
                        (resources.displayMetrics.widthPixels * 0.95).toInt(),
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
            }
            .show()
    }
    /**
     * Parses user input for amounts, handling both comma and period as decimal separators
     */
    private fun parseUserAmountInput(input: String): Double? {
        if (input.isBlank()) return null

        return try {
            val cleaned = input.trim()

            when {
                // Format with thousands separator and decimal: 1,234.50 or 1.234,50
                cleaned.contains(",") && cleaned.contains(".") -> {
                    val lastCommaIndex = cleaned.lastIndexOf(",")
                    val lastPeriodIndex = cleaned.lastIndexOf(".")

                    if (lastPeriodIndex > lastCommaIndex) {
                        // Period is decimal separator (1,234.50)
                        cleaned.replace(",", "").toDouble()
                    } else {
                        // Comma is decimal separator (1.234,50)
                        cleaned.replace(".", "").replace(",", ".").toDouble()
                    }
                }

                // Only comma - check if it's thousands separator or decimal
                cleaned.contains(",") -> {
                    val commaIndex = cleaned.lastIndexOf(",")
                    val afterComma = cleaned.substring(commaIndex + 1)

                    if (afterComma.length <= 2) {
                        // Likely decimal separator (12,34)
                        cleaned.replace(",", ".").toDouble()
                    } else {
                        // Likely thousands separator (1,234)
                        cleaned.replace(",", "").toDouble()
                    }
                }

                // Only period - assume decimal separator
                cleaned.contains(".") -> {
                    cleaned.toDouble()
                }

                // Just digits
                else -> {
                    cleaned.toDouble()
                }
            }
        } catch (e: Exception) {
            null
        }
    }


    // In AddExpenseFragment.kt - Updated addExpense() method

    private fun addExpense() {
        val amountText = binding.editTextAmount.text.toString()
        val description = binding.editTextDescription.text.toString()

        if (amountText.isEmpty() || description.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val amount = parseUserAmountInput(amountText)
        if (amount == null || amount <= 0) {
            Toast.makeText(requireContext(), "Please enter valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        viewModel.addExpense(amount, description, capturedBitmap)
    }

    private fun clearForm() {
        binding.editTextAmount.text?.clear()
        binding.editTextDescription.text?.clear()
        binding.imageViewReceipt.setImageBitmap(null)
        binding.cardReceiptPreview?.visibility = View.GONE
        binding.textSuggestedAmount?.visibility = View.GONE
        binding.textSuggestedDescription?.visibility = View.GONE
        binding.buttonApplySuggestions?.visibility = View.GONE
        binding.textExtractedPreview?.visibility = View.GONE
        binding.buttonViewExtractedText?.visibility = View.GONE
        binding.textProcessingStatus?.visibility = View.GONE

        capturedBitmap = null
        viewModel.clearSuggestions()
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        requireContext(), Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    override fun onDestroyView() {
        super.onDestroyView()
        cameraExecutor.shutdown()
        _binding = null
    }
}