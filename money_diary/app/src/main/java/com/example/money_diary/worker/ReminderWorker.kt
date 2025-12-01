package com.example.money_diary.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.money_diary.MainActivity
import com.example.money_diary.R

// Worker 是在背景執行的工作單元
class ReminderWorker(context: Context, workerParams: WorkerParameters) : Worker(context, workerParams) {

    // 這是 Worker 唯一要做的事情：執行 doWork
    override fun doWork(): Result {
        // 執行發送通知的函式
        triggerNotification()

        // 告訴系統工作成功完成了
        return Result.success()
    }

    private fun triggerNotification() {
        val context = applicationContext
        val channelId = "money_diary_daily_reminder"
        val channelName = "每日記帳提醒"
        val notificationId = 1001

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // 1. 建立通知管道 (Android 8.0+ 必須)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "提醒使用者回來記帳"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 2. 設定點擊通知後要打開的頁面 (MainActivity)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        // PendingIntent 是「延遲執行的意圖」，交給系統在點擊時觸發
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE // 安全性設定
        )

        // 3. 建立通知內容
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_food) // 使用你現有的圖示 (例如餐飲圖示)
            .setContentTitle("錢錢日記 📖")
            .setContentText("今天還沒記帳嗎？記得回來紀錄喔！")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent) // 設定點擊動作
            .setAutoCancel(true) // 點擊後自動消失
            .build()

        // 4. 發送通知
        notificationManager.notify(notificationId, notification)
    }
}