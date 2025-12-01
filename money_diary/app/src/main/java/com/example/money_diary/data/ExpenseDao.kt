package com.example.money_diary.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ExpenseDao {
    // 1. 新增記帳紀錄
    @Insert
    suspend fun insert(record: ExpenseRecord)

    // 2. [新增功能] 刪除記帳紀錄
    // 這是為了實作「左滑刪除」功能
    @Delete
    suspend fun delete(record: ExpenseRecord)

    // 3. 取得所有紀錄 (依照時間由新到舊排序)
    // 這是給報表頁 (ReportFragment) 顯示列表用的
    @Query("SELECT * FROM expense_table ORDER BY timestamp DESC")
    fun getAllRecords(): LiveData<List<ExpenseRecord>>

    // 4. [新增功能] 關鍵字搜尋
    // 使用 SQL 的 LIKE 語法進行模糊比對
    // 只要「地點」或是「分類」包含關鍵字，就會被撈出來
    @Query("SELECT * FROM expense_table WHERE location LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchDatabase(query: String): LiveData<List<ExpenseRecord>>

    // 5. 取得特定時間範圍的紀錄
    // 這是給統計頁 (StatsFragment) 畫圓餅圖用的 (例如只撈本月資料)
    @Query("SELECT * FROM expense_table WHERE timestamp >= :startTime AND timestamp <= :endTime")
    suspend fun getRecordsByDateRange(startTime: Long, endTime: Long): List<ExpenseRecord>
}