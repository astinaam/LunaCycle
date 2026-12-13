package com.example.domain

import com.example.data.local.PeriodLogEntity
import java.time.LocalDate

/**
 * Biological phase of a menstrual cycle day.
 */
enum class CyclePhase {
    MENSTRUAL,
    FOLLICULAR,
    FERTILE_WINDOW,
    OVULATION,
    EARLY_LUTEAL,
    LATE_LUTEAL
}

/**
 * Estimated conception / pregnancy risk classification for a given cycle day.
 */
enum class PregnancyRiskLevel {
    LOWEST,
    LOW,
    MODERATE,
    HIGH,
    VERY_HIGH
}

/**
 * Visual indicator style rendered for each day cell in the monthly calendar.
 */
enum class CalendarDayIndicator {
    LOGGED_PERIOD,
    PREDICTED_PERIOD,
    OVULATION,
    FERTILE_WINDOW,
    LOWER_RISK,
    STANDARD
}

/**
 * Rolling statistical summary calculated from the user's local period history.
 */
data class CycleStats(
    val averageCycleLength: Int = CycleCalculationEngine.DEFAULT_CYCLE_LENGTH,
    val averagePeriodLength: Int = CycleCalculationEngine.DEFAULT_PERIOD_LENGTH,
    val completedCyclesCount: Int = 0,
    val totalPeriodsLogged: Int = 0,
    val isUsingDefaults: Boolean = true,
    val shortestCycleLength: Int? = null,
    val longestCycleLength: Int? = null
)

/**
 * Historical summary row for each logged period, pairing duration with resulting cycle length.
 */
data class CycleHistoryEntry(
    val period: PeriodLogEntity,
    val periodLengthDays: Int,
    val cycleLengthDays: Int?,
    val isOngoing: Boolean
)

/**
 * Complete cycle insight, phase, risk level, and prediction countdown for a single calendar date.
 */
data class DayCycleInfo(
    val date: LocalDate,
    val cycleDay: Int?,
    val expectedCycleLength: Int,
    val phase: CyclePhase?,
    val riskLevel: PregnancyRiskLevel?,
    val biologicalExplanation: String,
    val indicator: CalendarDayIndicator,
    val isLoggedPeriod: Boolean,
    val isPredictedPeriod: Boolean,
    val loggedPeriodId: Long?,
    val daysUntilNextPeriod: Int?,
    val nextPredictedPeriodStart: LocalDate?,
    val daysUntilNextFertileWindow: Int?,
    val nextFertileWindowStart: LocalDate?,
    val isWithinFertileWindow: Boolean,
    val isEstimatedOvulation: Boolean
)
