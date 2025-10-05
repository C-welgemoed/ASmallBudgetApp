package com.example.budgetapp.data.repository


import androidx.lifecycle.LiveData
import com.example.budgetapp.data.database.dao.ExpenseDao
import com.example.budgetapp.data.database.entities.Expense
import java.util.Date

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    fun getAllExpenses(): LiveData<List<Expense>> = expenseDao.getAllExpenses()

    fun getExpensesByDateRange(startDate: Date, endDate: Date): LiveData<List<Expense>> =
        expenseDao.getExpensesByDateRange(startDate, endDate)

    fun getTotalExpenses(): LiveData<Double?> = expenseDao.getTotalExpenses()

    fun getTotalExpensesByDateRange(startDate: Date, endDate: Date): LiveData<Double?> =
        expenseDao.getTotalExpensesByDateRange(startDate, endDate)

    suspend fun insertExpense(expense: Expense): Long = expenseDao.insertExpense(expense)

    suspend fun updateExpense(expense: Expense) = expenseDao.updateExpense(expense)

    suspend fun deleteExpense(expense: Expense) = expenseDao.deleteExpense(expense)

    suspend fun getExpenseById(id: Long): Expense? = expenseDao.getExpenseById(id)
}