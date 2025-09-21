package com.example.alnasrfuel.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFuelingRecord(record: FuelingRecord)

    @Query("SELECT * FROM fueling_records ORDER BY timestamp ASC")
    fun getAllFuelingRecords(): Flow<List<FuelingRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockRecord(record: StockRecord)

    @Query("SELECT * FROM stock_records WHERE date = :date")
    suspend fun getStockRecord(date: Long): StockRecord?

    @Query("SELECT * FROM stock_records ORDER BY date DESC")
    fun getAllStockRecords(): Flow<List<StockRecord>>


    // Fueling records

    @Query("SELECT * FROM fueling_records WHERE timestamp BETWEEN :dayStart AND :dayEnd ORDER BY timestamp ASC")
    fun getFuelingRecordsByDate(dayStart: Long, dayEnd: Long): Flow<List<FuelingRecord>>

    @Query("SELECT * FROM fueling_records WHERE timestamp BETWEEN :startMillis AND :endMillis ORDER BY timestamp ASC")
    fun getFuelingRecordsBetweenDates(startMillis: Long, endMillis: Long): Flow<List<FuelingRecord>>


    @Query("SELECT * FROM fueling_records WHERE timestamp BETWEEN :monthStart AND :monthEnd ORDER BY timestamp ASC")
    fun getFuelingRecordsByMonth(monthStart: Long, monthEnd: Long): Flow<List<FuelingRecord>>




    @Query("SELECT * FROM stock_records WHERE date BETWEEN :start AND :end")
    fun getStockRecordsBetween(start: Long, end: Long): Flow<List<StockRecord>>




}
