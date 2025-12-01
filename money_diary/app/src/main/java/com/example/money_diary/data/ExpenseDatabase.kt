package com.example.money_diary.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// 這裡宣告資料庫包含哪些 Entity (目前只有 ExpenseRecord)
@Database(entities = [ExpenseRecord::class], version = 1, exportSchema = false)
abstract class ExpenseDatabase : RoomDatabase() {

    abstract fun expenseDao(): ExpenseDao

    companion object {
        // Singleton 模式，確保全域只有一個資料庫實體
        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getDatabase(context: Context): ExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ExpenseDatabase::class.java,
                    "expense_database" // 資料庫的檔案名稱
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}