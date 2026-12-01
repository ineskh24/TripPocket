package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import com.google.firebase.auth.FirebaseAuth

class TripReminderWorker(
    context: Context,
    parameters: WorkerParameters
) : Worker(context, parameters) {

    override fun doWork(): Result {
        val strings = tripPocketLocalizedContext(applicationContext).resources
        val accountId = inputData.getString("accountId") ?: return Result.success()
        if (FirebaseAuth.getInstance().currentUser?.uid != accountId) {
            return Result.success()
        }
        val title = inputData.getString("activityTitle") ?: return Result.failure()
        val destination = inputData.getString("destination") ?: return Result.failure()
        val activityId = inputData.getLong("activityId", 0L)
        if (activityId <= 0L) return Result.failure()

        val sent = showTripNotification(
            context = applicationContext,
            notificationId = activityId.hashCode(),
            title = strings.getString(R.string.tp_reminder_title, title),
            text = strings.getString(R.string.tp_reminder_body, destination)
        )

        return if (sent) Result.success() else Result.failure()
    }
}

@Composable
fun TripReminderButton(trip: TripEntity, activity: TripActivityEntity) {
    val strings = LocalResources.current
    val formattedActivityDate = parseTripDate(activity.date)
        ?.format(tripDateFormat(strings.configuration.locales[0])) ?: activity.date
    val context = LocalContext.current
    var message by rememberSaveable(activity.id) { mutableStateOf<String?>(null) }

    fun delayMillis(): Long {
        val activityTime = LocalDateTime.parse("${activity.date}T${activity.time}")
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        return activityTime - System.currentTimeMillis()
    }

    fun scheduleReminder() {
        val accountId = FirebaseAuth.getInstance().currentUser?.uid
        if (accountId == null) {
            message = strings.getString(R.string.tp_reminder_sign_in)
            return
        }
        val delay = delayMillis()
        if (delay <= 0) {
            message = strings.getString(R.string.tp_reminder_past)
            return
        }

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            message = strings.getString(R.string.tp_reminder_disabled)
            return
        }

        val work = OneTimeWorkRequestBuilder<TripReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "accountId" to accountId,
                    "activityId" to activity.id,
                    "activityTitle" to activity.title,
                    "destination" to trip.destination
                )
            )
            .addTag("trip-reminders-$accountId")
            .addTag("trip-reminder-title:${activity.title}")
            .addTag("trip-reminder-time:${activity.date}T${activity.time}")
            .build()

        val operation = WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(
                activityReminderWorkName(accountId, activity.id),
                ExistingWorkPolicy.REPLACE,
                work
            )

        message = strings.getString(R.string.tp_reminder_scheduling)
        val result = operation.result
        result.addListener(
            {
                message = try {
                    result.get()
                    strings.getString(R.string.tp_reminder_scheduled, formattedActivityDate, activity.time)
                } catch (_: Exception) {
                    strings.getString(R.string.tp_reminder_error)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scheduleReminder()
        } else {
            message = strings.getString(R.string.tp_reminder_denied)
        }
    }

    TextButton(
        onClick = {
            if (delayMillis() <= 0) {
                message = strings.getString(R.string.tp_reminder_past)
            } else if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                scheduleReminder()
            }
        }
    ) {
        Text(strings.getString(R.string.tp_reminder_set))
    }

    message?.let { Text(it) }
}
internal fun activityReminderWorkName(accountId: String, activityId: Long): String {
    return "activity-reminder-$accountId-$activityId"
}
