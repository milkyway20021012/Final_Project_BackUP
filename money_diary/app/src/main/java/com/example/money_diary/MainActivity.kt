package com.example.money_diary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.money_diary.view.InputFragment
import com.example.money_diary.view.ReportFragment
import com.example.money_diary.view.ShopFragment
import com.example.money_diary.view.StatsFragment
import com.example.money_diary.viewmodel.MainViewModel
import com.example.money_diary.worker.ReminderWorker
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    lateinit var drawerLayout: DrawerLayout
    private lateinit var viewModel: MainViewModel // [新增] 需要 ViewModel 拿資料

    // [新增] 匯出檔案的啟動器
    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv") // 指定檔案類型
    ) { uri ->
        if (uri != null) {
            // 使用者選好位置了，開始寫入
            exportDataToUri(uri)
        } else {
            Toast.makeText(this, "取消匯出", Toast.LENGTH_SHORT).show()
        }
    }

    // 權限請求 (每日提醒用)
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            setupDailyReminder()
        } else {
            Toast.makeText(this, "通知權限未開啟，您將無法收到每日提醒", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // [新增] 初始化 ViewModel
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]

        setupDrawer()
        setupBottomNavigation()

        if (savedInstanceState == null) {
            loadFragment(InputFragment())
        }

        checkNotificationPermission()
    }

    // --- 核心功能：匯出邏輯 ---
    private fun startExportProcess() {
        // 1. 取得當前時間當作檔名
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val fileName = "MoneyDiary_Backup_$timeStamp.csv"

        // 2. 啟動系統檔案建立器 (讓使用者選位置)
        exportCsvLauncher.launch(fileName)
    }

    private fun exportDataToUri(uri: android.net.Uri) {
        // 1. 從 ViewModel 取得最新資料
        // 注意：這裡直接拿 allRecords 的值，如果資料量超大建議用 Coroutine，但期末作業這樣夠了
        val records = viewModel.allRecords.value

        if (records.isNullOrEmpty()) {
            Toast.makeText(this, "目前沒有資料可匯出", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            // 2. 開啟輸出串流
            contentResolver.openOutputStream(uri)?.use { outputStream ->
                val writer = BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8))

                // [關鍵] 加入 BOM (Byte Order Mark)，讓 Excel 能正確顯示中文，不然會變亂碼
                writer.write("\uFEFF")

                // 3. 寫入標題列
                writer.write("日期,時間,分類,類型,金額,地點\n")

                // 4. 寫入每一筆資料
                val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

                for (record in records) {
                    val date = Date(record.timestamp)
                    val dateStr = dateFormat.format(date)
                    val timeStr = timeFormat.format(date)
                    val typeStr = if (record.type == 0) "支出" else "收入"

                    // 組合 CSV 字串 (例如: 2023/12/01,12:00,餐飲,支出,100,7-11)
                    val line = "$dateStr,$timeStr,${record.category},$typeStr,${record.amount},${record.location}\n"
                    writer.write(line)
                }

                writer.flush()
                writer.close()
                Toast.makeText(this, "匯出成功！已儲存至手機", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "匯出失敗：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // --- 設定側邊欄 (Sidebar) ---
    private fun setupDrawer() {
        drawerLayout = findViewById(R.id.drawer_layout)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_profile -> Toast.makeText(this, "個人檔案 (功能開發中)", Toast.LENGTH_SHORT).show()
                R.id.nav_theme -> Toast.makeText(this, "更換主題 (功能開發中)", Toast.LENGTH_SHORT).show()

                // [修改] 綁定備份按鈕 -> 執行匯出
                R.id.nav_backup -> {
                    startExportProcess()
                }

                R.id.nav_settings -> Toast.makeText(this, "設定 (功能開發中)", Toast.LENGTH_SHORT).show()
            }
            menuItem.isChecked = true
            drawerLayout.closeDrawers()
            true
        }
    }

    // --- 設定底部導覽列 ---
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        bottomNav.setOnItemSelectedListener { item ->
            var selectedFragment: Fragment? = null
            when (item.itemId) {
                R.id.nav_input -> selectedFragment = InputFragment()
                R.id.nav_stats -> selectedFragment = StatsFragment()
                R.id.nav_report -> selectedFragment = ReportFragment()
                R.id.nav_shop -> selectedFragment = ShopFragment()
            }
            if (selectedFragment != null) {
                loadFragment(selectedFragment)
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                setupDailyReminder()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            setupDailyReminder()
        }
    }

    private fun setupDailyReminder() {
        try {
            val workRequest = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS).build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "DailyReminder",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}