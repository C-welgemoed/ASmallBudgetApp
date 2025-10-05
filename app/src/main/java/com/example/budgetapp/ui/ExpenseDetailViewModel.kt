package com.example.budgetapp.ui.expensedetail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.budgetapp.data.database.BudgetDatabase
import com.example.budgetapp.data.database.entities.Expense
import com.example.budgetapp.data.repository.ExpenseRepository
import kotlinx.coroutines.launch

class ExpenseDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ExpenseRepository

    private val _expense = MutableLiveData<Expense?>()
    val expense: LiveData<Expense?> = _expense

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _deleteResult = MutableLiveData<Boolean>()
    val deleteResult: LiveData<Boolean> = _deleteResult

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    init {
        val expenseDao = BudgetDatabase.getDatabase(application).expenseDao()
        repository = ExpenseRepository(expenseDao)
    }

    fun loadExpense(expenseId: Long) = viewModelScope.launch {
        _isLoading.value = true
        try {
            val expense = repository.getExpenseById(expenseId)
            _expense.value = expense
            if (expense == null) {
                _error.value = "Expense not found"
            }
        } catch (e: Exception) {
            _error.value = "Error loading expense: ${e.message}"
        } finally {
            _isLoading.value = false
        }
    }

    fun deleteExpense(expense: Expense) = viewModelScope.launch {
        try {
            repository.deleteExpense(expense)
            _deleteResult.value = true
        } catch (e: Exception) {
            _deleteResult.value = false
            _error.value = "Error deleting expense: ${e.message}"
        }
    }

    fun clearError() {
        _error.value = null
    }
}