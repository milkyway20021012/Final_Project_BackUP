package com.example.money_diary.view

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.money_diary.R
import com.example.money_diary.viewmodel.MainViewModel
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.android.material.button.MaterialButtonToggleGroup

class StatsFragment : Fragment() {

    private lateinit var viewModel: MainViewModel

    // UI 元件
    private lateinit var pieChart: PieChart
    private lateinit var lineChart: LineChart
    private lateinit var toggleGroup: MaterialButtonToggleGroup
    private lateinit var tvDateRange: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_stats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. 綁定 UI
        pieChart = view.findViewById(R.id.pieChart)
        lineChart = view.findViewById(R.id.lineChart)
        toggleGroup = view.findViewById(R.id.toggleGroupDate)
        tvDateRange = view.findViewById(R.id.tvDateRange)

        // 2. 初始化圖表外觀
        setupPieChart()
        setupLineChart()

        // 3. 綁定 ViewModel
        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        // 4. 觀察數據變化

        // A. 圓餅圖數據 (分類佔比)
        viewModel.filteredStats.observe(viewLifecycleOwner) { statsMap ->
            updatePieChartData(statsMap)
        }

        // B. 折線圖數據 (消費趨勢)
        viewModel.trendStats.observe(viewLifecycleOwner) { trendMap ->
            updateLineChartData(trendMap)
        }

        // 5. 設定時間切換監聽
        toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnWeek -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.WEEK)
                        tvDateRange.text = "本週統計"
                    }
                    R.id.btnMonth -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.MONTH)
                        tvDateRange.text = "本月統計"
                    }
                    R.id.btnYear -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.YEAR)
                        tvDateRange.text = "本年統計"
                    }
                }
            }
        }

        // 6. 預設載入本月
        toggleGroup.check(R.id.btnMonth)
    }

    // --- 圓餅圖設定 (甜甜圈風格) ---
    private fun setupPieChart() {
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = false // 隱藏圖例，直接看圖比較乾淨

        // 設定中間挖空 (甜甜圈效果)
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.holeRadius = 58f
        pieChart.transparentCircleRadius = 61f

        // 中間文字
        pieChart.setDrawCenterText(true)
        pieChart.centerText = "統計"
        pieChart.setCenterTextSize(16f)
        pieChart.setCenterTextColor(Color.GRAY)

        // 動畫與互動
        pieChart.rotationAngle = 0f
        pieChart.isRotationEnabled = true
        pieChart.animateY(1400, com.github.mikephil.charting.animation.Easing.EaseInOutQuad)

        // 無資料時顯示
        pieChart.setNoDataText("此區間沒有支出紀錄喔！")
        pieChart.setNoDataTextColor(Color.BLACK)
    }

    private fun updatePieChartData(stats: Map<String, Int>) {
        val entries = ArrayList<PieEntry>()
        var totalAmount = 0

        stats.forEach { (category, amount) ->
            if (amount > 0) {
                entries.add(PieEntry(amount.toFloat(), category))
                totalAmount += amount
            }
        }

        // 更新中間顯示的總金額
        pieChart.centerText = "總支出\n$$totalAmount"
        pieChart.setCenterTextSize(18f)
        pieChart.setCenterTextColor(Color.parseColor("#00695C"))

        val dataSet = PieDataSet(entries, "")
        dataSet.sliceSpace = 3f
        dataSet.selectionShift = 5f

        // 馬卡龍配色
        dataSet.colors = listOf(
            Color.parseColor("#EF5350"), // 紅
            Color.parseColor("#42A5F5"), // 藍
            Color.parseColor("#66BB6A"), // 綠
            Color.parseColor("#FFCA28"), // 黃
            Color.parseColor("#AB47BC"), // 紫
            Color.parseColor("#8D6E63")  // 棕
        )

        // 數值線條設定 (拉線顯示在外面)
        dataSet.valueLinePart1OffsetPercentage = 80f
        dataSet.valueLinePart1Length = 0.2f
        dataSet.valueLinePart2Length = 0.4f
        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE

        val data = PieData(dataSet)
        data.setValueTextSize(12f)
        data.setValueTextColor(Color.BLACK)
        data.setValueFormatter(PercentFormatter(pieChart)) // 顯示百分比

        pieChart.setUsePercentValues(true)
        pieChart.data = data
        pieChart.highlightValues(null)
        pieChart.invalidate() // 刷新圖表
    }

    // --- 折線圖設定 (趨勢分析) ---
    private fun setupLineChart() {
        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = false

        // X軸設定 (日期)
        val xAxis = lineChart.xAxis
        xAxis.position = XAxis.XAxisPosition.BOTTOM
        xAxis.setDrawGridLines(false)
        xAxis.textColor = Color.parseColor("#666666")
        xAxis.granularity = 1f // 避免標籤重複

        // Y軸設定 (金額)
        lineChart.axisRight.isEnabled = false // 隱藏右邊刻度
        lineChart.axisLeft.textColor = Color.parseColor("#666666")
        lineChart.axisLeft.setDrawGridLines(true)

        lineChart.setNoDataText("尚無趨勢資料")
        lineChart.setNoDataTextColor(Color.BLACK)
        lineChart.setExtraOffsets(10f, 0f, 10f, 10f) // 增加邊距避免裁切
    }

    private fun updateLineChartData(trendMap: Map<String, Int>) {
        val entries = ArrayList<Entry>()
        val labels = ArrayList<String>() // 用來存 X 軸的日期文字 (12/01, 12/02...)

        var index = 0f
        trendMap.forEach { (date, amount) ->
            entries.add(Entry(index, amount.toFloat()))
            labels.add(date)
            index++
        }

        if (entries.isEmpty()) {
            lineChart.clear()
            return
        }

        val dataSet = LineDataSet(entries, "支出趨勢")
        dataSet.color = Color.parseColor("#00695C") // 線條顏色 (墨綠)
        dataSet.setCircleColor(Color.parseColor("#FFB300")) // 圓點顏色 (金黃)
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setDrawValues(false) // 不要在點上顯示數字，太擠了
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER // 曲線平滑化
        dataSet.setDrawFilled(true) // 開啟填充
        dataSet.fillColor = Color.parseColor("#B2DFDB") // 填充淺綠色

        // 設定 X 軸文字格式 (將索引 0,1,2 轉回日期字串)
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        lineChart.xAxis.labelCount = labels.size.coerceAtMost(5) // 最多顯示 5 個標籤避免重疊

        val data = LineData(dataSet)
        lineChart.data = data
        lineChart.animateX(1000) // X軸動畫
        lineChart.invalidate() // 刷新
    }
}