package com.example.data.repository

import com.example.data.local.PeriodLogDao
import com.example.data.local.PeriodLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Repository mediating between [PeriodLogDao] and the presentation layer.
 * Enforces date integrity (no invalid inverted ranges, clean overlap handling,
 * and single active ongoing period semantics).
 */
class PeriodRepository(
    private val periodLogDao: PeriodLogDao
) {
    val allPeriods: Flow<List<PeriodLogEntity>> = periodLogDao.observeAllPeriods()

    /**
     * Starts a period on [startDate].
     * Any previously ongoing period starting earlier is gracefully closed using [defaultPeriodLength]
     * (capped before [startDate]) so only one period remains actively ongoing.
     */
    suspend fun startPeriod(
        startDate: LocalDate,
        defaultPeriodLength: Int = 5
    ) {
        val existing = periodLogDao.getAllPeriods()

        // If a period already covers startDate, nothing duplicate needs to be inserted.
        val covering = existing.firstOrNull { period ->
            val effectiveEnd = period.endDate ?: startDate
            !startDate.isBefore(period.startDate) && !startDate.isAfter(effectiveEnd)
        }
        if (covering != null) {
            return
        }

        // Close any older ongoing period before starting a new one.
        existing.filter { it.endDate == null && it.startDate.isBefore(startDate) }.forEach { ongoing ->
            val suggestedEnd = ongoing.startDate.plusDays((defaultPeriodLength - 1).coerceAtLeast(0).toLong())
            val boundedEnd = if (suggestedEnd.isBefore(startDate)) suggestedEnd else startDate.minusDays(1)
            val safeEnd = if (boundedEnd.isBefore(ongoing.startDate)) ongoing.startDate else boundedEnd
            periodLogDao.update(ongoing.copy(endDate = safeEnd))
        }

        periodLogDao.insert(
            PeriodLogEntity(
                startDate = startDate,
                endDate = null
            )
        )
    }

    /**
     * Ends the currently ongoing period on [endDate].
     */
    suspend fun endOngoingPeriod(endDate: LocalDate) {
        val existing = periodLogDao.getAllPeriods()
        val ongoing = existing.lastOrNull { it.endDate == null } ?: return
        val safeEnd = if (endDate.isBefore(ongoing.startDate)) ongoing.startDate else endDate
        periodLogDao.update(ongoing.copy(endDate = safeEnd))
    }

    /**
     * Inserts or updates a period entry while merging any overlapping periods to keep
     * cycle calculations clean and conflict-free.
     */
    suspend fun savePeriod(
        periodId: Long?,
        startDate: LocalDate,
        endDate: LocalDate?,
        notes: String = "",
        today: LocalDate = LocalDate.now()
    ) {
        val normalizedEnd = endDate?.let { if (it.isBefore(startDate)) startDate else it }
        val existing = periodLogDao.getAllPeriods().filter { it.id != periodId }

        // If saving as ongoing, close any other older ongoing periods cleanly.
        if (normalizedEnd == null) {
            existing.filter { it.endDate == null }.forEach { other ->
                val closeDate = minOf(
                    other.startDate.plusDays(4),
                    if (startDate.isAfter(other.startDate)) startDate.minusDays(1) else other.startDate
                )
                periodLogDao.update(other.copy(endDate = closeDate))
            }
        }

        // Check for overlapping periods and merge them into a single clean interval.
        val refreshed = periodLogDao.getAllPeriods().filter { it.id != periodId }
        val newEffectiveEnd = normalizedEnd ?: maxOf(startDate, today)

        var mergedStart = startDate
        var mergedEnd: LocalDate? = normalizedEnd
        val mergedNotes = mutableListOf<String>()
        if (notes.isNotBlank()) mergedNotes.add(notes.trim())

        val overlappingIds = mutableListOf<Long>()
        for (other in refreshed) {
            val otherEffectiveEnd = other.endDate ?: maxOf(other.startDate, today)
            val overlaps = !mergedStart.isAfter(otherEffectiveEnd) && !newEffectiveEnd.isBefore(other.startDate)
            if (overlaps) {
                overlappingIds.add(other.id)
                if (other.startDate.isBefore(mergedStart)) {
                    mergedStart = other.startDate
                }
                mergedEnd = when {
                    mergedEnd == null || other.endDate == null -> null
                    other.endDate.isAfter(mergedEnd) -> other.endDate
                    else -> mergedEnd
                }
                if (other.notes.isNotBlank() && other.notes.trim() !in mergedNotes) {
                    mergedNotes.add(other.notes.trim())
                }
            }
        }

        overlappingIds.forEach { id -> periodLogDao.deleteById(id) }

        val finalEntity = PeriodLogEntity(
            id = periodId ?: 0L,
            startDate = mergedStart,
            endDate = mergedEnd,
            notes = mergedNotes.joinToString(" • ")
        )

        if (periodId != null && periodId != 0L) {
            periodLogDao.update(finalEntity)
        } else {
            periodLogDao.insert(finalEntity)
        }
    }

    suspend fun deletePeriod(periodId: Long) {
        periodLogDao.deleteById(periodId)
    }

    suspend fun clearAllPeriods() {
        periodLogDao.deleteAll()
    }

    /**
     * Returns all locally logged periods sorted chronologically for JSON backup export.
     */
    suspend fun exportAllPeriods(): List<PeriodLogEntity> {
        return periodLogDao.getAllPeriods()
    }

    /**
     * Restores periods from an imported backup either by replacing all existing records
     * or safely merging them with existing local logs.
     */
    suspend fun restorePeriods(
        imported: List<PeriodLogEntity>,
        replaceExisting: Boolean,
        today: LocalDate = LocalDate.now()
    ): Int {
        if (replaceExisting) {
            periodLogDao.deleteAll()
        }
        val sorted = imported.sortedBy { it.startDate }
        for (entry in sorted) {
            savePeriod(
                periodId = null,
                startDate = entry.startDate,
                endDate = entry.endDate,
                notes = entry.notes,
                today = today
            )
        }
        return sorted.size
    }
}
