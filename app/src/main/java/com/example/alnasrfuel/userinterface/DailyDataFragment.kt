package com.example.alnasrfuel.userinterface

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.alnasrfuel.R
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class DailyDataFragment : Fragment() {

    private lateinit var viewModel: FuelingViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.data_fragment, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity()).get(FuelingViewModel::class.java)

        setupButtons(view)
        showTodayData()
    }

    private fun setupButtons(view: View) {
        view.findViewById<Button>(R.id.btn_today).setOnClickListener { showTodayData() }
        view.findViewById<Button>(R.id.btn_thisweek).setOnClickListener { showThisWeekData() }
        view.findViewById<Button>(R.id.btn_lastweek).setOnClickListener { showLastWeekData() }
        view.findViewById<Button>(R.id.btn_thismonth).setOnClickListener { showThisMonthData() }
        view.findViewById<Button>(R.id.btn_lastmonth).setOnClickListener { showLastMonthData() }
    }

    private fun showTodayData() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        showRangeData(today, today)
    }

    private fun showThisWeekData() {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val start = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        val end = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        showRangeData(start, end)
    }

    private fun showLastWeekData() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.WEEK_OF_YEAR, -1)
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        val start = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        cal.add(Calendar.DAY_OF_WEEK, 6)
        val end = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        showRangeData(start, end)
    }

    private fun showThisMonthData() {
        val start = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()) + "-01"
        val end = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        showRangeData(start, end)
    }

    private fun showLastMonthData() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1)
        val start = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time) + "-01"
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val end = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
        showRangeData(start, end)
    }

    private fun showRangeData(startDate: String, endDate: String) {
        val tableLayout: TableLayout = requireView().findViewById(R.id.table_layout)

        // Clear previous rows except header
        if (tableLayout.childCount > 1) {
            tableLayout.removeViews(1, tableLayout.childCount - 1)
        }

        // Convert "yyyy-MM-dd" string → millis
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val startMillis = sdf.parse(startDate)?.time ?: 0L
        val endMillis = (sdf.parse(endDate)?.time ?: 0L) + (24 * 60 * 60 * 1000 - 1) // end of day

        // Now call ViewModel with millis
        viewModel.getFuelingRecordsWithStock(startMillis, endMillis)
            .observe(viewLifecycleOwner) { records ->
                lifecycleScope.launch {
                    if (records.isNotEmpty()) {
                        // Opening stock row
                        val openingRow = TableRow(requireContext())
                        openingRow.addView(createTextView("Opening Stock"))
                        openingRow.addView(
                            createTextView(
                                records.first().stockRecord?.openingStockLiters?.toString() ?: "-"
                            )
                        )
                        tableLayout.addView(openingRow)
                    }

                    // Fueling rows
                    records.forEachIndexed { index, record ->
                        val row = TableRow(requireContext())
                        row.setPadding(4, 4, 4, 4)
                        if (index % 2 == 0) row.setBackgroundColor(0xFFEFEFEF.toInt()) // alternate row color

                        row.addView(createTextView((index + 1).toString()))
                        row.addView(createTextView(record.fuelingRecord.fuelType))
                        row.addView(createTextView(record.fuelingRecord.litersFueled.toString()))
                        row.addView(createTextView(record.fuelingRecord.vehicleId))
                        row.addView(createTextView(record.fuelingRecord.driverName))
                        row.addView(createTextView(record.fuelingRecord.vehicleType))
                        row.addView(createTextView(record.fuelingRecord.destination))
                        row.addView(createTextView(record.fuelingRecord.odometerReading.toString()))
                        row.addView(createTextView(record.stockRecord?.openingStockLiters?.toString() ?: "-"))
                        row.addView(createTextView(record.stockRecord?.closingStockLiters?.toString() ?: "-"))

                        tableLayout.addView(row)
                    }
                }
            }
    }



    private fun createTextView(text: String): TextView {
        val tv = TextView(requireContext())
        tv.text = text
        tv.setPadding(8, 4, 8, 4)
        tv.textSize = 14f
        tv.setTextColor(android.graphics.Color.BLACK)
        return tv
    }
}

