package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupParseResult
import com.example.data.backup.CycleBackupSerializer
import com.example.data.local.PeriodLogEntity
import com.example.data.repository.PeriodRepository
import com.example.domain.CycleCalculationEngine
import com.example.domain.CycleHistoryEntry
import com.example.domain.CycleStats
import com.example.domain.DayCycleInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * Navigation tabs for LunaCycle.
 */
enum class LunaTab {
    CALENDAR,
    HISTORY
}

/**
 * State for the Period Start/End editor modal bottom sheet.
 */
data class PeriodEditorState(
    val editingPeriodId: Long?,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val isOngoing: Boolean,
    val notes: String,
    val isExistingRecord: Boolean
)

/**
 * Parsed backup awaiting user confirmation on whether to merge or replace existing local data.
 */
data class PendingRestoreState(
    val periods: List<PeriodLogEntity>,
    val exportedAt: String?
)

/**
 * Immutable UI state consumed reactively by Jetpack Compose screens.
 */
data class CycleUiState(
    val today: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTab: LunaTab = LunaTab.CALENDAR,
    val monthDayInfos: Map<LocalDate, DayCycleInfo> = emptyMap(),
    val selectedDayInfo: DayCycleInfo? = null,
    val todayInfo: DayCycleInfo? = null,
    val stats: CycleStats = CycleStats(),
    val historyEntries: List<CycleHistoryEntry> = emptyList(),
    val ongoingPeriod: PeriodLogEntity? = null,
    val todayLoggedPeriod: PeriodLogEntity? = null,
    val editorState: PeriodEditorState? = null,
    val isInfoModalVisible: Boolean = false,
    val pendingRestore: PendingRestoreState? = null,
    val statusMessage: String? = null
)

private data class ViewInteractionState(
    val visibleMonth: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedTab: LunaTab = LunaTab.CALENDAR,
    val editorState: PeriodEditorState? = null,
    val isInfoModalVisible: Boolean = false,
    val pendingRestore: PendingRestoreState? = null,
    val statusMessage: String? = null
)

/**
 * ViewModel exposing a single reactive [StateFlow] of [CycleUiState] backed by Room
 * and [CycleCalculationEngine].
 */
class CycleViewModel(
    private val repository: PeriodRepository,
    private val engine: CycleCalculationEngine = CycleCalculationEngine(),
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val interactionState = MutableStateFlow(
        ViewInteractionState(
            visibleMonth = YearMonth.from(todayProvider()),
            selectedDate = todayProvider()
        )
    )

    val uiState: StateFlow<CycleUiState> = combine(
        repository.allPeriods,
        interactionState
    ) { periods, ui ->
        val today = todayProvider()
        val stats = engine.calculateStats(periods)
        val monthInfos = engine.evaluateMonth(ui.visibleMonth, periods, today)
        val selectedInfo = monthInfos[ui.selectedDate]
            ?: engine.evaluateDate(ui.selectedDate, periods, today)
        val todayInfo = monthInfos[today]
            ?: engine.evaluateDate(today, periods, today)
        val historyEntries = engine.buildHistoryEntries(periods, today)
        val ongoingPeriod = engine.findOngoingPeriod(periods)
        val todayLoggedPeriod = engine.findLoggedPeriodContaining(today, periods, today)

        CycleUiState(
            today = today,
            visibleMonth = ui.visibleMonth,
            selectedDate = ui.selectedDate,
            selectedTab = ui.selectedTab,
            monthDayInfos = monthInfos,
            selectedDayInfo = selectedInfo,
            todayInfo = todayInfo,
            stats = stats,
            historyEntries = historyEntries,
            ongoingPeriod = ongoingPeriod,
            todayLoggedPeriod = todayLoggedPeriod,
            editorState = ui.editorState,
            isInfoModalVisible = ui.isInfoModalVisible,
            pendingRestore = ui.pendingRestore,
            statusMessage = ui.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CycleUiState(
            today = todayProvider(),
            visibleMonth = YearMonth.from(todayProvider()),
            selectedDate = todayProvider()
        )
    )

    fun selectTab(tab: LunaTab) {
        interactionState.update { it.copy(selectedTab = tab) }
    }

    fun selectDate(date: LocalDate) {
        interactionState.update {
            it.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date)
            )
        }
    }

    fun showPreviousMonth() {
        interactionState.update { it.copy(visibleMonth = it.visibleMonth.minusMonths(1)) }
    }

    fun showNextMonth() {
        interactionState.update { it.copy(visibleMonth = it.visibleMonth.plusMonths(1)) }
    }

    fun jumpToToday() {
        val today = todayProvider()
        interactionState.update {
            it.copy(
                selectedDate = today,
                visibleMonth = YearMonth.from(today)
            )
        }
    }

    /**
     * Primary one-tap action from the home banner: starts or ends today's period.
     */
    fun onPrimaryTodayPeriodAction() {
        val state = uiState.value
        val today = state.today
        viewModelScope.launch {
            when {
                state.ongoingPeriod != null -> {
                    repository.endOngoingPeriod(today)
                }
                state.todayLoggedPeriod != null -> {
                    openEditorForPeriod(state.todayLoggedPeriod)
                }
                else -> {
                    repository.startPeriod(
                        startDate = today,
                        defaultPeriodLength = state.stats.averagePeriodLength
                    )
                    interactionState.update {
                        it.copy(
                            selectedDate = today,
                            visibleMonth = YearMonth.from(today)
                        )
                    }
                }
            }
        }
    }

    /**
     * Opens the manual Start/End Period editor for any past or current date tapped on the calendar.
     */
    fun openEditorForDate(date: LocalDate) {
        val state = uiState.value
        val today = state.today
        if (date.isAfter(today)) return

        val existingEntry = state.historyEntries
            .map { it.period }
            .firstOrNull { period ->
                val effectiveEnd = period.endDate ?: maxOf(period.startDate, today)
                !date.isBefore(period.startDate) && !date.isAfter(effectiveEnd)
            }

        if (existingEntry != null) {
            openEditorForPeriod(existingEntry)
        } else {
            val defaultDuration = (state.stats.averagePeriodLength - 1).coerceAtLeast(0).toLong()
            val suggestedEnd = date.plusDays(defaultDuration)
            val isOngoing = !suggestedEnd.isBefore(today) && date == today
            val boundedEnd = if (suggestedEnd.isAfter(today)) today else suggestedEnd

            interactionState.update {
                it.copy(
                    selectedDate = date,
                    editorState = PeriodEditorState(
                        editingPeriodId = null,
                        startDate = date,
                        endDate = if (isOngoing) null else boundedEnd,
                        isOngoing = isOngoing,
                        notes = "",
                        isExistingRecord = false
                    )
                )
            }
        }
    }

    fun openEditorForPeriod(period: PeriodLogEntity) {
        interactionState.update {
            it.copy(
                editorState = PeriodEditorState(
                    editingPeriodId = period.id,
                    startDate = period.startDate,
                    endDate = period.endDate,
                    isOngoing = period.endDate == null,
                    notes = period.notes,
                    isExistingRecord = true
                )
            )
        }
    }

    fun updateEditorStartDate(newStart: LocalDate) {
        val today = todayProvider()
        val boundedStart = if (newStart.isAfter(today)) today else newStart
        interactionState.update { state ->
            val current = state.editorState ?: return@update state
            val adjustedEnd = current.endDate?.let { end ->
                if (end.isBefore(boundedStart)) boundedStart else end
            }
            state.copy(
                editorState = current.copy(
                    startDate = boundedStart,
                    endDate = adjustedEnd
                )
            )
        }
    }

    fun updateEditorEndDate(newEnd: LocalDate) {
        val today = todayProvider()
        val boundedEnd = if (newEnd.isAfter(today)) today else newEnd
        interactionState.update { state ->
            val current = state.editorState ?: return@update state
            val safeEnd = if (boundedEnd.isBefore(current.startDate)) current.startDate else boundedEnd
            state.copy(
                editorState = current.copy(
                    endDate = safeEnd,
                    isOngoing = false
                )
            )
        }
    }

    fun updateEditorOngoing(ongoing: Boolean) {
        val today = todayProvider()
        val avgPeriod = uiState.value.stats.averagePeriodLength
        interactionState.update { state ->
            val current = state.editorState ?: return@update state
            val nextEnd = if (ongoing) {
                null
            } else {
                val suggested = current.startDate.plusDays((avgPeriod - 1).coerceAtLeast(0).toLong())
                if (suggested.isAfter(today)) today else suggested
            }
            state.copy(
                editorState = current.copy(
                    isOngoing = ongoing,
                    endDate = nextEnd
                )
            )
        }
    }

    fun updateEditorNotes(notes: String) {
        interactionState.update { state ->
            val current = state.editorState ?: return@update state
            state.copy(editorState = current.copy(notes = notes.take(160)))
        }
    }

    fun dismissEditor() {
        interactionState.update { it.copy(editorState = null) }
    }

    fun saveEditorChanges() {
        val editor = interactionState.value.editorState ?: return
        val today = todayProvider()
        viewModelScope.launch {
            repository.savePeriod(
                periodId = editor.editingPeriodId,
                startDate = editor.startDate,
                endDate = if (editor.isOngoing) null else (editor.endDate ?: editor.startDate),
                notes = editor.notes,
                today = today
            )
            interactionState.update {
                it.copy(
                    selectedDate = editor.startDate,
                    visibleMonth = YearMonth.from(editor.startDate),
                    editorState = null
                )
            }
        }
    }

    fun deleteEditingPeriod() {
        val periodId = interactionState.value.editorState?.editingPeriodId ?: return
        viewModelScope.launch {
            repository.deletePeriod(periodId)
            interactionState.update { it.copy(editorState = null) }
        }
    }

    fun deletePeriodById(periodId: Long) {
        viewModelScope.launch {
            repository.deletePeriod(periodId)
        }
    }

    fun showInfoModal() {
        interactionState.update { it.copy(isInfoModalVisible = true) }
    }

    fun dismissInfoModal() {
        interactionState.update { it.copy(isInfoModalVisible = false) }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearAllPeriods()
            interactionState.update {
                it.copy(
                    isInfoModalVisible = false,
                    statusMessage = "All local period logs erased."
                )
            }
        }
    }

    /**
     * Generates a JSON backup payload of all locally stored periods.
     */
    suspend fun buildBackupJson(): String {
        val periods = repository.exportAllPeriods()
        return CycleBackupSerializer.serialize(
            periods = periods,
            exportedAt = todayProvider()
        )
    }

    /**
     * Validates an imported JSON string. If the device has no existing logs, restores immediately;
     * otherwise prompts the user to choose between replacing or merging.
     */
    fun handleImportedBackupJson(rawJson: String) {
        when (val result = CycleBackupSerializer.deserialize(rawJson)) {
            is BackupParseResult.Error -> {
                interactionState.update { it.copy(statusMessage = result.message) }
            }
            is BackupParseResult.Success -> {
                if (result.periods.isEmpty()) {
                    interactionState.update {
                        it.copy(statusMessage = "The selected backup file contains no logged periods.")
                    }
                    return
                }
                val hasExisting = uiState.value.historyEntries.isNotEmpty()
                if (!hasExisting) {
                    applyRestore(result.periods, replaceExisting = true)
                } else {
                    interactionState.update {
                        it.copy(
                            pendingRestore = PendingRestoreState(
                                periods = result.periods,
                                exportedAt = result.exportedAt
                            )
                        )
                    }
                }
            }
        }
    }

    fun confirmPendingRestore(replaceExisting: Boolean) {
        val pending = interactionState.value.pendingRestore ?: return
        applyRestore(pending.periods, replaceExisting = replaceExisting)
    }

    fun dismissPendingRestore() {
        interactionState.update { it.copy(pendingRestore = null) }
    }

    fun showStatusMessage(message: String) {
        interactionState.update { it.copy(statusMessage = message) }
    }

    fun consumeStatusMessage() {
        interactionState.update { it.copy(statusMessage = null) }
    }

    private fun applyRestore(
        periods: List<PeriodLogEntity>,
        replaceExisting: Boolean
    ) {
        viewModelScope.launch {
            val count = repository.restorePeriods(
                imported = periods,
                replaceExisting = replaceExisting,
                today = todayProvider()
            )
            val label = if (count == 1) "1 period" else "$count periods"
            val verb = if (replaceExisting) "Restored" else "Merged"
            interactionState.update {
                it.copy(
                    pendingRestore = null,
                    isInfoModalVisible = false,
                    statusMessage = "$verb $label from backup."
                )
            }
        }
    }

    companion object {
        fun provideFactory(repository: PeriodRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(CycleViewModel::class.java)) {
                        return CycleViewModel(repository = repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
