package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PeriodLogEntity
import com.example.domain.DayCycleInfo
import com.example.ui.theme.LocalCycleColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Prominent top home banner offering one-tap "Start Period" or "End Period" logging for today,
 * alongside a quick snapshot of today's cycle status.
 */
@Composable
fun PeriodActionBanner(
    today: LocalDate,
    todayInfo: DayCycleInfo?,
    ongoingPeriod: PeriodLogEntity?,
    todayLoggedPeriod: PeriodLogEntity?,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cycleColors = LocalCycleColors.current
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d")

    val isOngoing = ongoingPeriod != null
    val isTodayCompleted = !isOngoing && todayLoggedPeriod != null

    val headlineText = when {
        isOngoing -> {
            val dayCount = (ChronoUnit.DAYS.between(ongoingPeriod.startDate, today).toInt() + 1)
                .coerceAtLeast(1)
            "Period Day $dayCount"
        }
        todayInfo?.cycleDay != null -> {
            "Cycle Day ${todayInfo.cycleDay} of ${todayInfo.expectedCycleLength}"
        }
        else -> "Start tracking today"
    }

    val subtitleText = when {
        isOngoing -> "Started ${ongoingPeriod.startDate.format(dateFormatter)} • Tap when finished"
        isTodayCompleted -> "Logged today • Tap to adjust dates"
        todayInfo?.phase != null -> "${phaseDisplayName(todayInfo.phase)} • ${riskDisplayName(todayInfo.riskLevel)} risk"
        else -> "Private local calendar • 28d / 5d defaults"
    }

    val buttonLabel = when {
        isOngoing -> stringResource(R.string.action_end_period)
        isTodayCompleted -> stringResource(R.string.action_edit_period)
        else -> stringResource(R.string.action_start_period)
    }

    val buttonIcon = when {
        isOngoing -> Icons.Rounded.CheckCircle
        isTodayCompleted -> Icons.Rounded.EditCalendar
        else -> Icons.Rounded.WaterDrop
    }

    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
        )
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        ),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradientBrush)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = headlineText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(
                    onClick = onPrimaryAction,
                    modifier = Modifier.testTag("today_period_action_button"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOngoing) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            cycleColors.periodSolid
                        },
                        contentColor = if (isOngoing) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            cycleColors.onPeriodSolid
                        }
                    )
                ) {
                    Icon(
                        imageVector = buttonIcon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
