package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CyclePhase
import com.example.domain.DayCycleInfo
import com.example.domain.PregnancyRiskLevel
import com.example.ui.theme.LocalCycleColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Daily Details Card displaying Cycle Day, Current Phase, Pregnancy Risk Level with a
 * 1-sentence biological explanation, Key Window countdowns, and manual log/edit entry point.
 */
@Composable
fun DailyDetailsCard(
    selectedDate: LocalDate,
    today: LocalDate,
    dayInfo: DayCycleInfo?,
    onEditDatePeriod: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val isFutureDate = selectedDate.isAfter(today)
    val isToday = selectedDate == today
    val headerDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
    val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        AnimatedContent(
            targetState = Pair(selectedDate, dayInfo),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "daily_details_transition"
        ) { (date, info) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header: Selected Date + Log/Edit Action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = date.format(headerDateFormatter),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isToday) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.action_today),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (!isFutureDate) {
                        val isLogged = info?.isLoggedPeriod == true
                        FilledTonalButton(
                            onClick = { onEditDatePeriod(date) },
                            modifier = Modifier.testTag(
                                if (isLogged) "edit_date_period_button" else "log_date_period_button"
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = if (isLogged) Icons.Rounded.EditCalendar else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isLogged) R.string.action_edit_period else R.string.action_log_period
                                ),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = stringResource(R.string.legend_predicted_period),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (info == null || info.cycleDay == null || info.phase == null) {
                    // Empty / Pre-History State
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_no_cycle_data_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (!info?.biologicalExplanation.isNullOrBlank()) {
                                    info!!.biologicalExplanation
                                } else {
                                    stringResource(R.string.label_no_cycle_data_body)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // Cycle Day & Current Phase Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.label_cycle_day),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "Day ${info.cycleDay}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "of ${info.expectedCycleLength}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }

                        PhaseBadge(phase = info.phase)
                    }

                    // Pregnancy Risk Card with 1-sentence biological explanation
                    info.riskLevel?.let { risk ->
                        PregnancyRiskBanner(
                            riskLevel = risk,
                            explanation = info.biologicalExplanation
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                                .testTag("daily_medical_disclaimer"),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.daily_medical_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Key Windows: Countdown to Next Predicted Period & Next Fertile Window
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KeyWindowMiniCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = stringResource(R.string.label_next_period),
                            primaryValue = formatCountdown(info.daysUntilNextPeriod),
                            secondaryDate = info.nextPredictedPeriodStart?.format(shortDateFormatter) ?: "—",
                            accentColor = LocalCycleColors.current.periodSolid,
                            modifier = Modifier.weight(1f)
                        )
                        KeyWindowMiniCard(
                            icon = Icons.Rounded.WbSunny,
                            title = stringResource(R.string.label_next_fertile),
                            primaryValue = if (info.isWithinFertileWindow) {
                                "Active now"
                            } else {
                                formatCountdown(info.daysUntilNextFertileWindow)
                            },
                            secondaryDate = info.nextFertileWindowStart?.format(shortDateFormatter) ?: "—",
                            accentColor = LocalCycleColors.current.fertileAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isFutureDate) {
                        Text(
                            text = stringResource(R.string.label_future_date_readonly),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseBadge(phase: CyclePhase) {
    val cycleColors = LocalCycleColors.current
    val (bg, fg, icon) = when (phase) {
        CyclePhase.MENSTRUAL -> Triple(
            cycleColors.periodPredictedFill,
            cycleColors.periodSolid,
            Icons.Rounded.WaterDrop
        )
        CyclePhase.FOLLICULAR -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Spa
        )
        CyclePhase.FERTILE_WINDOW -> Triple(
            cycleColors.fertileFill,
            cycleColors.onFertile,
            Icons.Rounded.WbSunny
        )
        CyclePhase.OVULATION -> Triple(
            cycleColors.ovulationFill,
            cycleColors.onOvulation,
            Icons.Rounded.AutoAwesome
        )
        CyclePhase.EARLY_LUTEAL -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.Spa
        )
        CyclePhase.LATE_LUTEAL -> Triple(
            cycleColors.lowerRiskFill,
            cycleColors.onLowerRisk,
            Icons.Rounded.Shield
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = phaseDisplayName(phase),
                style = MaterialTheme.typography.labelLarge,
                color = fg
            )
        }
    }
}

@Composable
private fun PregnancyRiskBanner(
    riskLevel: PregnancyRiskLevel,
    explanation: String
) {
    val cycleColors = LocalCycleColors.current
    val (bg, fg) = when (riskLevel) {
        PregnancyRiskLevel.LOWEST -> cycleColors.riskLowestBg to cycleColors.riskLowestFg
        PregnancyRiskLevel.LOW -> cycleColors.riskLowBg to cycleColors.riskLowFg
        PregnancyRiskLevel.MODERATE -> cycleColors.riskModerateBg to cycleColors.riskModerateFg
        PregnancyRiskLevel.HIGH -> cycleColors.riskHighBg to cycleColors.riskHighFg
        PregnancyRiskLevel.VERY_HIGH -> cycleColors.riskVeryHighBg to cycleColors.riskVeryHighFg
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.label_pregnancy_risk),
                    style = MaterialTheme.typography.labelMedium,
                    color = fg.copy(alpha = 0.85f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = fg
                ) {
                    Text(
                        text = riskDisplayName(riskLevel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = bg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = fg
            )
        }
    }
}

@Composable
private fun KeyWindowMiniCard(
    icon: ImageVector,
    title: String,
    primaryValue: String,
    secondaryDate: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = secondaryDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatCountdown(days: Int?): String {
    return when (days) {
        null -> "—"
        0 -> "Today"
        1 -> "Tomorrow"
        else -> "In $days days"
    }
}

fun phaseDisplayName(phase: CyclePhase): String = when (phase) {
    CyclePhase.MENSTRUAL -> "Menstrual"
    CyclePhase.FOLLICULAR -> "Follicular"
    CyclePhase.FERTILE_WINDOW -> "Fertile Window"
    CyclePhase.OVULATION -> "Ovulation"
    CyclePhase.EARLY_LUTEAL -> "Early Luteal"
    CyclePhase.LATE_LUTEAL -> "Late Luteal"
}

fun riskDisplayName(riskLevel: PregnancyRiskLevel?): String = when (riskLevel) {
    PregnancyRiskLevel.LOWEST -> "Lowest"
    PregnancyRiskLevel.LOW -> "Low"
    PregnancyRiskLevel.MODERATE -> "Moderate"
    PregnancyRiskLevel.HIGH -> "High"
    PregnancyRiskLevel.VERY_HIGH -> "Very High"
    null -> "—"
}
