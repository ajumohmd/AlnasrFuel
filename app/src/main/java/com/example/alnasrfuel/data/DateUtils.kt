package com.example.alnasrfuel.data

import java.util.Calendar
import java.util.Date

object DateUtils {
    fun startOfDayMillis(date: Date = Date()): Long {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDayMillis(date: Date = Date()): Long {
        val cal = Calendar.getInstance()
        cal.time = date
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun startOfWeekMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        return startOfDayMillis(cal.time)
    }

    fun endOfWeekMillis(): Long {
        val start = Calendar.getInstance()
        start.set(Calendar.DAY_OF_WEEK, start.firstDayOfWeek)
        start.add(Calendar.DAY_OF_WEEK, 6)
        return endOfDayMillis(start.time)
    }

    fun startOfMonthMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return startOfDayMillis(cal.time)
    }

    fun endOfMonthMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        return endOfDayMillis(cal.time)
    }
}
