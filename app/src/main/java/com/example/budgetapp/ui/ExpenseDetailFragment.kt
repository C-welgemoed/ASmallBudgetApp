package com.example.budgetapp.ui.expensedetail

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.example.budgetapp.R
import com.example.budgetapp.data.database.entities.Expense
import com.example.budgetapp.databinding.FragmentExpenseDetailBinding
import java.text.SimpleDateFormat
import java.util.*

class ExpenseDetailFragment : Fragment() {
    private var _binding: FragmentExpenseDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ExpenseDetailViewModel by viewModels()

    private var expenseId: Long = -1
    private var currentExpense: Expense? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpenseDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Get expense ID from arguments
        expenseId = arguments?.getLong(ARG_EXPENSE_ID, -1) ?: -1

        if (expenseId == -1L) {
            Toast.makeText(requireContext(), "Invalid expense ID", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }

        setupClickListeners()
        observeViewModel()
        viewModel.loadExpense(expenseId)
    }

    private fun setupClickListeners() {
        binding.buttonEdit.setOnClickListener {
            // TODO: Navigate to edit expense screen
            Toast.makeText(requireContext(), "Edit functionality coming soon", Toast.LENGTH_SHORT).show()
        }

        binding.buttonDelete.setOnClickListener {
            showDeleteConfirmationDialog()
        }

        binding.imageReceipt.setOnClickListener {
            // TODO: Show full screen image view
            Toast.makeText(requireContext(), "Full screen view coming soon", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        viewModel.expense.observe(viewLifecycleOwner) { expense ->
            expense?.let {
                currentExpense = it
                displayExpenseDetails(it)
            }
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            // You can add a progress bar if needed
            binding.root.alpha = if (isLoading) 0.5f else 1.0f
        }

        viewModel.deleteResult.observe(viewLifecycleOwner) { success ->
            if (success) {
                Toast.makeText(requireContext(), "Expense deleted successfully", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            } else {
                Toast.makeText(requireContext(), "Error deleting expense", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.error.observe(viewLifecycleOwner) { errorMessage ->
            errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun displayExpenseDetails(expense: Expense) {
        val dateFormat = SimpleDateFormat("MMMM dd, yyyy 'at' HH:mm", Locale.getDefault())

        binding.apply {
            textAmount.text = "R${String.format("%.2f", expense.amount)}"
            textDate.text = dateFormat.format(expense.date)
            textDescription.text = expense.description
            textCategory.text = expense.category

            // Handle receipt image
            if (expense.receiptImagePath != null) {
                cardReceiptImage.visibility = View.VISIBLE
                Glide.with(requireContext())
                    .load(expense.receiptImagePath)
                    .placeholder(R.drawable.ic_receipt_placeholder)
                    .error(R.drawable.ic_receipt_placeholder)
                    .into(imageReceipt)
            } else {
                cardReceiptImage.visibility = View.GONE
            }

            // Handle extracted text with preserved formatting (RECEIPT-LIKE DISPLAY)
            if (!expense.extractedText.isNullOrBlank()) {
                cardExtractedText.visibility = View.VISIBLE

                // PRESERVE EXACT RECEIPT FORMATTING
                textExtracted.apply {
                    // Use monospace font for consistent character spacing
                    typeface = android.graphics.Typeface.MONOSPACE
                    text = expense.extractedText

                    // Preserve all whitespace and formatting
                    setSingleLine(false)
                    setHorizontallyScrolling(true)

                    // Enable text selection for copying
                    setTextIsSelectable(true)

                    // Set smaller text size for better receipt-like appearance
                    textSize = 10f

                    // Adjust line spacing for tighter receipt-like formatting
                    setLineSpacing(0f, 0.9f)

                    // Set letter spacing for better monospace appearance
                    letterSpacing = 0.05f

                    // Ensure text doesn't wrap
                    maxLines = Integer.MAX_VALUE

                    // Set background color to simulate paper
                    setBackgroundColor(android.graphics.Color.parseColor("#FEFEFE"))

                    // Add padding for better appearance
                    setPadding(16, 16, 16, 16)
                }
            } else {
                cardExtractedText.visibility = View.GONE
            }
        }
    }

    private fun showDeleteConfirmationDialog() {
        currentExpense?.let { expense ->
            AlertDialog.Builder(requireContext())
                .setTitle("Delete Expense")
                .setMessage("Are you sure you want to delete this expense for R${String.format("%.2f", expense.amount)}?")
                .setPositiveButton("Delete") { _, _ ->
                    viewModel.deleteExpense(expense)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_EXPENSE_ID = "expense_id"

        fun newInstance(expenseId: Long): ExpenseDetailFragment {
            return ExpenseDetailFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_EXPENSE_ID, expenseId)
                }
            }
        }
    }
}