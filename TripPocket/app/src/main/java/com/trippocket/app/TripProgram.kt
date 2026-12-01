package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import java.time.format.DateTimeFormatter
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.time.format.FormatStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun TripProgram(
    trip: TripEntity,
    viewModel: TripsViewModel,
    addActivityRequested: Boolean,
    onAddActivityRequestHandled: () -> Unit
) {
    val strings = LocalResources.current
    val activityFlow = remember(trip.id, viewModel) {
        viewModel.observeActivities(trip.id)
    }
    val activities by activityFlow.collectAsState(initial = emptyList())
    val saveState by viewModel.activitySaveState.collectAsState()
    var showDialog by rememberSaveable(trip.id) { mutableStateOf(false) }
    var editingActivityId by rememberSaveable(trip.id) {
        mutableStateOf<Long?>(null)
    }
    var selectedActivityId by rememberSaveable(trip.id) {
        mutableStateOf<Long?>(null)
    }

    LaunchedEffect(addActivityRequested) {
        if (addActivityRequested) {
            if (saveState != TripSaveState.SAVING) {
                selectedActivityId = null
                editingActivityId = null
                viewModel.resetActivitySaveState()
                showDialog = true
            }
            onAddActivityRequestHandled()
        }
    }

    val activitiesByDay = remember(activities) { activities.groupBy { it.date } }

    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            showDialog = false
            viewModel.resetActivitySaveState()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = strings.getString(R.string.tp_schedule),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        TripInviteButton(trip = trip)
        PublishTripProgramButton(trip = trip, activities = activities)

        if (activities.isEmpty()) {
            Text(
                text = strings.getString(R.string.tp_activity_empty),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        activitiesByDay.forEach { (date, entries) ->
            val locale = strings.configuration.locales[0]
            val day = parseTripDate(date)?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)) ?: date

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = day.replaceFirstChar { it.titlecase(locale) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                entries.forEachIndexed { index, activity ->
                    ProgramActivityRow(
                        activity = activity,
                        connectAbove = index > 0,
                        connectBelow = index < entries.lastIndex,
                        onClick = { selectedActivityId = activity.id }
                    )
                }
            }
        }
    }
    val selectedActivity = activities.firstOrNull { it.id == selectedActivityId }

    if (selectedActivity != null) {
        ActivityActionsDialog(
            trip = trip,
            activity = selectedActivity,
            onDismiss = { selectedActivityId = null },
            onEdit = {
                selectedActivityId = null
                viewModel.resetActivitySaveState()
                editingActivityId = selectedActivity.id
                showDialog = true
            }
        )
    }

    val editingActivity = activities.firstOrNull { it.id == editingActivityId }

    if (showDialog && (editingActivityId == null || editingActivity != null)) {
        AddActivityDialog(
            trip = trip,
            activity = editingActivity,
            saveState = saveState,
            onDismiss = {
                showDialog = false
                editingActivityId = null
                viewModel.resetActivitySaveState()
            },
            onAdd = viewModel::addActivity
        )
    }
}
@Composable
private fun PublishTripProgramButton(
    trip: TripEntity,
    activities: List<TripActivityEntity>
) {
    val context = LocalContext.current
    val strings = LocalResources.current
    val ownerUid = com.google.firebase.auth.FirebaseAuth.getInstance()
        .currentUser?.uid ?: return

    val preferences = remember(context) {
        context.getSharedPreferences(
            "trippocket_shared_trips",
            android.content.Context.MODE_PRIVATE
        )
    }
    val key = "$ownerUid:${trip.id}"

    var publishing by remember(trip.id) { mutableStateOf(false) }
    var messageId by remember(trip.id) { mutableStateOf<Int?>(null) }

    TextButton(
        enabled = !publishing && activities.isNotEmpty(),
        onClick = {
            if (!preferences.contains(key)) {
                messageId = R.string.tp_publish_invite_first
            } else {
                publishing = true
                messageId = null

                publishTripProgram(context, trip, activities, ownerUid)
                    .addOnCompleteListener { task ->
                        publishing = false
                        messageId = when {
                            !task.isSuccessful -> R.string.tp_publish_error
                            task.result -> R.string.tp_publish_success
                            else -> R.string.tp_publish_already_done
                        }
                    }
            }
        }
    ) {
        Text(
            strings.getString(
                if (publishing) R.string.tp_invite_sending
                else R.string.tp_publish_program
            )
        )
    }

    messageId?.let { Text(strings.getString(it)) }
    SharedTripProgramButton {
        preferences.getString(key, null)
    }
}
@Composable
internal fun ProgramActivityRow(
    activity: TripActivityEntity,
    connectAbove: Boolean,
    connectBelow: Boolean,
    onClick: () -> Unit
) {
    val timelineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val x = 62.dp.toPx()
                val dotCenter = 23.dp.toPx()

                if (connectAbove) {
                    drawLine(
                        color = timelineColor,
                        start = Offset(x, 0f),
                        end = Offset(x, dotCenter),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                if (connectBelow) {
                    drawLine(
                        color = timelineColor,
                        start = Offset(x, dotCenter),
                        end = Offset(x, size.height + 8.dp.toPx()),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = activity.time,
            modifier = Modifier.width(48.dp).padding(top = 14.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .padding(top = 19.dp)
                .size(8.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        )

        Card(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            activity.photoUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(104.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = activity.title,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
@Composable
internal fun ActivityActionsDialog(
    trip: TripEntity,
    activity: TripActivityEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    allowReminder: Boolean = true
) {
    val context = LocalContext.current
    val strings = LocalResources.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(activity.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                activity.place?.takeIf { it.isNotBlank() }?.let { place ->
                    Text(place)

                    TextButton(
                        onClick = {
                            val latitude = activity.latitude
                            val longitude = activity.longitude
                            val location = if (latitude != null && longitude != null) {
                                "$latitude,$longitude"
                            } else {
                                "$place, ${trip.destination}"
                            }
                            val query = Uri.encode(location)

                            try {
                                val uri = Uri.parse("geo:0,0?q=$query")
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            } catch (_: ActivityNotFoundException) {
                                try {
                                    val uri = Uri.parse(
                                        "https://www.google.com/maps/search/?api=1&query=$query"
                                    )
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(
                                        context,
                                        strings.getString(R.string.tp_maps_unavailable),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    ) {
                        Text(strings.getString(R.string.tp_maps_open))
                    }
                }

                TextButton(onClick = onEdit) {
                    Text(strings.getString(R.string.tp_activity_edit))
                }

                if (allowReminder) {
                    TripReminderButton(trip = trip, activity = activity)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.getString(R.string.tp_close))
            }
        }
    )
}
@Composable
internal fun AddActivityDialog(
    trip: TripEntity,
    activity: TripActivityEntity?,
    saveState: TripSaveState,
    onDismiss: () -> Unit,
    onAdd: (TripActivityEntity) -> Unit,
    allowPhoto: Boolean = true
) {
    val strings = LocalResources.current
    var title by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.title.orEmpty())
    }
    var date by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.date ?: trip.departureDate)
    }
    var time by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.time.orEmpty())
    }
    var place by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.place.orEmpty())
    }
    var error by rememberSaveable(activity?.id) {
        mutableStateOf<String?>(null)
    }

    val departure = parseTripDate(trip.departureDate)
    val returnDate = parseTripDate(trip.returnDate)
    val canEdit = saveState == TripSaveState.IDLE || saveState == TripSaveState.ERROR
    val context = LocalContext.current
    val addressScope = rememberCoroutineScope()
    val addressLocale = strings.configuration.locales[0]
    var searchingAddress by remember { mutableStateOf(false) }
    var addressSearchFinished by remember { mutableStateOf(false) }
    var addressMatches by remember { mutableStateOf(emptyList<ActivityAddressMatch>()) }

    var selectedLatitude by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.latitude)
    }
    var selectedLongitude by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.longitude)
    }
    var photoUri by rememberSaveable(activity?.id) {
        mutableStateOf(activity?.photoUri)
    }
    val photoAccessError = strings.getString(R.string.tp_cover_access)

    val activityPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                photoUri = uri.toString()
                error = null
            } catch (_: SecurityException) {
                error = photoAccessError
            }
        }
    }
    AlertDialog(
        onDismissRequest = { if (canEdit) onDismiss() },
        title = {
            Text(if (activity == null) strings.getString(R.string.tp_activity_new) else strings.getString(R.string.tp_activity_edit_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.getString(R.string.tp_activity_name)) },
                    enabled = canEdit,
                    singleLine = true
                )

                TripDateField(
                    label = strings.getString(R.string.tp_activity_date),
                    value = date,
                    enabled = canEdit,
                    onDateSelected = { selected ->
                        date = selected
                        error = null
                    },
                    minDate = departure,
                    maxDate = returnDate
                )

                TripTimeField(
                    value = time,
                    enabled = canEdit,
                    onTimeSelected = { selected ->
                        time = selected
                        error = null
                    }
                )

                OutlinedTextField(
                    value = place,
                    onValueChange = {
                        place = it
                        selectedLatitude = null
                        selectedLongitude = null
                        addressMatches = emptyList()
                        addressSearchFinished = false
                    },
                    label = { Text(strings.getString(R.string.tp_activity_place)) },
                    enabled = canEdit && !searchingAddress,
                    singleLine = true
                )
                TextButton(
                    enabled = canEdit && place.isNotBlank() && !searchingAddress,
                    onClick = {
                        searchingAddress = true
                        addressSearchFinished = false
                        addressMatches = emptyList()
                        val query = place

                        addressScope.launch {
                            try {
                                addressMatches = findActivityAddresses(
                                    context = context,
                                    place = query,
                                    destination = trip.destination,
                                    locale = addressLocale
                                )
                                addressSearchFinished = true
                            } finally {
                                searchingAddress = false
                            }
                        }
                    }
                ) {
                    Text(
                        strings.getString(
                            if (searchingAddress) R.string.tp_address_searching
                            else R.string.tp_address_search
                        )
                    )
                }

                addressMatches.forEach { match ->
                    TextButton(
                        enabled = canEdit,
                        onClick = {
                            place = match.address
                            selectedLatitude = match.latitude
                            selectedLongitude = match.longitude
                            addressMatches = emptyList()
                            addressSearchFinished = false
                        }
                    ) {
                        Text(match.address)
                    }
                }

                if (selectedLatitude != null && selectedLongitude != null && addressMatches.isEmpty()) {
                    Text(
                        text = strings.getString(R.string.tp_address_confirmed),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (addressSearchFinished && addressMatches.isEmpty()) {
                    Text(strings.getString(R.string.tp_address_no_results))
                }
                if (allowPhoto) {
                    TextButton(
                        enabled = canEdit,
                        onClick = { activityPhotoPicker.launch(arrayOf("image/*")) }
                    ) {
                        Text(
                            strings.getString(
                                if (photoUri == null) R.string.tp_photo_choose
                                else R.string.tp_photo_change
                            )
                        )
                    }

                    photoUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = strings.getString(R.string.tp_activity_photo_preview),
                            modifier = Modifier.fillMaxWidth().height(112.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                val message = error ?: if (saveState == TripSaveState.ERROR) {
                    strings.getString(R.string.tp_activity_save_error)
                } else {
                    null
                }

                message?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canEdit && title.isNotBlank(),
                onClick = {
                    val selectedDate = parseTripDate(date)

                    error = when {
                        selectedDate == null ->
                            strings.getString(R.string.tp_activity_date_required)

                        departure == null || returnDate == null ->
                            strings.getString(R.string.tp_activity_trip_dates_invalid)

                        selectedDate.isBefore(departure) || selectedDate.isAfter(returnDate) ->
                            strings.getString(R.string.tp_activity_date_range)

                        time.isBlank() ->
                            strings.getString(R.string.tp_activity_time_required)

                        else -> {
                            onAdd(
                                TripActivityEntity(
                                    tripId = trip.id,
                                    title = title.trim(),
                                    date = selectedDate.toString(),
                                    time = time,
                                    place = place.trim().ifBlank { null },
                                    photoUri = photoUri,
                                    latitude = selectedLatitude,
                                    longitude = selectedLongitude,
                                    id = activity?.id ?: 0L
                                )
                            )
                            null
                        }
                    }
                }
            ) {
                Text(
                    when {
                        saveState == TripSaveState.SAVING -> strings.getString(R.string.tp_profile_saving)
                        activity != null -> strings.getString(R.string.tp_save)
                        else -> strings.getString(R.string.tp_add)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = canEdit) {
                Text(strings.getString(R.string.tp_cancel))
            }
        }
    )
}
