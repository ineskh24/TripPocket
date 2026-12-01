package com.trippocket.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

@Composable
internal fun TripReminderInbox(accountId: String) {
    val context = LocalContext.current
    val locale = LocalResources.current.configuration.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
    }
    val reminderFlow = remember(context, accountId) {
        WorkManager.getInstance(context.applicationContext)
            .getWorkInfosByTagFlow("trip-reminders-$accountId")
    }
    val reminders by reminderFlow.collectAsState(initial = null)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.tp_nav_notifications),
                style = MaterialTheme.typography.headlineLarge
            )
        }

        val entries = reminders
        when {
            entries == null -> item {
                Text(stringResource(R.string.tp_reminder_inbox_loading))
            }

            else -> {
                val visible = entries.filter { it.state != WorkInfo.State.CANCELLED }
                    .sortedByDescending {
                        it.tags.firstOrNull { tag -> tag.startsWith("trip-reminder-time:") }
                    }

                if (visible.isEmpty()) {
                    item { Text(stringResource(R.string.tp_reminder_inbox_empty)) }
                }

                items(visible, key = { it.id.toString() }) { reminder ->
                    val title = reminder.tags.firstOrNull {
                        it.startsWith("trip-reminder-title:")
                    }?.removePrefix("trip-reminder-title:")
                    val scheduledTime = reminder.tags.firstOrNull {
                        it.startsWith("trip-reminder-time:")
                    }?.removePrefix("trip-reminder-time:")
                    val formattedTime = try {
                        scheduledTime?.let { LocalDateTime.parse(it).format(formatter) }
                    } catch (_: DateTimeParseException) {
                        scheduledTime
                    }
                    val status = when (reminder.state) {
                        WorkInfo.State.SUCCEEDED -> R.string.tp_reminder_inbox_processed
                        WorkInfo.State.FAILED -> R.string.tp_reminder_inbox_failed
                        else -> R.string.tp_reminder_inbox_pending
                    }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = title ?: stringResource(R.string.tp_reminders),
                                style = MaterialTheme.typography.titleMedium
                            )
                            formattedTime?.let { Text(it) }
                            Text(
                                text = stringResource(status),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}