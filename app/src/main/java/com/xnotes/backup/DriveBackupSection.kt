package com.xnotes.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.android.gms.auth.api.identity.Identity
import com.xnotes.R
import com.xnotes.ui.Editor
import com.xnotes.ui.SheetButton
import com.xnotes.ui.SheetDialog
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.text.DateFormat
import java.time.Instant
import java.util.Date

@Composable
private fun Note(text: String) {
    Text(text, color = LocalPalette.current.textDim.toComposeColor(), fontSize = 12.sp)
}

@Composable
private fun Action(label: Int, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) { Text(stringResource(label), fontSize = 13.sp) }
}

/** The Google Drive part of Preferences. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriveBackupSection(editor: Editor) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val palette = LocalPalette.current
    val state = remember { BackupState(context) }
    var connected by remember { mutableStateOf(state.connected) }
    var problem by remember { mutableStateOf<String?>(null) }
    var backups by remember { mutableStateOf<List<RemoteBackup>?>(null) }
    var looking by remember { mutableStateOf(false) }

    val work = remember { WorkManager.getInstance(context) }
    val dailyFlow = remember { work.getWorkInfosForUniqueWorkFlow(BackupScheduler.DAILY) }
    val nowFlow = remember { work.getWorkInfosForUniqueWorkFlow(BackupScheduler.NOW) }
    val restoreFlow = remember { work.getWorkInfosForUniqueWorkFlow(BackupScheduler.RESTORE) }
    val daily by dailyFlow.collectAsState(initial = emptyList<WorkInfo>())
    val now by nowFlow.collectAsState(initial = emptyList<WorkInfo>())
    val restore by restoreFlow.collectAsState(initial = emptyList<WorkInfo>())

    val restoring = restore.firstOrNull { it.state == WorkInfo.State.RUNNING }
    val running = restoring ?: (now + daily).firstOrNull { it.state == WorkInfo.State.RUNNING }
    val waiting = running == null && (now + restore).any { it.state == WorkInfo.State.ENQUEUED }
    // Read again whenever a job moves on.
    val lastSuccess = remember(daily, now, restore) { state.lastSuccess }
    val message = remember(daily, now, restore) { state.message }

    fun connectedNow() {
        state.connected = true
        connected = true
        problem = null
        BackupScheduler.scheduleDaily(context)
    }

    fun failed(error: Throwable) {
        problem = errorText(context, error)
    }

    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        val data = result.data ?: return@rememberLauncherForActivityResult
        // The error code here is what tells a wrong package name or SHA-1 apart.
        runCatching { Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(data) }
            .onSuccess { if (it.accessToken != null) connectedNow() else failed(NeedsSignIn()) }
            .onFailure { failed(it) }
    }

    fun connect() {
        DriveAuth.authorize(context)
            .addOnSuccessListener { result ->
                val ask = result.pendingIntent
                if (result.hasResolution() && ask != null) {
                    consent.launch(IntentSenderRequest.Builder(ask.intentSender).build())
                } else {
                    connectedNow()
                }
            }
            .addOnFailureListener { failed(it) }
    }

    fun lookForBackups() {
        looking = true
        problem = null
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { BackupEngine.backups(context) } }
                .onSuccess { backups = it }
                .onFailure { failed(it) }
            looking = false
        }
    }

    fun restoreSettings(backup: RemoteBackup) {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    BackupEngine.settingsZip(context, backup.id)?.let { editor.readSettingsBackup(ByteArrayInputStream(it)) }
                }
            }
                .onSuccess { found ->
                    problem = if (found == null) context.getString(R.string.drive_no_settings) else null
                    found?.let { editor.applySettingsBackup(it) }
                }
                .onFailure { failed(it) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.drive_title),
            color = palette.text.toComposeColor(),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
        Note(stringResource(R.string.drive_help))
        if (editor.browseRoot == null) {
            Note(stringResource(R.string.drive_err_no_folder))
        } else if (!connected) {
            Action(R.string.drive_connect) { connect() }
        } else {
            Note(
                if (lastSuccess == 0L) {
                    stringResource(R.string.drive_never)
                } else {
                    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(lastSuccess))
                    stringResource(R.string.drive_last, date)
                },
            )
            if (running != null) {
                val done = running.progress.getInt(KEY_DONE, 0)
                val total = running.progress.getInt(KEY_TOTAL, 0)
                val verb = if (restoring != null) R.string.drive_restoring else R.string.drive_sending
                Note(stringResource(verb, done, total))
            } else if (waiting) {
                Note(stringResource(R.string.drive_waiting))
            } else if (message.isNotEmpty()) {
                Note(message)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Action(R.string.drive_back_up_now, enabled = running == null) { BackupScheduler.backupNow(context) }
                Action(R.string.drive_restore, enabled = running == null && !looking) { lookForBackups() }
                // Asks again for access, for when it was withdrawn from the Google account.
                Action(R.string.drive_reconnect) { connect() }
                Action(R.string.drive_turn_off) {
                    BackupScheduler.stop(context)
                    state.connected = false
                    connected = false
                }
            }
        }
        problem?.let { Note(it) }
    }

    backups?.let { found ->
        SheetDialog(
            title = stringResource(R.string.drive_restore),
            onDismiss = { backups = null },
            text = stringResource(if (found.isEmpty()) R.string.drive_no_backups else R.string.drive_restore_help),
            foot = { SheetButton(stringResource(R.string.cancel), Modifier.fillMaxWidth()) { backups = null } },
        ) {
            for (backup in found.take(5)) {
                val date = runCatching {
                    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date.from(Instant.parse(backup.modified)))
                }.getOrDefault(backup.modified)
                Text("${backup.name} · $date", color = palette.text.toComposeColor(), fontSize = 14.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action(R.string.drive_restore_notes) {
                        backups = null
                        BackupScheduler.restore(context, backup.id)
                    }
                    Action(R.string.drive_restore_settings) {
                        backups = null
                        restoreSettings(backup)
                    }
                }
            }
        }
    }
}
