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
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.android.material.button.MaterialButtonToggleGroup

class StatsFragment : Fragment() {

    private lateinit var viewModel: MainViewModel
    private lateinit var pieChart: PieChart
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

        pieChart = view.findViewById(R.id.pieChart)
        toggleGroup = view.findViewById(R.id.toggleGroupDate)
        tvDateRange = view.findViewById(R.id.tvDateRange)

        setupPieChart()

        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        // 1. 觀察新的篩選後數據
        viewModel.filteredStats.observe(viewLifecycleOwner) { statsMap ->
            updateChartData(statsMap)
        }

        // 2. 設定切換按鈕監聽
        toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnWeek -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.WEEK)
                        tvDateRange.text = "本週支出統計"
                    }
                    R.id.btnMonth -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.MONTH)
                        tvDateRange.text = "本月支出統計"
                    }
                    R.id.btnYear -> {
                        viewModel.loadRecordsByMode(MainViewModel.TimeMode.YEAR)
                        tvDateRange.text = "本年支出統計"
                    }
                }
            }
        }

        // 3. 預設載入本月
        toggleGroup.check(R.id.btnMonth)
    }

    private fun setupPieChart() {
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = false
        pieChart.isDrawHoleEnabled = true
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.holeRadius = 58f
        pieChart.transparentCircleRadius = 61f
        pieChart.setDrawCenterText(true)
        pieChart.centerText = "統計"
        pieChart.setCenterTextSize(16f)
        pieChart.setCenterTextColor(Color.GRAY)
        pieChart.rotationAngle = 0f
        pieChart.isRotationEnabled = true
        pieChart.animateY(1400, com.github.mikephil.charting.animation.Easing.EaseInOutQuad)
        pieChart.setNoDataText("此區間沒有支出紀錄喔！")
        pieChart.setNoDataTextColor(Color.BLACK)
    }

    private fun updateChartData(stats: Map<String, Int>) {
        val entries = ArrayList<PieEntry>()
        var totalAmount = 0

        stats.forEach { (category, amount) ->
            if (amount > 0) {
                entries.add(PieEntry(amount.toFloat(), category))
                totalAmount += amount
            }
        }

        pieChart.centerText = "總支出\n$$totalAmount"
        pieChart.setCenterTextSize(18f)
        pieChart.setCenterTextColor(Color.parseColor("#00695C"))

        val dataSet = PieDataSet(entries, "")
        dataSet.sliceSpace = 3f
        dataSet.selectionShift = 5f

        dataSet.colors = listOf(
            Color.parseColor("#EF5350"), Color.parseColor("#42A5F5"),
            Color.parseColor("#66BB6A"), Color.parseColor("#FFCA28"),
            Color.parseColor("#AB47BC"), Color.parseColor("#8D6E63")
        )

        dataSet.valueLinePart1OffsetPercentage = 80f
        dataSet.valueLinePart1Length = 0.2f
        dataSet.valueLinePart2Length = 0.4f
        dataSet.yValuePosition = PieDataSet.ValuePosition.OUTSIDE_SLICE

        val data = PieData(dataSet)
        data.setValueTextSize(12f)
        data.setValueTextColor(Color.BLACK)
        data.setValueFormatter(PercentFormatter(pieChart))

        pieChart.setUsePercentValues(true)
        pieChart.data = data
        pieChart.highlightValues(null)
        pieChart.invalidate()
    }
}