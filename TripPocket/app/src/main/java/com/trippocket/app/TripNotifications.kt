package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

private const val REMINDER_CHANNEL_ID = "trip_reminders"

@Composable
fun TripNotifications(trip: TripEntity) {
    val strings = LocalResources.current
    val context = LocalContext.current
    var message by rememberSaveable(trip.id) { mutableStateOf<String?>(null) }

    fun sendTestNotification() {
        message = if (
            showTripNotification(
                context = context,
                notificationId = 1,
                title = strings.getString(R.string.tp_reminder_test_title),
                text = strings.getString(R.string.tp_reminder_test_text, trip.destination)
            )
        ) {
            strings.getString(R.string.tp_reminder_test_sent)
        } else {
            strings.getString(R.string.tp_reminder_test_disabled)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            sendTestNotification()
        } else {
            message = strings.getString(R.string.tp_reminder_denied)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.getString(R.string.tp_reminders), style = MaterialTheme.typography.titleLarge)

        Button(
            onClick = {
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    sendTestNotification()
                }
            }
        ) {
            Text(strings.getString(R.string.tp_reminder_test))
        }

        message?.let { Text(it) }
    }
}

internal fun showTripNotification(
    context: Context,
    notificationId: Int,
    title: String,
    text: String
): Boolean {
    val strings = tripPocketLocalizedContext(context).resources
    if (
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) != PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }

    val manager = context.getSystemService(NotificationManager::class.java)
    val channel = NotificationChannel(
        REMINDER_CHANNEL_ID,
        strings.getString(R.string.tp_reminder_channel),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    manager.createNotificationChannel(channel)

    val notifications = NotificationManagerCompat.from(context)
    if (!notifications.areNotificationsEnabled()) return false
    if (
        manager.getNotificationChannel(REMINDER_CHANNEL_ID)?.importance ==
        NotificationManager.IMPORTANCE_NONE
    ) {
        return false
    }

    val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(text)
        .setAutoCancel(true)
        .build()

    return try {
        notifications.notify(notificationId, notification)
        true
    } catch (_: SecurityException) {
        false
    }
}
