package com.example.money_diary.data

import androidx.lifecycle.LiveData

class ExpenseRepository(private val expenseDao: ExpenseDao) {

    // 1. 取得所有資料 (給報表頁用)
    val allRecords: LiveData<List<ExpenseRecord>> = expenseDao.getAllRecords()

    // 2. 新增資料
    suspend fun insert(record: ExpenseRecord) {
        expenseDao.insert(record)
    }

    // 3. [修正] 刪除資料
    // 注意：這裡不需要 viewModelScope，只要宣告 suspend 即可
    suspend fun delete(record: ExpenseRecord) {
        expenseDao.delete(record)
    }

    // 4. [修正] 搜尋資料
    // 直接回傳 DAO 的查詢結果即可
    fun searchDatabase(query: String): LiveData<List<ExpenseRecord>> {
        return expenseDao.searchDatabase(query)
    }

    // 5. 取得區間資料 (給統計頁用)
    suspend fun getRecordsByDateRange(start: Long, end: Long): List<ExpenseRecord> {
        return expenseDao.getRecordsByDateRange(start, end)
    }
}