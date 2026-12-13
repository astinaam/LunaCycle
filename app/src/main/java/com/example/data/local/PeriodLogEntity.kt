package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Represents a single menstrual period logged locally on the device.
 *
 * When [endDate] is null, the period is considered currently ongoing.
 */
@Entity(
    tableName = "period_logs",
    indices = [Index(value = ["start_date"], unique = false)]
)
data class PeriodLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,

    @ColumnInfo(name = "end_date")
    val endDate: LocalDate? = null,

    @ColumnInfo(name = "notes")
    val notes: String = ""
)
