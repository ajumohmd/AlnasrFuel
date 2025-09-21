package com.example.alnasrfuel.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fueling_records")
data class FuelingRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val vehicleId: String,
    val fuelType: String,
    val litersFueled: Double,
    val odometerReading: Double,
    val destination: String,
    val vehicleType: String,
    val driverName: String,
    val efficiencyKmPerLitre: Double? = null,
    val timestamp: String
)
