package com.example.budgetapp.data.database.entities


import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val description: String,
    val receiptImagePath: String? = null,
    val extractedText: String? = null,
    val date: Date,
    val category: String = "General"
)