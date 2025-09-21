package com.example.alnasrfuel.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stock_records")
data class StockRecord(
    @PrimaryKey val date: Long, // milliseconds at start of day


    val openingStockLiters: Double? = null,
    val closingStockLiters: Double? = null,
    val openingImageVerificationPath: String? = null,
    val closingImageVerificationPath: String? = null
)
