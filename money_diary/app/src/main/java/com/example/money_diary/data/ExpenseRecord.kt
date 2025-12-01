package com.example.money_diary.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expense_table")
data class ExpenseRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val amount: Int,
    val category: String,
    val location: String, // [新增] 地點
    val type: Int,        // [新增] 0=支出, 1=收入
    val timestamp: Long
)