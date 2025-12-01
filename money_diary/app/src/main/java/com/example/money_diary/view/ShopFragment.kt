package com.example.money_diary.view

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.airbnb.lottie.LottieAnimationView
import com.example.money_diary.R
import com.example.money_diary.data.CoinManager

class ShopFragment : Fragment() {

    private lateinit var tvShopCoins: TextView
    private lateinit var btnEquipCat: Button
    private lateinit var btnBuyDog: Button
    private lateinit var btnBuyRabbit: Button // [新增]
    private lateinit var btnBuyDragon: Button // [新增]

    private lateinit var lottieBox: LottieAnimationView
    private lateinit var btnGacha: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_shop, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindViews(view)
        refreshUI()

        // 1. 貓咪
        btnEquipCat.setOnClickListener {
            CoinManager.setCurrentPet(requireContext(), "pet_cat")
            Toast.makeText(context, "已更換成 呼嚕貓咪！", Toast.LENGTH_SHORT).show()
            refreshUI()
        }

        // 2. 狗狗 ($50)
        btnBuyDog.setOnClickListener {
            handlePurchaseOrEquip("pet_dog", 50, "忠誠狗狗")
        }

        // 3. [新增] 兔子 ($150)
        btnBuyRabbit.setOnClickListener {
            handlePurchaseOrEquip("pet_rabbit", 150, "月兔")
        }

        // 4. [新增] 巨龍 ($1000)
        btnBuyDragon.setOnClickListener {
            handlePurchaseOrEquip("pet_dragon", 1000, "傳說巨龍")
        }

        // 5. 扭蛋
        btnGacha.setOnClickListener {
            handleGacha()
        }
    }

    private fun bindViews(view: View) {
        tvShopCoins = view.findViewById(R.id.tvShopCoins)
        btnEquipCat = view.findViewById(R.id.btnEquipCat)
        btnBuyDog = view.findViewById(R.id.btnBuyDog)
        btnBuyRabbit = view.findViewById(R.id.btnBuyRabbit) // [新增]
        btnBuyDragon = view.findViewById(R.id.btnBuyDragon) // [新增]

        lottieBox = view.findViewById(R.id.lottieBox)
        btnGacha = view.findViewById(R.id.btnGacha)
    }

    // --- 扭蛋邏輯 ---
    private fun handleGacha() {
        val price = 30

        if (CoinManager.spendCoins(requireContext(), price)) {
            refreshUI()

            btnGacha.isEnabled = false
            btnGacha.text = "開獎中..."
            lottieBox.speed = 1.5f
            lottieBox.playAnimation()

            Handler(Looper.getMainLooper()).postDelayed({
                val prizePetId = CoinManager.drawPet()
                showGachaResult(prizePetId)

                lottieBox.progress = 0f
                lottieBox.pauseAnimation()
                btnGacha.isEnabled = true
                btnGacha.text = "試試手氣 ($30)"
            }, 1500)

        } else {
            Toast.makeText(context, "金幣不足！需要 $30", Toast.LENGTH_SHORT).show()
        }
    }

    // [美化版] 顯示開獎結果
    private fun showGachaResult(petId: String) {
        // 1. 準備資料
        val (petName, petRawRes, colorColor) = when(petId) {
            "pet_dragon" -> Triple("傳說巨龍", R.raw.pet_dragon, "#D84315") // 紅色
            "pet_rabbit" -> Triple("月兔", R.raw.pet_rabbit, "#AB47BC")     // 紫色
            "pet_dog" -> Triple("忠誠狗狗", R.raw.pet_dog, "#00695C")       // 綠色
            else -> Triple("呼嚕貓咪", R.raw.pet_cat, "#FF8F00")            // 橘色
        }

        // 2. 判斷是否重複
        val isDuplicate = CoinManager.isPetUnlocked(requireContext(), petId)
        val description = if (isDuplicate) {
            CoinManager.addCoins(requireContext(), 5)
            refreshUI()
            "可惜已經擁有過了...\n退還 5 金幣作為安慰獎。"
        } else {
            CoinManager.unlockPet(requireContext(), petId)
            CoinManager.setCurrentPet(requireContext(), petId)
            refreshUI()
            "恭喜獲得新夥伴！\n已自動為您裝備。"
        }

        // 3. 建構自訂 Dialog
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_gacha_result, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false) // 禁止點擊旁邊關閉，逼使用者按按鈕
            .create()

        // 讓 Dialog 背景透明 (這樣圓角才看得到)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))

        // 4. 綁定 UI 元件
        val headerContainer = dialogView.findViewById<View>(R.id.headerContainer)
        val tvResultTitle = dialogView.findViewById<TextView>(R.id.tvResultTitle)
        val lottieResultPet = dialogView.findViewById<LottieAnimationView>(R.id.lottieResultPet)
        val tvPetName = dialogView.findViewById<TextView>(R.id.tvPetName)
        val tvDescription = dialogView.findViewById<TextView>(R.id.tvDescription)
        val btnConfirm = dialogView.findViewById<Button>(R.id.btnConfirm)
        // val lottieConfetti = dialogView.findViewById<LottieAnimationView>(R.id.lottieConfetti) // 如果有的話

        // 5. 設定內容
        tvPetName.text = petName
        tvDescription.text = description

        // 設定動畫
        lottieResultPet.setAnimation(petRawRes)
        lottieResultPet.playAnimation()

        // 根據稀有度改變顏色
        val color = Color.parseColor(colorColor)
        headerContainer.setBackgroundColor(color)
        btnConfirm.setBackgroundColor(color)

        if (isDuplicate) {
            tvResultTitle.text = "再接再厲 💪"
            // lottieConfetti.visibility = View.GONE // 重複的話不放彩帶
        } else {
            tvResultTitle.text = "🎉 恭喜獲得 🎉"
        }

        // 6. 設定按鈕事件
        btnConfirm.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    // --- 購買與裝備邏輯 ---
    private fun handlePurchaseOrEquip(petId: String, price: Int, name: String) {
        if (CoinManager.isPetUnlocked(requireContext(), petId)) {
            CoinManager.setCurrentPet(requireContext(), petId)
            Toast.makeText(context, "已更換成 $name！", Toast.LENGTH_SHORT).show()
            refreshUI()
        } else {
            if (CoinManager.spendCoins(requireContext(), price)) {
                CoinManager.unlockPet(requireContext(), petId)
                CoinManager.setCurrentPet(requireContext(), petId)
                Toast.makeText(context, "購買成功！", Toast.LENGTH_SHORT).show()
                refreshUI()
            } else {
                Toast.makeText(context, "金幣不足！", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun refreshUI() {
        val coins = CoinManager.getCoins(requireContext())
        tvShopCoins.text = "我的金幣: 💰 $coins"

        val currentPet = CoinManager.getCurrentPet(requireContext())

        // 更新所有按鈕狀態
        updateButtonState(btnEquipCat, "pet_cat", 0, currentPet)
        updateButtonState(btnBuyDog, "pet_dog", 50, currentPet)
        updateButtonState(btnBuyRabbit, "pet_rabbit", 150, currentPet) // [新增]
        updateButtonState(btnBuyDragon, "pet_dragon", 1000, currentPet) // [新增]
    }

    private fun updateButtonState(btn: Button, petId: String, price: Int, currentPet: String) {
        if (currentPet == petId) {
            btn.text = "裝備中"
            btn.isEnabled = false
            btn.setBackgroundColor(Color.parseColor("#BDBDBD"))
        } else {
            if (CoinManager.isPetUnlocked(requireContext(), petId)) {
                btn.text = "裝備"
                btn.isEnabled = true
                btn.setBackgroundColor(Color.parseColor("#FFA000"))
            } else {
                btn.text = "購買 ($$price)"
                btn.isEnabled = true
                btn.setBackgroundColor(Color.parseColor("#009688"))
            }
        }
    }
}