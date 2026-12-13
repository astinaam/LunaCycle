package com.example

import com.example.data.local.PeriodLogEntity
import com.example.domain.CalendarDayIndicator
import com.example.domain.CycleCalculationEngine
import com.example.domain.CyclePhase
import com.example.domain.PregnancyRiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculationEngineTest {

    private val engine = CycleCalculationEngine()

    @Test
    fun `new user defaults to 28 day cycle and 5 day period`() {
        val stats = engine.calculateStats(emptyList())
        assertEquals(28, stats.averageCycleLength)
        assertEquals(5, stats.averagePeriodLength)
        assertTrue(stats.isUsingDefaults)
        assertEquals(0, stats.totalPeriodsLogged)
    }

    @Test
    fun `rolling average recalculates cycle and period lengths accurately`() {
        val periods = listOf(
            PeriodLogEntity(id = 1, startDate = LocalDate.of(2026, 7, 1), endDate = LocalDate.of(2026, 7, 6)), // 6d
            PeriodLogEntity(id = 2, startDate = LocalDate.of(2026, 7, 31), endDate = LocalDate.of(2026, 8, 5)), // 30d cycle, 6d
            PeriodLogEntity(id = 3, startDate = LocalDate.of(2026, 9, 1), endDate = LocalDate.of(2026, 9, 4)) // 32d cycle, 4d
        )

        val stats = engine.calculateStats(periods)
        assertEquals(31, stats.averageCycleLength) // avg(30, 32) = 31
        assertEquals(5, stats.averagePeriodLength) // avg(6, 6, 4) = 5.33 -> 5
        assertEquals(2, stats.completedCyclesCount)
        assertFalse(stats.isUsingDefaults)
        assertEquals(30, stats.shortestCycleLength)
        assertEquals(32, stats.longestCycleLength)
    }

    @Test
    fun `default 28 day cycle maps ovulation to day 14 and fertile window to days 9 through 15`() {
        val start = LocalDate.of(2026, 11, 1)
        val periods = listOf(
            PeriodLogEntity(id = 1, startDate = start, endDate = start.plusDays(4))
        )
        val today = LocalDate.of(2026, 11, 10)

        // Day 3: Logged Period
        val day3 = engine.evaluateDate(start.plusDays(2), periods, today)
        assertEquals(3, day3.cycleDay)
        assertEquals(CyclePhase.MENSTRUAL, day3.phase)
        assertEquals(PregnancyRiskLevel.LOW, day3.riskLevel)
        assertEquals(CalendarDayIndicator.LOGGED_PERIOD, day3.indicator)

        // Day 9 (ovulation - 5): Fertile Window begins -> Moderate risk
        val day9 = engine.evaluateDate(start.plusDays(8), periods, today)
        assertEquals(9, day9.cycleDay)
        assertEquals(CyclePhase.FERTILE_WINDOW, day9.phase)
        assertEquals(PregnancyRiskLevel.MODERATE, day9.riskLevel)
        assertEquals(CalendarDayIndicator.FERTILE_WINDOW, day9.indicator)
        assertTrue(day9.isWithinFertileWindow)

        // Day 14 (28 - 14): Estimated Ovulation -> Very High risk
        val day14 = engine.evaluateDate(start.plusDays(13), periods, today)
        assertEquals(14, day14.cycleDay)
        assertEquals(CyclePhase.OVULATION, day14.phase)
        assertEquals(PregnancyRiskLevel.VERY_HIGH, day14.riskLevel)
        assertEquals(CalendarDayIndicator.OVULATION, day14.indicator)
        assertTrue(day14.isEstimatedOvulation)

        // Day 15 (ovulation + 1): Still Fertile Window (24h egg lifespan) -> High risk
        val day15 = engine.evaluateDate(start.plusDays(14), periods, today)
        assertEquals(15, day15.cycleDay)
        assertEquals(CyclePhase.FERTILE_WINDOW, day15.phase)
        assertEquals(PregnancyRiskLevel.HIGH, day15.riskLevel)
        assertTrue(day15.isWithinFertileWindow)

        // Day 16: Early Luteal -> Low risk
        val day16 = engine.evaluateDate(start.plusDays(15), periods, today)
        assertEquals(16, day16.cycleDay)
        assertEquals(CyclePhase.EARLY_LUTEAL, day16.phase)
        assertEquals(PregnancyRiskLevel.LOW, day16.riskLevel)

        // Day 22: Late Luteal -> Lowest risk, green/teal lower-risk indicator
        val day22 = engine.evaluateDate(start.plusDays(21), periods, today)
        assertEquals(22, day22.cycleDay)
        assertEquals(CyclePhase.LATE_LUTEAL, day22.phase)
        assertEquals(PregnancyRiskLevel.LOWEST, day22.riskLevel)
        assertEquals(CalendarDayIndicator.LOWER_RISK, day22.indicator)

        // Day 29 (next cycle Day 1): Predicted Period
        val nextDay1 = engine.evaluateDate(start.plusDays(28), periods, today)
        assertEquals(1, nextDay1.cycleDay)
        assertEquals(CyclePhase.MENSTRUAL, nextDay1.phase)
        assertEquals(CalendarDayIndicator.PREDICTED_PERIOD, nextDay1.indicator)
        assertTrue(nextDay1.isPredictedPeriod)
        assertFalse(nextDay1.isLoggedPeriod)
    }

    @Test
    fun `ongoing period marks days through today as logged and remaining default days as predicted`() {
        val start = LocalDate.of(2026, 11, 21)
        val today = LocalDate.of(2026, 11, 23) // Day 3 of ongoing period
        val periods = listOf(PeriodLogEntity(id = 1, startDate = start, endDate = null))

        val day3 = engine.evaluateDate(today, periods, today)
        assertEquals(CalendarDayIndicator.LOGGED_PERIOD, day3.indicator)
        assertTrue(day3.isLoggedPeriod)

        val day4 = engine.evaluateDate(today.plusDays(1), periods, today)
        assertEquals(CalendarDayIndicator.PREDICTED_PERIOD, day4.indicator)
        assertTrue(day4.isPredictedPeriod)

        val day6 = engine.evaluateDate(start.plusDays(5), periods, today)
        assertFalse(day6.isPredictedPeriod)
        assertEquals(CyclePhase.FOLLICULAR, day6.phase)
    }

    @Test
    fun `empty periods returns null cycle day cleanly`() {
        val info = engine.evaluateDate(LocalDate.of(2026, 11, 23), emptyList(), LocalDate.of(2026, 11, 23))
        assertNull(info.cycleDay)
        assertNull(info.phase)
        assertNull(info.riskLevel)
        assertEquals(CalendarDayIndicator.STANDARD, info.indicator)
    }
}
