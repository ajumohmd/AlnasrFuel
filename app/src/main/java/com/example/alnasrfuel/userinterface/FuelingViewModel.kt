package com.example.alnasrfuel.userinterface

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import com.example.alnasrfuel.data.DateUtils
import com.example.alnasrfuel.data.FuelingDatabase
import com.example.alnasrfuel.data.FuelingRecord
import com.example.alnasrfuel.data.StockRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class FuelingRecordWithStock(
    val fuelingRecord: FuelingRecord,
    val stockRecord: StockRecord?
)

class FuelingViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = FuelingDatabase.getDatabase(application).fuelingDao()

    /**
     * Get fueling + stock records between two dates (millis).
     */
    fun getFuelingRecordsWithStock(startMillis: Long, endMillis: Long): LiveData<List<FuelingRecordWithStock>> {
        val fuelingFlow: Flow<List<FuelingRecord>> =
            dao.getFuelingRecordsBetweenDates(startMillis, endMillis)

        val stockFlow: Flow<List<StockRecord>> =
            dao.getStockRecordsBetween(startMillis, endMillis)

        return combine(fuelingFlow, stockFlow) { fuelingRecords: List<FuelingRecord>, stockRecords: List<StockRecord> ->
            fuelingRecords.map { fr ->
                // match stock for the same day
                val stock = stockRecords.find { stock ->
                    stock.date in DateUtils.startOfDayMillis()..DateUtils.endOfDayMillis()
                }
                FuelingRecordWithStock(fr, stock)
            }
        }.asLiveData()
    }

    /**
     * Shortcut: Get today's records only.
     */
    fun getTodayRecords(): LiveData<List<FuelingRecordWithStock>> {
        val todayStart = DateUtils.startOfDayMillis()
        val todayEnd = DateUtils.endOfDayMillis()
        return getFuelingRecordsWithStock(todayStart, todayEnd)
    }
}
