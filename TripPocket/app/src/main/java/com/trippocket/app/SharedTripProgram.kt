package com.trippocket.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.runtime.mutableIntStateOf
import android.database.sqlite.SQLiteException
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.auth.FirebaseAuth

private data class SharedActivity(
    val documentId: String,
    val activity: TripActivityEntity
)

@Composable
internal fun SharedTripProgramButton(
    label: String? = null,
    findSharedTripId: () -> String?
) {
    var openTripId by rememberSaveable { mutableStateOf<String?>(null) }
    var missingTrip by rememberSaveable { mutableStateOf(false) }

    val openProgram: () -> Unit = {
        val id = findSharedTripId()
        missingTrip = id == null
        openTripId = id
    }

    if (label == null) {
        OutlinedButton(onClick = openProgram) {
            Text(stringResource(R.string.tp_shared_program))
        }
    } else {
        SharedTripHomeCard(
            tripId = findSharedTripId(),
            fallbackTitle = label,
            onClick = openProgram
        )
    }

    if (missingTrip) {
        Text(stringResource(R.string.tp_publish_invite_first))
    }

    openTripId?.let { id ->
        SharedTripProgramDialog(
            tripId = id,
            onClose = { openTripId = null }
        )
    }
}
@Composable
private fun SharedTripHomeCard(
    tripId: String?,
    fallbackTitle: String,
    onClick: () -> Unit
) {
    var trip by remember(tripId) { mutableStateOf<TripEntity?>(null) }

    DisposableEffect(tripId) {
        val listener = tripId?.let { id ->
            FirebaseFirestore.getInstance()
                .collection("sharedTrips")
                .document(id)
                .addSnapshotListener { snapshot, error ->
                    val departure = snapshot?.getString("departureDate")
                    val returnDate = snapshot?.getString("returnDate")

                    trip = if (error == null && departure != null && returnDate != null) {
                        TripEntity(
                            destination = snapshot.getString("title") ?: fallbackTitle,
                            departureDate = departure,
                            returnDate = returnDate,
                            budgetCents = 0L
                        )
                    } else {
                        null
                    }
                }
        }

        onDispose { listener?.remove() }
    }

    val loadedTrip = trip
    val coverUri = sharedTripCover(loadedTrip?.destination)
    if (loadedTrip == null) {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(fallbackTitle, modifier = Modifier.padding(16.dp))
        }
    } else {
        ModernTripCard(
            trip = loadedTrip.copy(coverUri = coverUri),
            featured = false,
            onClick = onClick,
            showBudget = false
        )
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SharedTripProgramDialog(
    tripId: String,
    onClose: () -> Unit
) {
    val tripDocument = remember(tripId) {
        FirebaseFirestore.getInstance().collection("sharedTrips").document(tripId)
    }
    val activitiesCollection = remember(tripDocument) {
        tripDocument.collection("activities")
    }

    var trip by remember(tripId) { mutableStateOf<TripEntity?>(null) }
    var published by remember(tripId) { mutableStateOf(false) }
    var tripError by remember(tripId) { mutableStateOf(false) }
    var activitiesError by remember(tripId) { mutableStateOf(false) }
    var activities by remember(tripId) {
        mutableStateOf<List<SharedActivity>?>(null)
    }

    var editorOpen by rememberSaveable(tripId) { mutableStateOf(false) }
    var editingId by rememberSaveable(tripId) { mutableStateOf<String?>(null) }
    var saveState by remember(tripId) { mutableStateOf(TripSaveState.IDLE) }

    DisposableEffect(tripDocument, activitiesCollection) {
        val tripListener = tripDocument.addSnapshotListener { snapshot, error ->
            val destination = snapshot?.getString("title")
            val departure = snapshot?.getString("departureDate")
            val returnDate = snapshot?.getString("returnDate")

            tripError = error != null ||
                    (snapshot != null &&
                            (destination == null || departure == null || returnDate == null))

            trip = if (destination != null && departure != null && returnDate != null) {
                TripEntity(
                    destination = destination,
                    departureDate = departure,
                    returnDate = returnDate,
                    budgetCents = 0L
                )
            } else {
                null
            }
            published = snapshot?.getBoolean("programPublished") == true
        }

        val activitiesListener = activitiesCollection.addSnapshotListener { snapshot, error ->
            activitiesError = error != null
            activities = snapshot?.documents?.mapNotNull { document ->
                val title = document.getString("title") ?: return@mapNotNull null
                val date = document.getString("date") ?: return@mapNotNull null
                val time = document.getString("time") ?: return@mapNotNull null

                SharedActivity(
                    documentId = document.id,
                    activity = TripActivityEntity(
                        tripId = 0L,
                        title = title,
                        date = date,
                        time = time,
                        place = document.getString("place"),
                        latitude = document.getDouble("latitude"),
                        longitude = document.getDouble("longitude")
                    )
                )
            }?.sortedWith(
                compareBy({ it.activity.date }, { it.activity.time }, { it.documentId })
            )
        }

        onDispose {
            tripListener.remove()
            activitiesListener.remove()
        }
    }

    val loadedTrip = trip
    val coverUri = sharedTripCover(loadedTrip?.destination)
    val loadedActivities = activities
    val saving = saveState == TripSaveState.SAVING
    var selectedActivityId by rememberSaveable(tripId) {
        mutableStateOf<String?>(null)
    }
    var selectedTab by rememberSaveable(tripId) { mutableIntStateOf(0) }
    val locale = LocalResources.current.configuration.locales[0]
    val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
        .withLocale(locale)
    val addLabel = stringResource(R.string.tp_activity_add).removePrefix("+ ")

    Dialog(
        onDismissRequest = { if (!saving) onClose() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            floatingActionButton = {
                if (selectedTab == 0 && loadedTrip != null && published && !tripError && !activitiesError) {
                    FloatingActionButton(
                        onClick = {
                            selectedActivityId = null
                            editingId = null
                            saveState = TripSaveState.IDLE
                            editorOpen = true
                        },
                        modifier = Modifier.semantics { contentDescription = addLabel },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text("+", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(loadedTrip?.destination ?: stringResource(R.string.tp_shared_program))
                    },
                    navigationIcon = {
                        IconButton(onClick = onClose, enabled = !saving) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.tp_back)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                contentPadding = PaddingValues(bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "shared-tabs") {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(stringResource(R.string.tp_schedule)) }
                        )

                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(stringResource(R.string.tp_map)) }
                        )
                    }
                }
                when {
                    tripError || activitiesError -> item {
                        Text(
                            text = stringResource(R.string.tp_shared_load_error),
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    loadedTrip == null -> item {
                        Text(stringResource(R.string.tp_shared_loading))
                    }

                    !published -> item {
                        Text(stringResource(R.string.tp_shared_not_published))
                    }

                    loadedActivities == null -> item {
                        Text(stringResource(R.string.tp_shared_loading))
                    }
                    selectedTab == 1 -> item(key = "shared-map") {
                        TripMap(
                            trip = loadedTrip,
                            sharedActivities = loadedActivities.map { it.activity }
                        )
                    }
                    else -> {
                        item(key = "shared-trip-overview") {
                            TripOverview(
                                trip = loadedTrip.copy(coverUri = coverUri),
                                showBudget = false
                            )
                        }
                        if (loadedActivities.isEmpty()) {
                            item { Text(stringResource(R.string.tp_activity_empty)) }
                        }

                        loadedActivities.groupBy { it.activity.date }.forEach { (date, entries) ->
                            item(key = "day-$date") {
                                val formattedDate = parseTripDate(date)?.format(dateFormatter) ?: date
                                Text(
                                    text = formattedDate.replaceFirstChar { it.titlecase(locale) },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            item(key = "activities-$date") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    entries.forEachIndexed { index, entry ->
                                        ProgramActivityRow(
                                            activity = entry.activity,
                                            connectAbove = index > 0,
                                            connectBelow = index < entries.lastIndex,
                                            onClick = { selectedActivityId = entry.documentId }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val selectedEntry = loadedActivities
        ?.firstOrNull { it.documentId == selectedActivityId }

    if (loadedTrip != null && selectedEntry != null) {
        ActivityActionsDialog(
            trip = loadedTrip,
            activity = selectedEntry.activity,
            onDismiss = { selectedActivityId = null },
            onEdit = {
                selectedActivityId = null
                editingId = selectedEntry.documentId
                saveState = TripSaveState.IDLE
                editorOpen = true
            },
            allowReminder = false
        )
    }

    val editingActivity = loadedActivities
        ?.firstOrNull { it.documentId == editingId }
        ?.activity

    if (editorOpen && loadedTrip != null && (editingId == null || editingActivity != null)) {
        AddActivityDialog(
            trip = loadedTrip,
            activity = editingActivity,
            saveState = saveState,
            onDismiss = {
                editorOpen = false
                editingId = null
                saveState = TripSaveState.IDLE
            },
            onAdd = { activity ->
                if (saveState != TripSaveState.SAVING) {
                    saveState = TripSaveState.SAVING
                    val fields = mapOf(
                        "title" to activity.title,
                        "date" to activity.date,
                        "time" to activity.time,
                        "place" to activity.place,
                        "latitude" to activity.latitude,
                        "longitude" to activity.longitude
                    )
                    val id = editingId
                    val write = if (id == null) {
                        activitiesCollection.document().set(fields)
                    } else {
                        activitiesCollection.document(id).update(fields)
                    }

                    write.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            editorOpen = false
                            editingId = null
                            saveState = TripSaveState.IDLE
                        } else {
                            saveState = TripSaveState.ERROR
                        }
                    }
                }
            },
            allowPhoto = false
        )
    }
}
@Composable
private fun sharedTripCover(destination: String?): String? {
    val context = LocalContext.current
    val accountId = FirebaseAuth.getInstance().currentUser?.uid
    var coverUri by remember(accountId, destination) {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(accountId, destination) {
        val city = destination?.substringBefore(',')?.trim()

        if (accountId != null && !city.isNullOrEmpty()) {
            coverUri = try {
                val match = TripDatabase.getInstance(context, accountId)
                    .cityDao()
                    .listDestinations()
                    .firstOrNull { it.cityName.equals(city, ignoreCase = true) }

                match?.let { cityPhotoUri(context, it.photoName) }
            } catch (_: SQLiteException) {
                null
            }
        }
    }

    return coverUri
}