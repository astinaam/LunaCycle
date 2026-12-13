package com.example.domain

import com.example.data.local.PeriodLogEntity
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Pure, deterministic menstrual cycle prediction and pregnancy risk-assessment engine.
 *
 * Prediction methodology:
 * - New users default to a 28-day cycle and 5-day period.
 * - Rolling averages (up to the 6 most recent valid intervals) automatically refine both
 *   cycle length and period length as more logs accumulate.
 * - Estimated ovulation occurs at `Cycle Length - 14` days (1-indexed cycle day).
 * - The fertile window spans 5 days before ovulation (accounting for up to 5-day sperm survival)
 *   through 1 day after ovulation (accounting for the ~24-hour egg lifespan).
 * - Late luteal days (starting 4 days post-ovulation through cycle end) represent the
 *   lowest-risk window prior to the next expected period.
 */
class CycleCalculationEngine {

    companion object {
        const val DEFAULT_CYCLE_LENGTH = 28
        const val DEFAULT_PERIOD_LENGTH = 5
        const val LUTEAL_OFFSET_DAYS = 14
        const val FERTILE_DAYS_BEFORE_OVULATION = 5
        const val FERTILE_DAYS_AFTER_OVULATION = 1
        const val EARLY_LUTEAL_BUFFER_DAYS = 2
        const val ROLLING_WINDOW_SIZE = 6

        const val MIN_VALID_CYCLE_DAYS = 15
        const val MAX_VALID_CYCLE_DAYS = 60
        const val MIN_VALID_PERIOD_DAYS = 1
        const val MAX_VALID_PERIOD_DAYS = 14
    }

    /**
     * Computes rolling average cycle and period lengths from logged periods.
     */
    fun calculateStats(periods: List<PeriodLogEntity>): CycleStats {
        if (periods.isEmpty()) {
            return CycleStats()
        }

        val sorted = periods.sortedBy { it.startDate }

        val validPeriodLengths = sorted
            .mapNotNull { period ->
                period.endDate?.let { end ->
                    (ChronoUnit.DAYS.between(period.startDate, end).toInt() + 1)
                }
            }
            .filter { it in MIN_VALID_PERIOD_DAYS..MAX_VALID_PERIOD_DAYS }

        val rollingPeriodLengths = validPeriodLengths.takeLast(ROLLING_WINDOW_SIZE)
        val avgPeriodLength = if (rollingPeriodLengths.isNotEmpty()) {
            rollingPeriodLengths.average().roundToInt()
                .coerceIn(MIN_VALID_PERIOD_DAYS, MAX_VALID_PERIOD_DAYS)
        } else {
            DEFAULT_PERIOD_LENGTH
        }

        val validCycleLengths = mutableListOf<Int>()
        for (i in 0 until sorted.size - 1) {
            val interval = ChronoUnit.DAYS.between(sorted[i].startDate, sorted[i + 1].startDate).toInt()
            if (interval in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS) {
                validCycleLengths.add(interval)
            }
        }

        val rollingCycleLengths = validCycleLengths.takeLast(ROLLING_WINDOW_SIZE)
        val avgCycleLength = if (rollingCycleLengths.isNotEmpty()) {
            rollingCycleLengths.average().roundToInt()
                .coerceIn(MIN_VALID_CYCLE_DAYS, MAX_VALID_CYCLE_DAYS)
        } else {
            DEFAULT_CYCLE_LENGTH
        }

        return CycleStats(
            averageCycleLength = avgCycleLength,
            averagePeriodLength = avgPeriodLength,
            completedCyclesCount = validCycleLengths.size,
            totalPeriodsLogged = sorted.size,
            isUsingDefaults = validCycleLengths.isEmpty() && validPeriodLengths.isEmpty(),
            shortestCycleLength = validCycleLengths.minOrNull(),
            longestCycleLength = validCycleLengths.maxOrNull()
        )
    }

    /**
     * Builds reverse-chronological history entries for display on the History screen.
     */
    fun buildHistoryEntries(
        periods: List<PeriodLogEntity>,
        today: LocalDate = LocalDate.now()
    ): List<CycleHistoryEntry> {
        val sorted = periods.sortedBy { it.startDate }
        return sorted.mapIndexed { index, period ->
            val effectiveEnd = period.endDate ?: maxOf(period.startDate, today)
            val periodDays = (ChronoUnit.DAYS.between(period.startDate, effectiveEnd).toInt() + 1)
                .coerceAtLeast(1)

            val cycleDays = if (index < sorted.lastIndex) {
                val interval = ChronoUnit.DAYS.between(period.startDate, sorted[index + 1].startDate).toInt()
                interval.takeIf { it in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS }
            } else {
                null
            }

            CycleHistoryEntry(
                period = period,
                periodLengthDays = periodDays,
                cycleLengthDays = cycleDays,
                isOngoing = period.endDate == null
            )
        }.reversed()
    }

    /**
     * Computes [DayCycleInfo] for every date in the given [yearMonth].
     */
    fun evaluateMonth(
        yearMonth: YearMonth,
        periods: List<PeriodLogEntity>,
        today: LocalDate = LocalDate.now()
    ): Map<LocalDate, DayCycleInfo> {
        val sorted = periods.sortedBy { it.startDate }
        val stats = calculateStats(sorted)
        val result = LinkedHashMap<LocalDate, DayCycleInfo>(yearMonth.lengthOfMonth())
        for (day in 1..yearMonth.lengthOfMonth()) {
            val date = yearMonth.atDay(day)
            result[date] = evaluateDate(date = date, sortedPeriods = sorted, stats = stats, today = today)
        }
        return result
    }

    /**
     * Evaluates cycle day, biological phase, pregnancy risk, and key countdowns for a single [date].
     */
    fun evaluateDate(
        date: LocalDate,
        periods: List<PeriodLogEntity>,
        today: LocalDate = LocalDate.now()
    ): DayCycleInfo {
        val sorted = periods.sortedBy { it.startDate }
        val stats = calculateStats(sorted)
        return evaluateDate(date = date, sortedPeriods = sorted, stats = stats, today = today)
    }

    /**
     * Returns the currently ongoing period if one exists.
     */
    fun findOngoingPeriod(periods: List<PeriodLogEntity>): PeriodLogEntity? {
        return periods.sortedBy { it.startDate }.lastOrNull { it.endDate == null }
    }

    /**
     * Finds any logged period whose date interval covers [date].
     */
    fun findLoggedPeriodContaining(
        date: LocalDate,
        periods: List<PeriodLogEntity>,
        today: LocalDate = LocalDate.now()
    ): PeriodLogEntity? {
        return periods.firstOrNull { period ->
            val effectiveEnd = period.endDate ?: maxOf(period.startDate, today)
            !date.isBefore(period.startDate) && !date.isAfter(effectiveEnd)
        }
    }

    private fun evaluateDate(
        date: LocalDate,
        sortedPeriods: List<PeriodLogEntity>,
        stats: CycleStats,
        today: LocalDate
    ): DayCycleInfo {
        if (sortedPeriods.isEmpty()) {
            return DayCycleInfo(
                date = date,
                cycleDay = null,
                expectedCycleLength = stats.averageCycleLength,
                phase = null,
                riskLevel = null,
                biologicalExplanation = "",
                indicator = CalendarDayIndicator.STANDARD,
                isLoggedPeriod = false,
                isPredictedPeriod = false,
                loggedPeriodId = null,
                daysUntilNextPeriod = null,
                nextPredictedPeriodStart = null,
                daysUntilNextFertileWindow = null,
                nextFertileWindowStart = null,
                isWithinFertileWindow = false,
                isEstimatedOvulation = false
            )
        }

        val firstPeriod = sortedPeriods.first()
        if (date.isBefore(firstPeriod.startDate)) {
            val daysUntilFirst = ChronoUnit.DAYS.between(date, firstPeriod.startDate).toInt()
            return DayCycleInfo(
                date = date,
                cycleDay = null,
                expectedCycleLength = stats.averageCycleLength,
                phase = null,
                riskLevel = null,
                biologicalExplanation = "This date is earlier than your first logged period. Tap to add an earlier period if you have historical dates.",
                indicator = CalendarDayIndicator.STANDARD,
                isLoggedPeriod = false,
                isPredictedPeriod = false,
                loggedPeriodId = null,
                daysUntilNextPeriod = daysUntilFirst,
                nextPredictedPeriodStart = firstPeriod.startDate,
                daysUntilNextFertileWindow = null,
                nextFertileWindowStart = null,
                isWithinFertileWindow = false,
                isEstimatedOvulation = false
            )
        }

        // Check whether this date belongs to a logged period entry.
        val matchingLoggedPeriod = findLoggedPeriodContaining(date, sortedPeriods, today)
        val isLoggedPeriod = matchingLoggedPeriod != null

        // Determine the governing cycle window (historical, current, or projected future).
        val lastPeriod = sortedPeriods.last()
        val cycleContext = resolveCycleContext(
            date = date,
            sortedPeriods = sortedPeriods,
            lastPeriod = lastPeriod,
            stats = stats,
            today = today
        )

        val cycleDay = cycleContext.cycleDay
        val cycleLength = cycleContext.cycleLength
        val isPredictedPeriod = !isLoggedPeriod && cycleContext.isPredictedPeriod

        // Unlogged multi-month gap between historical entries: show clean neutral state.
        if (cycleDay == null) {
            val nextStart = cycleContext.nextPeriodStart
            return DayCycleInfo(
                date = date,
                cycleDay = null,
                expectedCycleLength = stats.averageCycleLength,
                phase = null,
                riskLevel = null,
                biologicalExplanation = "No cycle data was logged during this gap. Tap to log a past period if needed.",
                indicator = CalendarDayIndicator.STANDARD,
                isLoggedPeriod = false,
                isPredictedPeriod = false,
                loggedPeriodId = null,
                daysUntilNextPeriod = nextStart?.let { ChronoUnit.DAYS.between(date, it).toInt() },
                nextPredictedPeriodStart = nextStart,
                daysUntilNextFertileWindow = null,
                nextFertileWindowStart = null,
                isWithinFertileWindow = false,
                isEstimatedOvulation = false
            )
        }

        // Core ovulation and fertile window boundaries (1-indexed cycle days).
        val ovulationDay = (cycleLength - LUTEAL_OFFSET_DAYS).coerceAtLeast(1)
        val fertileStartDay = (ovulationDay - FERTILE_DAYS_BEFORE_OVULATION).coerceAtLeast(1)
        val fertileEndDay = (ovulationDay + FERTILE_DAYS_AFTER_OVULATION).coerceAtMost(cycleLength)
        val lateLutealStartDay = (ovulationDay + FERTILE_DAYS_AFTER_OVULATION + EARLY_LUTEAL_BUFFER_DAYS + 1)
            .coerceAtMost(cycleLength + 1)

        val isEstimatedOvulation = cycleDay == ovulationDay
        val isWithinFertileWindow = cycleDay in fertileStartDay..fertileEndDay
        val isEarlyLuteal = cycleDay in (fertileEndDay + 1) until lateLutealStartDay
        val isLateLuteal = cycleDay >= lateLutealStartDay && !isLoggedPeriod && !isPredictedPeriod

        // Determine phase, pregnancy risk level, and concise 1-sentence biological explanation.
        val (phase, riskLevel, explanation) = classifyPhaseAndRisk(
            cycleDay = cycleDay,
            ovulationDay = ovulationDay,
            fertileStartDay = fertileStartDay,
            fertileEndDay = fertileEndDay,
            lateLutealStartDay = lateLutealStartDay,
            isLoggedPeriod = isLoggedPeriod,
            isPredictedPeriod = isPredictedPeriod
        )

        // Determine primary calendar indicator color/style.
        val indicator = when {
            isLoggedPeriod -> CalendarDayIndicator.LOGGED_PERIOD
            isPredictedPeriod -> CalendarDayIndicator.PREDICTED_PERIOD
            isEstimatedOvulation -> CalendarDayIndicator.OVULATION
            isWithinFertileWindow -> CalendarDayIndicator.FERTILE_WINDOW
            isLateLuteal -> CalendarDayIndicator.LOWER_RISK
            else -> CalendarDayIndicator.STANDARD
        }

        // Calculate countdown to next predicted period start.
        val nextPeriodStart = cycleContext.nextPeriodStart
        val daysUntilNextPeriod = nextPeriodStart?.let {
            ChronoUnit.DAYS.between(date, it).toInt().coerceAtLeast(0)
        }

        // Calculate countdown to current or upcoming fertile window start.
        val currentCycleFertileStart = cycleContext.cycleStart.plusDays((fertileStartDay - 1).toLong())
        val (nextFertileStart, daysUntilFertile) = when {
            isWithinFertileWindow -> currentCycleFertileStart to 0
            date.isBefore(currentCycleFertileStart) -> {
                currentCycleFertileStart to ChronoUnit.DAYS.between(date, currentCycleFertileStart).toInt()
            }
            nextPeriodStart != null -> {
                val nextOvulationDay = (stats.averageCycleLength - LUTEAL_OFFSET_DAYS).coerceAtLeast(1)
                val nextFertileDayOffset = (nextOvulationDay - FERTILE_DAYS_BEFORE_OVULATION).coerceAtLeast(1) - 1
                val upcomingFertileStart = nextPeriodStart.plusDays(nextFertileDayOffset.toLong())
                upcomingFertileStart to ChronoUnit.DAYS.between(date, upcomingFertileStart).toInt()
            }
            else -> null to null
        }

        return DayCycleInfo(
            date = date,
            cycleDay = cycleDay,
            expectedCycleLength = cycleLength,
            phase = phase,
            riskLevel = riskLevel,
            biologicalExplanation = explanation,
            indicator = indicator,
            isLoggedPeriod = isLoggedPeriod,
            isPredictedPeriod = isPredictedPeriod,
            loggedPeriodId = matchingLoggedPeriod?.id,
            daysUntilNextPeriod = daysUntilNextPeriod,
            nextPredictedPeriodStart = nextPeriodStart,
            daysUntilNextFertileWindow = daysUntilFertile,
            nextFertileWindowStart = nextFertileStart,
            isWithinFertileWindow = isWithinFertileWindow,
            isEstimatedOvulation = isEstimatedOvulation
        )
    }

    private data class CycleContext(
        val cycleStart: LocalDate,
        val cycleDay: Int?,
        val cycleLength: Int,
        val isPredictedPeriod: Boolean,
        val nextPeriodStart: LocalDate?
    )

    private fun resolveCycleContext(
        date: LocalDate,
        sortedPeriods: List<PeriodLogEntity>,
        lastPeriod: PeriodLogEntity,
        stats: CycleStats,
        today: LocalDate
    ): CycleContext {
        // 1. Check historical cycles (between consecutive logged period starts).
        for (i in 0 until sortedPeriods.lastIndex) {
            val current = sortedPeriods[i]
            val next = sortedPeriods[i + 1]
            if (!date.isBefore(current.startDate) && date.isBefore(next.startDate)) {
                val actualSpan = ChronoUnit.DAYS.between(current.startDate, next.startDate).toInt()
                val offset = ChronoUnit.DAYS.between(current.startDate, date).toInt()
                return if (actualSpan in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS) {
                    CycleContext(
                        cycleStart = current.startDate,
                        cycleDay = offset + 1,
                        cycleLength = actualSpan,
                        isPredictedPeriod = false,
                        nextPeriodStart = next.startDate
                    )
                } else {
                    // Large unlogged gap (>60 days): only model the initial average cycle length.
                    if (offset < stats.averageCycleLength) {
                        CycleContext(
                            cycleStart = current.startDate,
                            cycleDay = offset + 1,
                            cycleLength = stats.averageCycleLength,
                            isPredictedPeriod = false,
                            nextPeriodStart = next.startDate
                        )
                    } else {
                        CycleContext(
                            cycleStart = current.startDate,
                            cycleDay = null,
                            cycleLength = stats.averageCycleLength,
                            isPredictedPeriod = false,
                            nextPeriodStart = next.startDate
                        )
                    }
                }
            }
        }

        // 2. Current or projected future cycles starting from the most recent logged period.
        val avgCycle = stats.averageCycleLength
        val avgPeriod = stats.averagePeriodLength
        val daysSinceLastStart = ChronoUnit.DAYS.between(lastPeriod.startDate, date).toInt()
        val cycleIndex = daysSinceLastStart / avgCycle
        val dayOffsetInCycle = daysSinceLastStart % avgCycle
        val cycleStart = lastPeriod.startDate.plusDays(cycleIndex.toLong() * avgCycle)
        val nextCycleStart = cycleStart.plusDays(avgCycle.toLong())

        val isPredictedPeriod = when {
            cycleIndex == 0 -> {
                // If the latest period is still ongoing, project remaining average period days past today.
                lastPeriod.endDate == null &&
                    date.isAfter(today) &&
                    dayOffsetInCycle < avgPeriod
            }
            else -> dayOffsetInCycle < avgPeriod
        }

        return CycleContext(
            cycleStart = cycleStart,
            cycleDay = dayOffsetInCycle + 1,
            cycleLength = avgCycle,
            isPredictedPeriod = isPredictedPeriod,
            nextPeriodStart = nextCycleStart
        )
    }

    private fun classifyPhaseAndRisk(
        cycleDay: Int,
        ovulationDay: Int,
        fertileStartDay: Int,
        fertileEndDay: Int,
        lateLutealStartDay: Int,
        isLoggedPeriod: Boolean,
        isPredictedPeriod: Boolean
    ): Triple<CyclePhase, PregnancyRiskLevel, String> {
        if (isLoggedPeriod || isPredictedPeriod) {
            return if (cycleDay in fertileStartDay..fertileEndDay) {
                Triple(
                    CyclePhase.MENSTRUAL,
                    PregnancyRiskLevel.MODERATE,
                    "Although menstruation is occurring, shorter cycles can overlap with the 5-day sperm survival window before early ovulation."
                )
            } else {
                Triple(
                    CyclePhase.MENSTRUAL,
                    PregnancyRiskLevel.LOW,
                    "Pregnancy risk is low during your period, though sperm can live up to 5 days if ovulation happens earlier than expected."
                )
            }
        }

        return when {
            cycleDay == ovulationDay -> Triple(
                CyclePhase.OVULATION,
                PregnancyRiskLevel.VERY_HIGH,
                "Estimated ovulation day: the released egg survives up to 24 hours, creating the highest likelihood of fertilization."
            )
            cycleDay == ovulationDay - 1 -> Triple(
                CyclePhase.FERTILE_WINDOW,
                PregnancyRiskLevel.VERY_HIGH,
                "Peak fertile day: sperm can survive up to 5 days and be ready right as the egg is released tomorrow."
            )
            cycleDay in (ovulationDay - 3)..(ovulationDay - 2) -> Triple(
                CyclePhase.FERTILE_WINDOW,
                PregnancyRiskLevel.HIGH,
                "You are 2–3 days before estimated ovulation; because sperm survive up to 5 days, conception likelihood is high."
            )
            cycleDay == fertileEndDay && cycleDay > ovulationDay -> Triple(
                CyclePhase.FERTILE_WINDOW,
                PregnancyRiskLevel.HIGH,
                "An egg can remain viable for up to 24 hours after release, keeping pregnancy risk high through the day after ovulation."
            )
            cycleDay in fertileStartDay..(ovulationDay - 4) -> Triple(
                CyclePhase.FERTILE_WINDOW,
                PregnancyRiskLevel.MODERATE,
                "Early fertile window: sperm can survive up to 5 days in fertile cervical fluid, giving a moderate chance of meeting the upcoming egg."
            )
            cycleDay < fertileStartDay -> {
                if (fertileStartDay - cycleDay == 1) {
                    Triple(
                        CyclePhase.FOLLICULAR,
                        PregnancyRiskLevel.MODERATE,
                        "Just ahead of your fertile window; natural cycle shifts plus 5-day sperm survival make conception moderately possible."
                    )
                } else {
                    Triple(
                        CyclePhase.FOLLICULAR,
                        PregnancyRiskLevel.LOW,
                        "Your body is maturing a follicle before ovulation; risk remains low until approaching the 5-day sperm survival window."
                    )
                }
            }
            cycleDay < lateLutealStartDay -> Triple(
                CyclePhase.EARLY_LUTEAL,
                PregnancyRiskLevel.LOW,
                "Past the 24-hour egg lifespan after estimated ovulation, pregnancy risk drops quickly to low during the early luteal phase."
            )
            else -> Triple(
                CyclePhase.LATE_LUTEAL,
                PregnancyRiskLevel.LOWEST,
                "Ovulation has passed and an unfertilized egg survives only 12–24 hours, making conception probability lowest before your next period."
            )
        }
    }
}
