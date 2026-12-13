package com.example.data.local

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Room type converters storing [LocalDate] as timezone-independent UTC epoch days.
 * Epoch day integers allow accurate chronological SQL sorting without timezone drift.
 */
class LocalDateConverters {

    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? {
        return value?.let { LocalDate.ofEpochDay(it) }
    }

    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? {
        return date?.toEpochDay()
    }
}
