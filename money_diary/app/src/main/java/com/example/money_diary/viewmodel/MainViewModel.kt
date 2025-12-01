package com.example.money_diary.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.money_diary.data.ExpenseDatabase
import com.example.money_diary.data.ExpenseRecord
import com.example.money_diary.data.ExpenseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository
    val allRecords: LiveData<List<ExpenseRecord>>

    // [新增] 定義時間模式
    enum class TimeMode { WEEK, MONTH, YEAR }

    // [新增] 篩選後的「統計數據」(給圖表用 - Map<分類, 金額>)
    private val _filteredStats = MutableLiveData<Map<String, Int>>()
    val filteredStats: LiveData<Map<String, Int>> = _filteredStats

    // [新增] 篩選後的「紀錄列表」(給報表用 - List<Record>)
    private val _filteredRecords = MutableLiveData<List<ExpenseRecord>>()
    val filteredRecords: LiveData<List<ExpenseRecord>> = _filteredRecords
    // [新增] 趨勢圖數據 LiveData (Map<日期字串, 金額>)
    private val _trendStats = MutableLiveData<Map<String, Int>>()
    val trendStats: LiveData<Map<String, Int>> = _trendStats

    init {
        val expenseDao = ExpenseDatabase.getDatabase(application).expenseDao()
        repository = ExpenseRepository(expenseDao)
        allRecords = repository.allRecords
    }

    // 記帳功能 (維持不變)
    fun addRecord(amountStr: String, category: String, location: String, type: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val amount = amountStr.toIntOrNull()
            if (amount != null && amount > 0) {
                val newRecord = ExpenseRecord(
                    amount = amount,
                    category = category,
                    location = location,
                    type = type,
                    timestamp = System.currentTimeMillis()
                )
                repository.insert(newRecord)
            }
            // 新增後自動重新整理當前統計
            loadRecordsByMode(TimeMode.MONTH) // 預設刷新本月
        }
    }

    // 刪除功能 (維持不變)
    fun deleteRecord(record: ExpenseRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.delete(record)
            // 刪除後自動重新整理
            loadRecordsByMode(TimeMode.MONTH)
        }
    }

    // 搜尋功能 (維持不變)
    fun searchDatabase(query: String): LiveData<List<ExpenseRecord>> {
        return repository.searchDatabase(query)
    }

    // [新增/修改] 萬能時間篩選函式
    fun loadRecordsByMode(mode: TimeMode) {
        viewModelScope.launch(Dispatchers.IO) {
            val calendar = Calendar.getInstance()
            // 結束時間設為現在 (或是今天的 23:59:59)
            val endTime = System.currentTimeMillis()

            // 計算起始時間
            when (mode) {
                TimeMode.WEEK -> {
                    // 設定為本週第一天
                    calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
                    resetTime(calendar)
                }
                TimeMode.MONTH -> {
                    // 設定為本月 1 號
                    calendar.set(Calendar.DAY_OF_MONTH, 1)
                    resetTime(calendar)
                }
                TimeMode.YEAR -> {
                    // 設定為今年 1 月 1 號
                    calendar.set(Calendar.DAY_OF_YEAR, 1)
                    resetTime(calendar)
                }
            }
            val startTime = calendar.timeInMillis

            // 從資料庫撈取該區間資料
            val records = repository.getRecordsByDateRange(startTime, endTime)

            // 1. 列表數據 (不變)
            _filteredRecords.postValue(records)

            // 2. 圓餅圖數據 (不變)
            val statsMap = records.filter { it.type == 0 }
                .groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }
            _filteredStats.postValue(statsMap)

            // 3. [新增] 折線圖數據 (依照日期分組)
            val dateFormat = java.text.SimpleDateFormat("MM/dd", java.util.Locale.getDefault())

            val trendMap = records.filter { it.type == 0 } // 只看支出
                .groupBy { dateFormat.format(java.util.Date(it.timestamp)) } // 轉成 "12/01" 格式當 Key
                .mapValues { entry -> entry.value.sumOf { it.amount } }
                .toSortedMap() // 依照日期排序

            _trendStats.postValue(trendMap)
        }
    }

    // 輔助函式：將時分秒歸零 (00:00:00)
    private fun resetTime(calendar: Calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
    }

    // 為了相容舊程式碼 (InputFragment 用) - 只算本月
    fun calculateCurrentMonthStats() {
        loadRecordsByMode(TimeMode.MONTH)
    }

}