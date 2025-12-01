package com.example.money_diary.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CoinManager {
    private const val PREF_NAME = "game_data"

    // Keys
    private const val KEY_COINS = "coins"
    private const val KEY_CURRENT_PET = "current_pet"
    private const val KEY_UNLOCKED_PETS = "unlocked_pets"
    private const val KEY_LAST_EARN_DATE = "last_earn_date"
    private const val KEY_DAILY_EARNED = "daily_earned"

    const val DAILY_LIMIT = 100

    // --- 基礎金幣功能 ---
// 取得目前金幣
    fun getCoins(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        // [修改] 將最後面的 0 改成 300
        return prefs.getInt(KEY_COINS, 300)
    }

    fun tryAddCoins(context: Context, amount: Int): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val lastDate = prefs.getString(KEY_LAST_EARN_DATE, "") ?: ""
        var dailyEarned = prefs.getInt(KEY_DAILY_EARNED, 0)

        if (todayDate != lastDate) {
            dailyEarned = 0
            prefs.edit().putString(KEY_LAST_EARN_DATE, todayDate).apply()
        }

        if (dailyEarned >= DAILY_LIMIT) return false

        val actualAdd = if (dailyEarned + amount > DAILY_LIMIT) DAILY_LIMIT - dailyEarned else amount
        val currentCoins = getCoins(context)

        prefs.edit()
            .putInt(KEY_COINS, currentCoins + actualAdd)
            .putInt(KEY_DAILY_EARNED, dailyEarned + actualAdd)
            .apply()

        return true
    }

    fun addCoins(context: Context, amount: Int) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val current = getCoins(context)
        prefs.edit().putInt(KEY_COINS, current + amount).apply()
    }

    fun getRemainingDailyLimit(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val lastDate = prefs.getString(KEY_LAST_EARN_DATE, "") ?: ""
        if (todayDate != lastDate) return DAILY_LIMIT
        val dailyEarned = prefs.getInt(KEY_DAILY_EARNED, 0)
        return (DAILY_LIMIT - dailyEarned).coerceAtLeast(0)
    }

    fun spendCoins(context: Context, amount: Int): Boolean {
        val current = getCoins(context)
        if (current >= amount) {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_COINS, current - amount).apply()
            return true
        }
        return false
    }

    // --- 寵物系統 ---
    fun getCurrentPet(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_CURRENT_PET, "pet_cat") ?: "pet_cat"
    }

    fun setCurrentPet(context: Context, petId: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CURRENT_PET, petId).apply()
    }

    fun isPetUnlocked(context: Context, petId: String): Boolean {
        if (petId == "pet_cat") return true
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val unlocked = prefs.getStringSet(KEY_UNLOCKED_PETS, setOf()) ?: setOf()
        return unlocked.contains(petId)
    }

    fun unlockPet(context: Context, petId: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val unlocked = prefs.getStringSet(KEY_UNLOCKED_PETS, mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        unlocked.add(petId)
        prefs.edit().putStringSet(KEY_UNLOCKED_PETS, unlocked).apply()
    }

    // --- [新增] 扭蛋機率邏輯 ---
    fun drawPet(): String {
        val random = (1..100).random()
        return when {
            random <= 5 -> "pet_dragon"  // 5% 傳說巨龍 (需準備 pet_dragon.json)
            random <= 20 -> "pet_rabbit" // 15% 月兔 (需準備 pet_rabbit.json)
            random <= 50 -> "pet_dog"    // 30% 狗狗
            else -> "pet_cat"            // 50% 貓咪 (安慰獎)
        }
    }
}