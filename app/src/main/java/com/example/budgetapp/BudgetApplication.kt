package com.example.budgetapp

import android.app.Application

class BudgetApplication : Application() {
    val database by lazy {
        com.example.budgetapp.data.database.BudgetDatabase.getDatabase(this)
    }

    val repository by lazy {
        com.example.budgetapp.data.repository.ExpenseRepository(database.expenseDao())
    }
}