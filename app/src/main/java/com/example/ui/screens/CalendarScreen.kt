package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.CycleUiState
import com.example.ui.components.CalendarGridCard
import com.example.ui.components.DailyDetailsCard
import com.example.ui.components.PeriodActionBanner
import java.time.LocalDate

/**
 * Primary Calendar screen adapting smoothly between compact mobile (stacked)
 * and medium/expanded tablet layouts (side-by-side calendar + daily details).
 */
@Composable
fun CalendarScreen(
    uiState: CycleUiState,
    onPrimaryTodayAction: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onEditDatePeriod: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val handleDateTap: (LocalDate) -> Unit = { tappedDate ->
        if (tappedDate == uiState.selectedDate && !tappedDate.isAfter(uiState.today)) {
            onEditDatePeriod(tappedDate)
        } else {
            onSelectDate(tappedDate)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 700.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PeriodActionBanner(
                        today = uiState.today,
                        todayInfo = uiState.todayInfo,
                        ongoingPeriod = uiState.ongoingPeriod,
                        todayLoggedPeriod = uiState.todayLoggedPeriod,
                        onPrimaryAction = onPrimaryTodayAction
                    )
                    CalendarGridCard(
                        visibleMonth = uiState.visibleMonth,
                        today = uiState.today,
                        selectedDate = uiState.selectedDate,
                        monthDayInfos = uiState.monthDayInfos,
                        onSelectDate = handleDateTap,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onJumpToToday = onJumpToToday
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    DailyDetailsCard(
                        selectedDate = uiState.selectedDate,
                        today = uiState.today,
                        dayInfo = uiState.selectedDayInfo,
                        onEditDatePeriod = onEditDatePeriod
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PeriodActionBanner(
                        today = uiState.today,
                        todayInfo = uiState.todayInfo,
                        ongoingPeriod = uiState.ongoingPeriod,
                        todayLoggedPeriod = uiState.todayLoggedPeriod,
                        onPrimaryAction = onPrimaryTodayAction
                    )

                    CalendarGridCard(
                        visibleMonth = uiState.visibleMonth,
                        today = uiState.today,
                        selectedDate = uiState.selectedDate,
                        monthDayInfos = uiState.monthDayInfos,
                        onSelectDate = handleDateTap,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth,
                        onJumpToToday = onJumpToToday
                    )

                    DailyDetailsCard(
                        selectedDate = uiState.selectedDate,
                        today = uiState.today,
                        dayInfo = uiState.selectedDayInfo,
                        onEditDatePeriod = onEditDatePeriod
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
