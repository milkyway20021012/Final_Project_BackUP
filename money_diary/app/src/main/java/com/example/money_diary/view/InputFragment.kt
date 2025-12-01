package com.example.money_diary.view

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.location.Geocoder
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.airbnb.lottie.LottieAnimationView
import com.example.money_diary.R
import com.example.money_diary.data.CoinManager
import com.example.money_diary.viewmodel.MainViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import java.util.Locale

class InputFragment : Fragment() {

    private lateinit var viewModel: MainViewModel

    // 狀態
    private var selectedCategory: String = "餐飲"
    private var currentType: Int = 0
    private var budgetLimit: Int = 5000

    // UI
    private lateinit var headerContainer: android.widget.FrameLayout
    private lateinit var etAmount: EditText
    private lateinit var etLocation: TextInputEditText
    private lateinit var chipGroupLocation: ChipGroup
    private lateinit var btnSave: MaterialButton
    private lateinit var btnGps: Button

    private lateinit var toggleGroup: MaterialButtonToggleGroup
    // [新增] 為了改顏色，獨立綁定這兩個按鈕
    private lateinit var btnTypeExpense: MaterialButton
    private lateinit var btnTypeIncome: MaterialButton

    private lateinit var progressBarBudget: ProgressBar
    private lateinit var tvBudgetStatus: TextView

    private lateinit var tvCoins: TextView
    private lateinit var lottiePet: LottieAnimationView
    private lateinit var lottieSuccess: LottieAnimationView

    private lateinit var btnFood: LinearLayout
    private lateinit var btnTransport: LinearLayout
    private lateinit var btnEntertainment: LinearLayout
    private lateinit var btnOther: LinearLayout

    private val requestLocationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            getCurrentLocation()
        } else {
            Toast.makeText(context, "請允許定位權限才能自動填寫地址", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_input, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        bindViews(view)
        setupCategoryButtons()
        setupLocationChips()
        setupTypeToggle()
        setupBudgetMonitor()
        setupSaveButton()
        setupGpsButton()

        updateCoinDisplay()
        updatePetDisplay()
        selectCategory("餐飲", btnFood)

        view.findViewById<ImageView>(R.id.btnMenu).setOnClickListener {
            (requireActivity() as com.example.money_diary.MainActivity).openDrawer()
        }

        // 點擊金幣加錢 (測試用)
        tvCoins.setOnClickListener {
            CoinManager.addCoins(requireContext(), 100)
            updateCoinDisplay()
            Toast.makeText(context, "測試模式：金幣 +100", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        updateCoinDisplay()
        updatePetDisplay()
        // 每次回來都換色
        updateThemeColor()
    }

    private fun bindViews(view: View) {
        headerContainer = view.findViewById(R.id.headerContainer)
        etAmount = view.findViewById(R.id.etAmount)
        etLocation = view.findViewById(R.id.etLocation)
        chipGroupLocation = view.findViewById(R.id.chipGroupLocation)
        btnSave = view.findViewById(R.id.btnSave)
        btnGps = view.findViewById(R.id.btnGps)

        toggleGroup = view.findViewById(R.id.toggleGroup)
        // [新增] 綁定收支按鈕
        btnTypeExpense = view.findViewById(R.id.btnTypeExpense)
        btnTypeIncome = view.findViewById(R.id.btnTypeIncome)

        progressBarBudget = view.findViewById(R.id.progressBarBudget)
        tvBudgetStatus = view.findViewById(R.id.tvBudgetStatus)
        btnFood = view.findViewById(R.id.btnFood)
        btnTransport = view.findViewById(R.id.btnTransport)
        btnEntertainment = view.findViewById(R.id.btnEntertainment)
        btnOther = view.findViewById(R.id.btnOther)

        tvCoins = view.findViewById(R.id.tvCoins)
        lottiePet = view.findViewById(R.id.lottiePet)
        lottieSuccess = view.findViewById(R.id.lottieSuccess)
    }

    // [修改] 根據寵物 ID 換主題色 (包含收支按鈕)
    private fun updateThemeColor() {
        val petId = CoinManager.getCurrentPet(requireContext())

        val colorRes = when(petId) {
            "pet_dog" -> "#00ACC1"    // 狗狗: 青色
            "pet_rabbit" -> "#AB47BC" // 兔子: 紫色
            "pet_dragon" -> "#D84315" // 巨龍: 深紅
            else -> "#00695C"         // 貓咪: 墨綠
        }

        val themeColor = Color.parseColor(colorRes)
        val grayColor = Color.parseColor("#F5F5F5") // 未選中的灰色底

        // 1. Header 背景 & 狀態列 & 記帳按鈕
        headerContainer.setBackgroundColor(themeColor)
        requireActivity().window.statusBarColor = themeColor
        btnSave.backgroundTintList = ColorStateList.valueOf(themeColor)

        // 2. [新增] 動態產生收支按鈕的顏色狀態 (ColorStateList)
        // 定義狀態：選中 (Checked) vs 未選中
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked), // 選中狀態
            intArrayOf(-android.R.attr.state_checked) // 未選中狀態
        )

        // 背景色邏輯：選中=主題色，未選中=灰色
        val bgColors = intArrayOf(
            themeColor,
            grayColor
        )
        val bgStateList = ColorStateList(states, bgColors)

        // 文字色邏輯：選中=白色，未選中=主題色 (這樣才看得到字)
        val textColors = intArrayOf(
            Color.WHITE,
            themeColor
        )
        val textStateList = ColorStateList(states, textColors)

        // 套用到按鈕
        btnTypeExpense.backgroundTintList = bgStateList
        btnTypeExpense.setTextColor(textStateList)

        btnTypeIncome.backgroundTintList = bgStateList
        btnTypeIncome.setTextColor(textStateList)

        // 3. (選用) 也可以順便把分類按鈕選中時的顏色改成主題色
        // 這需要修改 selectCategory 裡的邏輯，這裡暫時維持黃色
    }

    private fun setupGpsButton() {
        btnGps.setOnClickListener {
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                requestLocationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            } else {
                getCurrentLocation()
            }
        }
    }

    private fun getCurrentLocation() {
        Toast.makeText(context, "正在取得最新位置...", Toast.LENGTH_SHORT).show()
        try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext())
            if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            val geocoder = Geocoder(requireContext(), Locale.getDefault())
                            try {
                                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                if (!addresses.isNullOrEmpty()) {
                                    val address = addresses[0]
                                    val fullAddress = address.getAddressLine(0)
                                        .replace("台灣", "")
                                        .replace(address.postalCode ?: "", "")
                                        .trim()
                                    etLocation.setText(fullAddress)
                                    Toast.makeText(context, "定位成功！", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "找不到地址資訊", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                Toast.makeText(context, "地址轉換失敗 (請檢查網路)", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "無法取得位置，請確認 GPS 已開啟", Toast.LENGTH_SHORT).show()
                        }
                    }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateCoinDisplay() {
        val coins = CoinManager.getCoins(requireContext())
        tvCoins.text = "💰 $coins"
    }

    private fun updatePetDisplay() {
        val petId = CoinManager.getCurrentPet(requireContext())
        val rawRes = when(petId) {
            "pet_dog" -> R.raw.pet_dog
            "pet_rabbit" -> R.raw.pet_rabbit
            "pet_dragon" -> R.raw.pet_dragon
            else -> R.raw.pet_cat
        }
        lottiePet.setAnimation(rawRes)
        lottiePet.playAnimation()
    }

    private fun setupCategoryButtons() {
        btnFood.setOnClickListener {
            val text = if (currentType == 0) "餐飲" else "薪水"
            selectCategory(text, btnFood)
        }
        btnTransport.setOnClickListener {
            val text = if (currentType == 0) "交通" else "獎金"
            selectCategory(text, btnTransport)
        }
        btnEntertainment.setOnClickListener {
            val text = if (currentType == 0) "娛樂" else "投資"
            selectCategory(text, btnEntertainment)
        }
        btnOther.setOnClickListener {
            val text = if (currentType == 0) "其他" else "零用錢"
            selectCategory(text, btnOther)
        }
    }

    private fun setupLocationChips() {
        chipGroupLocation.setOnCheckedStateChangeListener { group, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val chip = group.findViewById<Chip>(checkedIds[0])
                etLocation.setText(chip.text)
            }
        }
    }

    private fun setupTypeToggle() {
        toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                if (checkedId == R.id.btnTypeExpense) {
                    currentType = 0
                    updateCategories("餐飲", "交通", "娛樂", "其他")
                    selectCategory("餐飲", btnFood)
                } else {
                    currentType = 1
                    updateCategories("薪水", "獎金", "投資", "零用錢")
                    selectCategory("薪水", btnFood)
                }
            }
        }
    }

    private fun setupBudgetMonitor() {
        val prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
        budgetLimit = prefs.getInt("monthly_budget", 5000)

        tvBudgetStatus.setOnClickListener {
            showSetBudgetDialog()
        }

        viewModel.allRecords.observe(viewLifecycleOwner) { records ->
            val totalExpense = records.filter { it.type == 0 }.sumOf { it.amount }
            val progress = if (budgetLimit > 0) (totalExpense * 100 / budgetLimit).toInt() else 0

            progressBarBudget.progress = progress
            tvBudgetStatus.text = "本月預算: $$budgetLimit / 已花: $$totalExpense"

            if (progress > 100) {
                progressBarBudget.progressTintList = ColorStateList.valueOf(Color.RED)
            } else {
                progressBarBudget.progressTintList = ColorStateList.valueOf(Color.parseColor("#009688"))
            }
        }
    }

    private fun showSetBudgetDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_budget, null)
        val etNewBudget = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etNewBudget)
        etNewBudget.setText(budgetLimit.toString())
        etNewBudget.selectAll()

        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setPositiveButton("確定儲存") { _, _ ->
                val newBudgetStr = etNewBudget.text.toString()
                if (newBudgetStr.isNotEmpty()) {
                    val newBudget = newBudgetStr.toInt()
                    if (newBudget > 0) {
                        budgetLimit = newBudget
                        val prefs = requireContext().getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
                        prefs.edit().putInt("monthly_budget", newBudget).apply()

                        Toast.makeText(context, "預算已更新為 $$newBudget", Toast.LENGTH_SHORT).show()
                        viewModel.allRecords.value?.let { }

                        val currentText = tvBudgetStatus.text.toString()
                        tvBudgetStatus.text = "..."
                        tvBudgetStatus.text = currentText
                    }
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun setupSaveButton() {
        btnSave.setOnClickListener {
            val amountText = etAmount.text.toString()
            val locationText = etLocation.text.toString().ifEmpty { "未指定" }

            if (amountText.isEmpty()) {
                Toast.makeText(context, "請輸入金額", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.addRecord(amountText, selectedCategory, locationText, currentType)

                val isCoinEarned = CoinManager.tryAddCoins(requireContext(), 10)

                if (isCoinEarned) {
                    updateCoinDisplay()
                    lottiePet.playAnimation()
                    playSuccessAnimation()
                    val remaining = CoinManager.getRemainingDailyLimit(requireContext())
                    Toast.makeText(context, "記帳成功！金幣 +10 ✨ (今日剩餘: $remaining)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "記帳成功！(本日金幣已達上限)", Toast.LENGTH_SHORT).show()
                }

                etAmount.setText("")
                etLocation.setText("")
                chipGroupLocation.clearCheck()
            }
        }
    }

    private fun playSuccessAnimation() {
        lottieSuccess.visibility = View.VISIBLE
        lottieSuccess.playAnimation()
        lottieSuccess.addAnimatorListener(object : android.animation.Animator.AnimatorListener {
            override fun onAnimationStart(animation: android.animation.Animator) {}
            override fun onAnimationEnd(animation: android.animation.Animator) {
                lottieSuccess.visibility = View.GONE
            }
            override fun onAnimationCancel(animation: android.animation.Animator) {}
            override fun onAnimationRepeat(animation: android.animation.Animator) {}
        })
    }

    private fun updateCategories(t1: String, t2: String, t3: String, t4: String) {
        setBtnText(btnFood, t1)
        setBtnText(btnTransport, t2)
        setBtnText(btnEntertainment, t3)
        setBtnText(btnOther, t4)
    }

    private fun setBtnText(view: LinearLayout, text: String) {
        (view.getChildAt(1) as TextView).text = text
    }

    private fun selectCategory(category: String, selectedView: LinearLayout) {
        selectedCategory = category
        resetButtonColor(btnFood)
        resetButtonColor(btnTransport)
        resetButtonColor(btnEntertainment)
        resetButtonColor(btnOther)

        val icon = selectedView.getChildAt(0) as ImageView
        icon.background.setTint(Color.parseColor("#FFD54F"))
        icon.setColorFilter(Color.parseColor("#FFFFFF"))
    }

    private fun resetButtonColor(view: LinearLayout) {
        val icon = view.getChildAt(0) as ImageView
        icon.background.setTint(Color.parseColor("#F5F5F5"))
        icon.setColorFilter(Color.parseColor("#555555"))
    }
}