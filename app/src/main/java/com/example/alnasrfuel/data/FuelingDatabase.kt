package com.example.alnasrfuel.data
import com.example.alnasrfuel.data.StockRecord


import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FuelingRecord::class, StockRecord::class], version = 1, exportSchema = false)
abstract class FuelingDatabase : RoomDatabase() {

    abstract fun fuelingDao(): FuelingDao

    companion object {
        @Volatile
        private var INSTANCE: FuelingDatabase? = null

        fun getDatabase(context: Context): FuelingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FuelingDatabase::class.java,
                    "fueling_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
