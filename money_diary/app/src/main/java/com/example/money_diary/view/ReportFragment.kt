package com.example.money_diary.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.money_diary.R
import com.example.money_diary.viewmodel.MainViewModel
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.snackbar.Snackbar

class ReportFragment : Fragment() {

    private lateinit var viewModel: MainViewModel
    private lateinit var tvTotalExpense: TextView
    private lateinit var tvTotalCount: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var toggleGroup: MaterialButtonToggleGroup

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_report, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvTotalExpense = view.findViewById(R.id.tvTotalExpense)
        tvTotalCount = view.findViewById(R.id.tvTotalCount)
        recyclerView = view.findViewById(R.id.recyclerView)
        toggleGroup = view.findViewById(R.id.toggleGroupDate)

        val adapter = ExpenseAdapter()
        recyclerView.adapter = adapter
        recyclerView.layoutManager = LinearLayoutManager(context)

        viewModel = ViewModelProvider(requireActivity())[MainViewModel::class.java]

        // 1. 觀察「篩選後」的列表數據
        viewModel.filteredRecords.observe(viewLifecycleOwner) { records ->
            adapter.submitList(records)

            // 更新總結卡片 (只算支出)
            val totalMoney = records.filter { it.type == 0 }.sumOf { it.amount }
            val count = records.size

            tvTotalExpense.text = "$ $totalMoney"
            tvTotalCount.text = "$count 筆"
        }

        // 2. 設定切換監聽
        toggleGroup.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                when (checkedId) {
                    R.id.btnWeek -> viewModel.loadRecordsByMode(MainViewModel.TimeMode.WEEK)
                    R.id.btnMonth -> viewModel.loadRecordsByMode(MainViewModel.TimeMode.MONTH)
                    R.id.btnYear -> viewModel.loadRecordsByMode(MainViewModel.TimeMode.YEAR)
                }
            }
        }

        // 3. 搜尋功能監聽
        val searchView = view.findViewById<androidx.appcompat.widget.SearchView>(R.id.searchView)
        searchView.setOnQueryTextListener(object : androidx.appcompat.widget.SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = false
            override fun onQueryTextChange(newText: String?): Boolean {
                if (newText != null && newText.isNotEmpty()) {
                    searchDatabase(newText, adapter)
                } else {
                    // 搜尋清空時，載入當前選中的時間區間
                    val checkedId = toggleGroup.checkedButtonId
                    val mode = when(checkedId) {
                        R.id.btnWeek -> MainViewModel.TimeMode.WEEK
                        R.id.btnYear -> MainViewModel.TimeMode.YEAR
                        else -> MainViewModel.TimeMode.MONTH
                    }
                    viewModel.loadRecordsByMode(mode)
                }
                return true
            }
        })

        // 4. 左滑刪除
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            override fun onMove(r: RecyclerView, v: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val recordToDelete = adapter.currentList[position]

                viewModel.deleteRecord(recordToDelete)

                Snackbar.make(view, "已刪除一筆紀錄", Snackbar.LENGTH_LONG)
                    .setAction("復原") {
                        viewModel.addRecord(
                            recordToDelete.amount.toString(),
                            recordToDelete.category,
                            recordToDelete.location,
                            recordToDelete.type
                        )
                    }.show()
            }
        }
        ItemTouchHelper(itemTouchHelperCallback).attachToRecyclerView(recyclerView)

        // 5. 預設載入本月
        toggleGroup.check(R.id.btnMonth)
    }

    private fun searchDatabase(query: String, adapter: ExpenseAdapter) {
        val searchQuery = "%$query%"
        viewModel.searchDatabase(searchQuery).observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
        }
    }
}