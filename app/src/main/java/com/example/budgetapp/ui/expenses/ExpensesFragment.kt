package com.example.budgetapp.ui.expenses

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.budgetapp.R
import com.example.budgetapp.data.database.entities.Expense
import com.example.budgetapp.databinding.FragmentExpensesBinding
import com.example.budgetapp.ui.expensedetail.ExpenseDetailFragment

class ExpensesFragment : Fragment() {
    private var _binding: FragmentExpensesBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ExpenseViewModel by viewModels()
    private lateinit var adapter: ExpenseAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExpensesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = ExpenseAdapter { expense ->
            navigateToExpenseDetail(expense)
        }

        binding.recyclerViewExpenses.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ExpensesFragment.adapter
        }
    }

    private fun observeViewModel() {
        viewModel.allExpenses.observe(viewLifecycleOwner) { expenses ->
            adapter.submitList(expenses)

            // Show/hide empty state
            if (expenses.isEmpty()) {
                binding.recyclerViewExpenses.visibility = View.GONE
                binding.emptyStateLayout.visibility = View.VISIBLE
            } else {
                binding.recyclerViewExpenses.visibility = View.VISIBLE
                binding.emptyStateLayout.visibility = View.GONE
            }
        }

        viewModel.totalExpenses.observe(viewLifecycleOwner) { total ->
            binding.textTotalExpenses.text = "Total: R${String.format("%.2f", total ?: 0.0)}"
        }
    }

    private fun navigateToExpenseDetail(expense: Expense) {
        val detailFragment = ExpenseDetailFragment.newInstance(expense.id)

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, detailFragment)
            .addToBackStack(null)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}