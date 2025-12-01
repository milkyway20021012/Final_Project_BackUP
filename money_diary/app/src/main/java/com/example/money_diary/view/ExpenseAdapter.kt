package com.example.money_diary.view // 確認 package 正確

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.money_diary.R
import com.example.money_diary.data.ExpenseRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 使用 ListAdapter 是 Android 官方推薦的高效做法
class ExpenseAdapter : ListAdapter<ExpenseRecord, ExpenseAdapter.ExpenseViewHolder>(WordsComparator()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)
        return ExpenseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val current = getItem(position)
        holder.bind(current)
    }

    class ExpenseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
        private val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        private val imgIcon: ImageView = itemView.findViewById(R.id.imgIcon)
        private val tvLocation: TextView = itemView.findViewById(R.id.tvLocation) // 記得加這個變數
        fun bind(record: ExpenseRecord) {
            tvCategory.text = record.category

            // 處理金額顏色與正負號
            if (record.type == 1) { // 收入
                tvAmount.text = "+ $${record.amount}"
                tvAmount.setTextColor(android.graphics.Color.parseColor("#4CAF50")) // 綠色
            } else { // 支出
                tvAmount.text = "- $${record.amount}"
                tvAmount.setTextColor(android.graphics.Color.parseColor("#D32F2F")) // 紅色
            }

            // 處理時間顯示 (簡化顯示)
            val sdf = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
            tvDate.text = sdf.format(Date(record.timestamp))

            // 處理地點 (加個 Emoji 比較可愛)
            tvLocation.text = if (record.location.isNotEmpty() && record.location != "未指定") {
                "${record.location}"
            } else {
                "未指定"
            }

            // 根據分類換圖示 (這裡保持你原本的邏輯)
            val iconResId = when (record.category) {
                "餐飲", "薪水" -> R.drawable.ic_food // 這裡記得加上你的收入分類
                "交通", "獎金" -> R.drawable.ic_transport
                "娛樂", "投資" -> R.drawable.ic_entertainment
                else -> R.drawable.ic_other
            }
            imgIcon.setImageResource(iconResId)
        }
    }

    // 這是用來比較資料有沒有變動的工具，讓列表更新更順暢
    class WordsComparator : DiffUtil.ItemCallback<ExpenseRecord>() {
        override fun areItemsTheSame(oldItem: ExpenseRecord, newItem: ExpenseRecord): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ExpenseRecord, newItem: ExpenseRecord): Boolean {
            return oldItem == newItem
        }
    }
}