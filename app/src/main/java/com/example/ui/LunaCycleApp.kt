package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.backup.BackupFileHelper
import com.example.ui.components.PeriodEditorSheet
import com.example.ui.components.PrivacyInfoSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.HistoryScreen
import kotlinx.coroutines.launch

/**
 * Root Compose container for LunaCycle with adaptive NavigationBar / NavigationRail,
 * edge-to-edge WindowInsets, native share Backup & Restore, and reactive modal sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LunaCycleApp(
    viewModel: CycleViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val shareChooserTitle = stringResource(R.string.share_backup_chooser_title)
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url)

    // SAF document picker for zero-permission JSON backup restore
    val restoreFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                BackupFileHelper.readBackupFromUri(context, uri)
                    .onSuccess { rawJson -> viewModel.handleImportedBackupJson(rawJson) }
                    .onFailure { error ->
                        viewModel.showStatusMessage(
                            error.message ?: "Unable to read the selected backup file."
                        )
                    }
            }
        }
    }

    // Display transient status/confirmation messages via M3 Snackbar
    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeStatusMessage()
        }
    }

    // Ensure system Back returns from History tab to Calendar tab cleanly
    BackHandler(enabled = uiState.selectedTab != LunaTab.CALENDAR) {
        viewModel.selectTab(LunaTab.CALENDAR)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = viewModel::showInfoModal)
                                    .testTag("offline_privacy_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.badge_offline),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = viewModel::showInfoModal,
                            modifier = Modifier.testTag("open_info_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = stringResource(R.string.cd_open_info),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = uiState.selectedTab == LunaTab.CALENDAR,
                            onClick = { viewModel.selectTab(LunaTab.CALENDAR) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == LunaTab.CALENDAR) {
                                        Icons.Filled.CalendarMonth
                                    } else {
                                        Icons.Outlined.CalendarMonth
                                    },
                                    contentDescription = stringResource(R.string.nav_calendar)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_calendar)) },
                            modifier = Modifier.testTag("nav_tab_calendar")
                        )
                        NavigationBarItem(
                            selected = uiState.selectedTab == LunaTab.HISTORY,
                            onClick = { viewModel.selectTab(LunaTab.HISTORY) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == LunaTab.HISTORY) {
                                        Icons.Filled.History
                                    } else {
                                        Icons.Outlined.History
                                    },
                                    contentDescription = stringResource(R.string.nav_history)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("nav_tab_history")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background
                    ) {
                        NavigationRailItem(
                            selected = uiState.selectedTab == LunaTab.CALENDAR,
                            onClick = { viewModel.selectTab(LunaTab.CALENDAR) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == LunaTab.CALENDAR) {
                                        Icons.Filled.CalendarMonth
                                    } else {
                                        Icons.Outlined.CalendarMonth
                                    },
                                    contentDescription = stringResource(R.string.nav_calendar)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_calendar)) },
                            modifier = Modifier.testTag("rail_tab_calendar")
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == LunaTab.HISTORY,
                            onClick = { viewModel.selectTab(LunaTab.HISTORY) },
                            icon = {
                                Icon(
                                    imageVector = if (uiState.selectedTab == LunaTab.HISTORY) {
                                        Icons.Filled.History
                                    } else {
                                        Icons.Outlined.History
                                    },
                                    contentDescription = stringResource(R.string.nav_history)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_history)) },
                            modifier = Modifier.testTag("rail_tab_history")
                        )
                    }
                }

                when (uiState.selectedTab) {
                    LunaTab.CALENDAR -> {
                        CalendarScreen(
                            uiState = uiState,
                            onPrimaryTodayAction = viewModel::onPrimaryTodayPeriodAction,
                            onSelectDate = viewModel::selectDate,
                            onEditDatePeriod = viewModel::openEditorForDate,
                            onPreviousMonth = viewModel::showPreviousMonth,
                            onNextMonth = viewModel::showNextMonth,
                            onJumpToToday = viewModel::jumpToToday,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    LunaTab.HISTORY -> {
                        HistoryScreen(
                            uiState = uiState,
                            onEditPeriod = viewModel::openEditorForPeriod,
                            onDeletePeriod = viewModel::deletePeriodById,
                            onLogPeriodForToday = { viewModel.openEditorForDate(uiState.today) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Period Start/End Editor Modal Bottom Sheet
    uiState.editorState?.let { editor ->
        PeriodEditorSheet(
            editorState = editor,
            today = uiState.today,
            onUpdateStartDate = viewModel::updateEditorStartDate,
            onUpdateEndDate = viewModel::updateEditorEndDate,
            onUpdateOngoing = viewModel::updateEditorOngoing,
            onUpdateNotes = viewModel::updateEditorNotes,
            onSave = viewModel::saveEditorChanges,
            onDelete = viewModel::deleteEditingPeriod,
            onDismiss = viewModel::dismissEditor
        )
    }

    // Privacy, Backup & Prediction Info Modal Bottom Sheet
    if (uiState.isInfoModalVisible) {
        PrivacyInfoSheet(
            hasLoggedPeriods = uiState.historyEntries.isNotEmpty(),
            onBackupAndShare = {
                coroutineScope.launch {
                    val json = viewModel.buildBackupJson()
                    BackupFileHelper.shareBackupFile(
                        context = context,
                        jsonContent = json,
                        today = uiState.today,
                        chooserTitle = shareChooserTitle
                    ).onFailure { error ->
                        viewModel.showStatusMessage(
                            error.message ?: "Unable to open share dialog for backup."
                        )
                    }
                }
            },
            onRestoreBackup = {
                restoreFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onOpenPrivacyPolicy = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl))
                    context.startActivity(intent)
                }.onFailure {
                    viewModel.showStatusMessage("Unable to open a browser for the Privacy Policy.")
                }
            },
            onClearAllData = viewModel::clearAllLocalData,
            onDismiss = viewModel::dismissInfoModal
        )
    }

    // Merge vs Replace confirmation dialog when restoring onto a device with existing logs
    uiState.pendingRestore?.let { pending ->
        val periodCount = pending.periods.size
        val countLabel = if (periodCount == 1) "1 logged period" else "$periodCount logged periods"
        val dateSuffix = pending.exportedAt?.let { " (exported $it)" }.orEmpty()

        AlertDialog(
            onDismissRequest = viewModel::dismissPendingRestore,
            title = { Text(stringResource(R.string.restore_dialog_title)) },
            text = {
                Text(
                    "Found $countLabel in this backup$dateSuffix. Would you like to merge them with your current logs or replace existing data?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmPendingRestore(replaceExisting = false) },
                    modifier = Modifier.testTag("restore_merge_button")
                ) {
                    Text(stringResource(R.string.restore_dialog_merge))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = viewModel::dismissPendingRestore) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    TextButton(
                        onClick = { viewModel.confirmPendingRestore(replaceExisting = true) },
                        modifier = Modifier.testTag("restore_replace_button")
                    ) {
                        Text(
                            text = stringResource(R.string.restore_dialog_replace),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
    }
}
