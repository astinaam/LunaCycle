package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CalendarDayIndicator
import com.example.domain.DayCycleInfo
import com.example.ui.theme.LocalCycleColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Interactive monthly calendar rendering full cycle history, future predictions,
 * color-coded day indicators, and a clean legend strip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarGridCard(
    visibleMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate,
    monthDayInfos: Map<LocalDate, DayCycleInfo>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val isCurrentMonth = visibleMonth == YearMonth.from(today)

    val daysOfWeek = remember {
        listOf(
            DayOfWeek.SUNDAY,
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
    }

    // Build 6x7 (or 5x7) calendar cells anchored on Sunday = index 0
    val calendarCells = remember(visibleMonth) {
        val firstOfMonth = visibleMonth.atDay(1)
        val leadingBlanks = firstOfMonth.dayOfWeek.value % 7 // Sunday (7) -> 0, Monday (1) -> 1
        val totalDays = visibleMonth.lengthOfMonth()
        val cells = mutableListOf<LocalDate?>()
        repeat(leadingBlanks) { cells.add(null) }
        for (day in 1..totalDays) {
            cells.add(visibleMonth.atDay(day))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        cells.chunked(7)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp)
        ) {
            // Month Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = visibleMonth.format(monthFormatter),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isCurrentMonth) {
                        Spacer(modifier = Modifier.width(6.dp))
                        TextButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.testTag("jump_to_today_button")
                        ) {
                            Text(
                                text = stringResource(R.string.action_today),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.testTag("previous_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_previous_month),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("next_month_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_month),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Weekday Headers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                daysOfWeek.forEach { dayOfWeek ->
                    Text(
                        text = dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Weeks Grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                calendarCells.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        week.forEach { date ->
                            if (date == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                )
                            } else {
                                val dayInfo = monthDayInfos[date]
                                CalendarDayCell(
                                    date = date,
                                    isToday = date == today,
                                    isSelected = date == selectedDate,
                                    indicator = dayInfo?.indicator ?: CalendarDayIndicator.STANDARD,
                                    onClick = { onSelectDate(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Legend Strip
            CalendarLegend()
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    indicator: CalendarDayIndicator,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleColors = LocalCycleColors.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }

    val textColor = when (indicator) {
        CalendarDayIndicator.LOGGED_PERIOD -> cycleColors.onPeriodSolid
        CalendarDayIndicator.PREDICTED_PERIOD -> cycleColors.periodPredictedStroke
        CalendarDayIndicator.OVULATION -> cycleColors.onOvulation
        CalendarDayIndicator.FERTILE_WINDOW -> cycleColors.onFertile
        CalendarDayIndicator.LOWER_RISK -> cycleColors.onLowerRisk
        CalendarDayIndicator.STANDARD -> onSurface
    }

    val accessibilityLabel = buildString {
        append(date.format(DateTimeFormatter.ofPattern("MMMM d")))
        if (isToday) append(", Today")
        when (indicator) {
            CalendarDayIndicator.LOGGED_PERIOD -> append(", Logged period")
            CalendarDayIndicator.PREDICTED_PERIOD -> append(", Predicted period")
            CalendarDayIndicator.OVULATION -> append(", Estimated ovulation")
            CalendarDayIndicator.FERTILE_WINDOW -> append(", Fertile window")
            CalendarDayIndicator.LOWER_RISK -> append(", Lower risk late luteal")
            CalendarDayIndicator.STANDARD -> Unit
        }
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .aspectRatio(1f, matchHeightConstraintsFirst = false)
            .padding(2.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .semantics { contentDescription = accessibilityLabel }
            .testTag("calendar_day_$date"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)
            val badgeRadius = (minDim / 2f) - 4.dp.toPx()

            when (indicator) {
                CalendarDayIndicator.LOGGED_PERIOD -> {
                    drawCircle(
                        color = cycleColors.periodSolid,
                        radius = badgeRadius,
                        center = center
                    )
                }
                CalendarDayIndicator.PREDICTED_PERIOD -> {
                    drawCircle(
                        color = cycleColors.periodPredictedFill,
                        radius = badgeRadius,
                        center = center
                    )
                    drawCircle(
                        color = cycleColors.periodPredictedStroke,
                        radius = badgeRadius,
                        center = center,
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(8f, 6f),
                                0f
                            )
                        )
                    )
                }
                CalendarDayIndicator.OVULATION -> {
                    drawCircle(
                        color = cycleColors.ovulationFill,
                        radius = badgeRadius,
                        center = center
                    )
                    drawCircle(
                        color = cycleColors.ovulationAccent,
                        radius = badgeRadius,
                        center = center,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawCircle(
                        color = cycleColors.ovulationAccent,
                        radius = 2.4.dp.toPx(),
                        center = Offset(center.x, center.y + badgeRadius - 4.5.dp.toPx())
                    )
                }
                CalendarDayIndicator.FERTILE_WINDOW -> {
                    drawCircle(
                        color = cycleColors.fertileFill,
                        radius = badgeRadius,
                        center = center
                    )
                    drawCircle(
                        color = cycleColors.fertileAccent,
                        radius = 2.2.dp.toPx(),
                        center = Offset(center.x, center.y + badgeRadius - 4.5.dp.toPx())
                    )
                }
                CalendarDayIndicator.LOWER_RISK -> {
                    drawCircle(
                        color = cycleColors.lowerRiskFill,
                        radius = badgeRadius,
                        center = center
                    )
                    drawCircle(
                        color = cycleColors.lowerRiskAccent,
                        radius = 2.0.dp.toPx(),
                        center = Offset(center.x, center.y + badgeRadius - 4.5.dp.toPx())
                    )
                }
                CalendarDayIndicator.STANDARD -> Unit
            }

            // Selected date ring
            if (isSelected) {
                drawCircle(
                    color = onSurface,
                    radius = (minDim / 2f) - 1.5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            } else if (isToday && indicator == CalendarDayIndicator.STANDARD) {
                drawCircle(
                    color = primaryColor.copy(alpha = 0.35f),
                    radius = badgeRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday || isSelected || indicator == CalendarDayIndicator.LOGGED_PERIOD) {
                    FontWeight.Bold
                } else {
                    FontWeight.Medium
                },
                color = textColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend() {
    val cycleColors = LocalCycleColors.current

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LegendSwatch(
            label = stringResource(R.string.legend_logged_period),
            fillColor = cycleColors.periodSolid,
            strokeColor = null,
            isDashed = false
        )
        LegendSwatch(
            label = stringResource(R.string.legend_predicted_period),
            fillColor = cycleColors.periodPredictedFill,
            strokeColor = cycleColors.periodPredictedStroke,
            isDashed = true
        )
        LegendSwatch(
            label = stringResource(R.string.legend_fertile),
            fillColor = cycleColors.fertileAccent,
            strokeColor = null,
            isDashed = false
        )
        LegendSwatch(
            label = stringResource(R.string.legend_ovulation),
            fillColor = cycleColors.ovulationFill,
            strokeColor = cycleColors.ovulationAccent,
            isDashed = false
        )
        LegendSwatch(
            label = stringResource(R.string.legend_lower_risk),
            fillColor = cycleColors.lowerRiskAccent,
            strokeColor = null,
            isDashed = false
        )
    }
}

@Composable
private fun LegendSwatch(
    label: String,
    fillColor: Color,
    strokeColor: Color?,
    isDashed: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(11.dp)) {
            val radius = size.minDimension / 2f - 1.dp.toPx()
            drawCircle(color = fillColor, radius = radius)
            if (strokeColor != null) {
                drawCircle(
                    color = strokeColor,
                    radius = radius,
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = if (isDashed) {
                            PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                        } else {
                            null
                        }
                    )
                )
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
