package com.example.money_diary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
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
import com.example.money_diary.data.CoinManager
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

    // 側邊欄變數
    lateinit var drawerLayout: DrawerLayout

    // ViewModel (用於匯出資料)
    private lateinit var viewModel: MainViewModel

    // [功能] 匯出 CSV 的啟動器
    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            exportDataToUri(uri)
        } else {
            Toast.makeText(this, "取消匯出", Toast.LENGTH_SHORT).show()
        }
    }

    // [功能] 請求通知權限的啟動器 (Android 13+)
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

        // 初始化 ViewModel
        viewModel = ViewModelProvider(this)[MainViewModel::class.java]

        // 1. 設定側邊欄
        setupDrawer()

        // 2. 設定底部導覽列
        setupBottomNavigation()

        // 3. 預設顯示記帳頁
        if (savedInstanceState == null) {
            loadFragment(InputFragment())
        }

        // 4. 檢查並設定每日提醒
        checkNotificationPermission()
    }

    // 當 Activity 恢復時 (例如從設定頁回來)，更新側邊欄的寵物資訊
    override fun onResume() {
        super.onResume()
        updateDrawerHeader()
    }

    // --- 設定側邊欄邏輯 ---
    private fun setupDrawer() {
        drawerLayout = findViewById(R.id.drawer_layout)
        val navView = findViewById<NavigationView>(R.id.nav_view)

        // 初始化 Header 資訊
        updateDrawerHeader()

        navView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_profile -> Toast.makeText(this, "個人檔案 (功能開發中)", Toast.LENGTH_SHORT).show()
                R.id.nav_theme -> Toast.makeText(this, "更換主題 (功能開發中)", Toast.LENGTH_SHORT).show()

                // [功能] 備份資料 -> 執行匯出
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

    // [功能] 更新側邊欄 Header 的寵物與稱號
    private fun updateDrawerHeader() {
        val navView = findViewById<NavigationView>(R.id.nav_view) ?: return
        val headerView = navView.getHeaderView(0)
        val imgPet = headerView.findViewById<ImageView>(R.id.imgNavHeaderPet)
        val tvDesc = headerView.findViewById<TextView>(R.id.tvAppDesc)

        // 讀取當前寵物
        val currentPet = CoinManager.getCurrentPet(this)

        // 根據寵物更換圖片與稱號
        val (iconRes, title) = when(currentPet) {
            "pet_dragon" -> Pair(R.drawable.ic_entertainment, "Lv.99 馴龍高手") // 這裡暫時用內建圖示代替，若有大頭貼資源可更換
            "pet_rabbit" -> Pair(R.drawable.ic_entertainment, "Lv.20 月兔搗藥")
            "pet_dog" -> Pair(R.drawable.ic_entertainment, "Lv.10 忠誠夥伴")
            else -> Pair(R.drawable.ic_entertainment, "Lv.5 貓咪鏟屎官")
        }

        // imgPet.setImageResource(iconRes) // 如果你有寵物大頭貼圖檔可解開這行
        tvDesc.text = title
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

    // 公開函式：給 Fragment 呼叫以開啟側邊欄
    fun openDrawer() {
        drawerLayout.openDrawer(GravityCompat.START)
    }

    // --- 通知權限檢查 ---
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

    // --- 匯出 CSV 邏輯 ---
    private fun startExportProcess() {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val fileName = "MoneyDiary_Backup_$timeStamp.csv"
        exportCsvLauncher.launch(fileName)
    }

    private fun exportDataToUri(uri: android.net.Uri) {
        val records = viewModel.allRecords.value

        if (records.isNullOrEmpty()) {
            Toast.makeText(this, "目前沒有資料可匯出", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            contentResolver.openOutputStream(uri)?.use { outputStream ->
                val writer = BufferedWriter(OutputStreamWriter(outputStream, Charsets.UTF_8))
                writer.write("\uFEFF") // BOM for Excel
                writer.write("日期,時間,分類,類型,金額,地點\n")

                val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

                for (record in records) {
                    val date = Date(record.timestamp)
                    val dateStr = dateFormat.format(date)
                    val timeStr = timeFormat.format(date)
                    val typeStr = if (record.type == 0) "支出" else "收入"

                    val line = "$dateStr,$timeStr,${record.category},$typeStr,${record.amount},${record.location}\n"
                    writer.write(line)
                }

                writer.flush()
                writer.close()
                Toast.makeText(this, "匯出成功！", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "匯出失敗：${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}