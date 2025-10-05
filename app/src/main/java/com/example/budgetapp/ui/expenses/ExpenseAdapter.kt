package com.example.budgetapp.ui.expenses

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.budgetapp.R
import com.example.budgetapp.data.database.entities.Expense
import com.example.budgetapp.databinding.ItemExpenseBinding
import java.text.SimpleDateFormat
import java.util.*

class ExpenseAdapter(
    private val onItemClick: (Expense) -> Unit
) : ListAdapter<Expense, ExpenseAdapter.ExpenseViewHolder>(ExpenseDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val binding = ItemExpenseBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ExpenseViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ExpenseViewHolder(private val binding: ItemExpenseBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(expense: Expense) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

            binding.apply {
                textAmount.text = "R${String.format("%.2f", expense.amount)}"
                textDescription.text = expense.description
                textDate.text = dateFormat.format(expense.date)

                // Load receipt image if available
                expense.receiptImagePath?.let { path ->
                    Glide.with(imageReceipt.context)
                        .load(path)
                        .placeholder(R.drawable.ic_receipt_placeholder)
                        .error(R.drawable.ic_receipt_placeholder)
                        .into(imageReceipt)
                } ?: run {
                    imageReceipt.setImageResource(R.drawable.ic_receipt_placeholder)
                }

                // Set click listener for the entire item
                root.setOnClickListener {
                    onItemClick(expense)
                }

                // Add ripple effect for better UX
                root.isClickable = true
                root.isFocusable = true
            }
        }
    }

    class ExpenseDiffCallback : DiffUtil.ItemCallback<Expense>() {
        override fun areItemsTheSame(oldItem: Expense, newItem: Expense): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Expense, newItem: Expense): Boolean {
            return oldItem == newItem
        }
    }
}