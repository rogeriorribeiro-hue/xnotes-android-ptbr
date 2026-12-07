package com.xnotes.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.xnotes.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.concurrent.TimeUnit

internal const val KEY_DONE = "done"
internal const val KEY_TOTAL = "total"
private const val KEY_BACKUP = "backup"
private const val MAX_ATTEMPTS = 3

/** What went wrong, in words for the settings screen. */
internal fun errorText(context: Context, error: Throwable): String = when {
    error is NeedsSignIn -> context.getString(R.string.drive_err_sign_in)
    error is NoNotesFolder -> context.getString(R.string.drive_err_no_folder)
    error is SecurityException -> context.getString(R.string.drive_err_folder_access)
    error is DriveHttpException -> context.getString(R.string.drive_err_http, error.code)
    else -> context.getString(R.string.drive_err_other, error.message ?: error.javaClass.simpleName)
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val state = BackupState(context)
        try {
            val report = BackupEngine.backup(context) { done, total ->
                setProgress(workDataOf(KEY_DONE to done, KEY_TOTAL to total))
            }
            if (report.total == 0) {
                state.message = context.getString(R.string.drive_nothing_to_back_up)
            } else {
                state.lastSuccess = System.currentTimeMillis()
                state.message =
                    if (report.skipped == 0) "" else context.getString(R.string.drive_skipped, report.skipped)
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.message = errorText(context, e)
            if (e is IOException && runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }
}

class RestoreWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        val state = BackupState(context)
        val backup = inputData.getString(KEY_BACKUP) ?: return@withContext Result.failure()
        try {
            val report = BackupEngine.restore(context, backup) { done, total ->
                setProgress(workDataOf(KEY_DONE to done, KEY_TOTAL to total))
            }
            state.message = context.getString(R.string.drive_restored, report.total - report.skipped, report.skipped)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.message = errorText(context, e)
            Result.failure()
        }
    }
}

object BackupScheduler {
    const val DAILY = "drive_backup_daily"
    const val NOW = "drive_backup_now"
    const val RESTORE = "drive_restore"

    private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Once a day, on Wi-Fi, with the battery not low. */
    fun scheduleDaily(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS).setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun backupNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<BackupWorker>().setConstraints(online).build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, request)
    }

    fun restore(context: Context, backup: String) {
        val request = OneTimeWorkRequestBuilder<RestoreWorker>()
            .setConstraints(online)
            .setInputData(workDataOf(KEY_BACKUP to backup))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(RESTORE, ExistingWorkPolicy.KEEP, request)
    }

    fun stop(context: Context) {
        val work = WorkManager.getInstance(context)
        work.cancelUniqueWork(DAILY)
        work.cancelUniqueWork(NOW)
    }
}
