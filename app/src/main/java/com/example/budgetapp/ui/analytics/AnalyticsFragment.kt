package com.example.budgetapp.ui.analytics

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.budgetapp.databinding.FragmentAnalyticsBinding
import com.example.budgetapp.ui.expenses.ExpenseViewModel
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.Description
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import java.text.SimpleDateFormat
import java.util.*

class AnalyticsFragment : Fragment() {
    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeViewModel()
        setupChart()
    }

    private fun observeViewModel() {
        viewModel.allExpenses.observe(viewLifecycleOwner) { expenses ->
            updateChart(expenses)
            updateStats(expenses)
        }
    }

    private fun setupChart() {
        binding.lineChart.apply {
            val desc = Description()
            desc.text = "Daily Expenses"
            description = desc
            setTouchEnabled(true)
            isDragEnabled = true
            setScaleEnabled(true)
        }
    }

    private fun updateChart(expenses: List<com.example.budgetapp.data.database.entities.Expense>) {
        // Group expenses by date and sum amounts
        val dateFormat = SimpleDateFormat("MM/dd", Locale.getDefault())
        val dailyExpenses = expenses
            .groupBy { dateFormat.format(it.date) }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedBy { it.first }

        val entries = dailyExpenses.mapIndexed { index, (_, amount) ->
            Entry(index.toFloat(), amount.toFloat())
        }

        val dataSet = LineDataSet(entries, "Daily Expenses").apply {
            color = Color.BLUE
            valueTextColor = Color.BLACK
            lineWidth = 2f
            circleRadius = 4f
            setCircleColor(Color.BLUE)
        }

        val lineData = LineData(dataSet)
        binding.lineChart.data = lineData
        binding.lineChart.invalidate()
    }

    private fun updateStats(expenses: List<com.example.budgetapp.data.database.entities.Expense>) {
        val totalExpenses = expenses.sumOf { it.amount }
        val averageExpense = if (expenses.isNotEmpty()) totalExpenses / expenses.size else 0.0
        val expenseCount = expenses.size

        binding.apply {
            textTotalExpenses.text = "Total: R${String.format("%.2f", totalExpenses)}"
            textAverageExpense.text = "Average: R${String.format("%.2f", averageExpense)}"
            textExpenseCount.text = "Count: $expenseCount"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}