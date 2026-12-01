package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import coil.compose.AsyncImage
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeParseException
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import kotlinx.coroutines.flow.Flow
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import android.content.Context
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.Image
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.ui.draw.paint
import androidx.compose.ui.res.painterResource
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(tripPocketLocalizedContext(newBase))
    }

    private fun changeAppLanguage(language: String) {
        val preferences = getSharedPreferences(
            "trippocket_settings",
            Context.MODE_PRIVATE
        )
        if (preferences.getString("language", "fr") == language) return

        preferences.edit().putString("language", language).apply()
        recreate()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TripPocketTheme {
                var showLaunchImage by remember {
                    mutableStateOf(savedInstanceState == null)
                }

                LaunchedEffect(showLaunchImage) {
                    if (showLaunchImage) {
                        delay(900)
                        showLaunchImage = false
                    }
                }

                if (showLaunchImage) {
                    Image(
                        painter = painterResource(R.drawable.trippocket_launch),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    return@TripPocketTheme
                }
                TripAuthScreen { user ->
                    key(user.uid) {
                        val factory = remember(user.uid) {
                            object : ViewModelProvider.Factory {
                                @Suppress("UNCHECKED_CAST")
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    return TripsViewModel(application, user.uid) as T
                                }
                            }
                        }

                        val viewModel = ViewModelProvider(this@MainActivity, factory)
                            .get("trips-${user.uid}", TripsViewModel::class.java)
                        val trips by viewModel.trips.collectAsState()
                        val saveState by viewModel.saveState.collectAsState()

                        TripNavigation(
                            trips = trips,
                            saveState = saveState,
                            onAdd = viewModel::addTrip,
                            onResetSaveState = viewModel::resetSaveState,
                            viewModel = viewModel,
                            profileUser = user,
                            onSignOut = { FirebaseAuth.getInstance().signOut() },
                            onLanguageChanged = ::changeAppLanguage
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TripsScreen(
    trips: List<TripEntity>,
    saveState: TripSaveState,
    onAdd: (TripEntity) -> Unit,
    onResetSaveState: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    loadDestinations: suspend () -> List<DestinationSuggestion>,
    observeExpenses: (Long) -> Flow<List<TripExpenseEntity>>,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now()

    val ongoingTrips = trips.filter { trip ->
        val departure = parseTripDate(trip.departureDate)
        val returnDate = parseTripDate(trip.returnDate)

        departure != null && returnDate != null &&
                !today.isBefore(departure) && !today.isAfter(returnDate)
    }

    val otherTrips = trips - ongoingTrips.toSet()
    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            showDialog = false
            onResetSaveState()
        }
    }
    val signedInUid = FirebaseAuth.getInstance().currentUser?.uid

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .paint(
                    painter = painterResource(R.drawable.trippocket_home),
                    sizeToIntrinsics = false,
                    contentScale = ContentScale.Crop
                )
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                top = 24.dp,
                end = 20.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TripPocketBrand(onLogin = false)
            }
            item {
                Button(
                    onClick = { showDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.tp_new_trip))
                }
            }

            if (ongoingTrips.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(
                            if (ongoingTrips.size == 1) {
                                R.string.tp_ongoing_trip
                            } else {
                                R.string.tp_ongoing_trips
                            }
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                items(ongoingTrips, key = { it.id }) { trip ->
                    val expensesFlow = remember(trip.id) { observeExpenses(trip.id) }
                    val expenses by expensesFlow.collectAsState(initial = null)

                    ModernTripCard(
                        trip = trip,
                        featured = true,
                        onClick = { onOpenTrip(trip.id) },
                        summary = {
                            OngoingTripBudget(trip = trip, expenses = expenses)
                        }
                    )
                }
            }

            if (otherTrips.isNotEmpty() || trips.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.tp_my_trips),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (trips.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.tp_no_trips),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(otherTrips, key = { it.id }) { trip ->
                ModernTripCard(
                    trip = trip,
                    featured = ongoingTrips.isEmpty() && trip.id == otherTrips.firstOrNull()?.id,
                    onClick = { onOpenTrip(trip.id) }
                )
            }
            if (signedInUid != null) {
                item(key = "shared-trips") {
                    TripInvitations(userUid = signedInUid, homeOnly = true)
                }
            }
        }
    }

    if (showDialog) {
        AddTripDialog(
            saveState = saveState,
            onDismiss = {
                showDialog = false
                onResetSaveState()
            },
            onAdd = onAdd,
            loadDestinations = loadDestinations
        )
    }
}

@Composable
internal fun ModernTripCard(
    trip: TripEntity,
    featured: Boolean,
    onClick: () -> Unit,
    summary: (@Composable () -> Unit)? = null,
    showBudget: Boolean = true
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        if (featured) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    trip.coverUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxWidth().height(184.dp),
                            contentScale = ContentScale.Crop
                        )
                    }

                    TripCardInfo(
                        trip = trip,
                        modifier = Modifier.padding(
                            start = 16.dp,
                            top = 16.dp,
                            end = if (summary != null) 60.dp else 16.dp,
                            bottom = 16.dp
                        ),
                        featured = true,
                        showBudget = showBudget
                    )

                    if (summary != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 60.dp, bottom = 16.dp)
                        ) {
                            summary()
                        }
                    }
                }

                if (summary != null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                            .size(36.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "›",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                trip.coverUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = null,
                        modifier = Modifier.size(96.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                TripCardInfo(
                    trip = trip,
                    showBudget = showBudget,
                    modifier = Modifier
                        .weight(1f)
                        .padding(12.dp),
                    featured = false
                )
            }
        }
    }
}
@Composable
private fun OngoingTripBudget(
    trip: TripEntity,
    expenses: List<TripExpenseEntity>?
) {
    val strings = LocalResources.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (expenses == null) {
                Text(strings.getString(R.string.tp_loading_budget), style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                val spent = expenses.sumOf { BigDecimal.valueOf(it.amountCents, 2) }
                val budget = BigDecimal.valueOf(trip.budgetCents, 2)
                val currency = tripEuroFormat(strings.configuration.locales[0])

                Text(
                    text = strings.getString(R.string.tp_spent_home, currency.format(spent)),
                    style = MaterialTheme.typography.labelMedium
                )

                if (budget.signum() > 0) {
                    val progress = (spent.toDouble() / budget.toDouble())
                        .toFloat()
                        .coerceIn(0f, 1f)

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = if (spent.compareTo(budget) > 0) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
            }
        }
    }
}
@Composable
private fun TripCardInfo(
    trip: TripEntity,
    modifier: Modifier,
    featured: Boolean,
    showBudget: Boolean
) {
    val strings = LocalResources.current
    val formatter = tripDateFormat(strings.configuration.locales[0])
    val departure = parseTripDate(trip.departureDate)?.format(formatter)
        ?: trip.departureDate
    val returnDate = parseTripDate(trip.returnDate)?.format(formatter)
        ?: trip.returnDate
    val budget = tripEuroFormat(strings.configuration.locales[0])
        .format(BigDecimal.valueOf(trip.budgetCents, 2))

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = trip.destination,
            style = if (featured) MaterialTheme.typography.headlineSmall
            else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "$departure — $returnDate",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = strings.getString(R.string.tp_budget_home, budget),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun AddTripDialog(
    saveState: TripSaveState,
    onDismiss: () -> Unit,
    onAdd: (TripEntity) -> Unit,
    loadDestinations: suspend () -> List<DestinationSuggestion>
) {
    val strings = LocalResources.current
    var destination by rememberSaveable { mutableStateOf("") }
    var departure by rememberSaveable { mutableStateOf("") }
    var returnDate by rememberSaveable { mutableStateOf("") }
    var budget by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var coverUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDestination by rememberSaveable { mutableStateOf(false) }
    var suggestedCoverUri by rememberSaveable { mutableStateOf<String?>(null) }

    val canEdit = saveState == TripSaveState.IDLE || saveState == TripSaveState.ERROR
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                coverUri = uri.toString()
                error = null
            } catch (_: SecurityException) {
                error = strings.getString(R.string.tp_cover_access)
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (canEdit) onDismiss() },
        title = { Text(strings.getString(R.string.tp_trip_new)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = destination,
                    onValueChange = {
                        destination = it
                        selectedDestination = false
                        suggestedCoverUri = null
                        error = null
                    },
                    label = { Text(strings.getString(R.string.tp_destination)) },
                    enabled = canEdit,
                    singleLine = true
                )
                if (canEdit && !selectedDestination) {
                    DestinationSuggestions(
                        query = destination,
                        loadDestinations = loadDestinations,
                        onSelect = { result, photo ->
                            destination = "${result.cityName}, ${result.countryName}"
                            suggestedCoverUri = photo
                            selectedDestination = true
                            error = null
                        }
                    )
                }
                TripDateField(
                    label = strings.getString(R.string.tp_departure),
                    value = departure,
                    enabled = canEdit,
                    onDateSelected = { selected ->
                        departure = selected

                        val previousReturn = parseTripDate(returnDate)
                        if (previousReturn != null && previousReturn.isBefore(LocalDate.parse(selected))) {
                            returnDate = ""
                        }

                        error = null
                    }
                )

                TripDateField(
                    label = strings.getString(R.string.tp_return_date),
                    value = returnDate,
                    enabled = canEdit && parseTripDate(departure) != null,
                    onDateSelected = { selected ->
                        returnDate = selected
                        error = null
                    },
                    minDate = parseTripDate(departure)
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = {
                        budget = it
                        error = null
                    },
                    label = { Text(strings.getString(R.string.tp_budget_euros)) },
                    enabled = canEdit,
                    singleLine = true
                )

                TextButton(
                    enabled = canEdit,
                    onClick = { photoPicker.launch(arrayOf("image/*")) }
                ) {
                    Text(if ((coverUri ?: suggestedCoverUri) == null) strings.getString(R.string.tp_photo_choose) else strings.getString(R.string.tp_photo_change))
                }

                (coverUri ?: suggestedCoverUri)?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = strings.getString(R.string.tp_photo_preview),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentScale = ContentScale.Crop
                    )
                }

                val message = error ?: if (saveState == TripSaveState.ERROR) {
                    strings.getString(R.string.tp_trip_save_error)
                } else {
                    null
                }

                if (message != null) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canEdit && destination.isNotBlank(),
                onClick = {
                    val start = parseTripDate(departure)
                    val end = parseTripDate(returnDate)
                    val budgetCents = parseBudgetCents(budget)

                    when {
                        start == null || end == null ->
                            error = strings.getString(R.string.tp_trip_dates_invalid)

                        end.isBefore(start) ->
                            error = strings.getString(R.string.tp_trip_dates_order)

                        budgetCents == null ->
                            error = strings.getString(R.string.tp_trip_budget_invalid)

                        else -> {
                            error = null
                            onAdd(
                                TripEntity(
                                    destination = destination.trim(),
                                    departureDate = start.toString(),
                                    returnDate = end.toString(),
                                    budgetCents = budgetCents,
                                    coverUri = coverUri ?: suggestedCoverUri
                                )
                            )
                        }
                    }
                }
            ) {
                Text(if (saveState == TripSaveState.SAVING) strings.getString(R.string.tp_profile_saving) else strings.getString(R.string.tp_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = canEdit) {
                Text(strings.getString(R.string.tp_cancel))
            }
        }
    )
}

internal fun parseTripDate(input: String): LocalDate? {
    val normalized = input
        .filterNot { it.isWhitespace() || it == '\u200B' }
        .replace(Regex("[\u2010-\u2015\u2212]"), "-")

    val parts = normalized.split("-")
    if (parts.size != 3) return null

    val isoDate = when {
        parts[0].length == 4 -> normalized
        parts[2].length == 4 -> "${parts[2]}-${parts[1]}-${parts[0]}"
        else -> return null
    }

    return try {
        LocalDate.parse(isoDate)
    } catch (_: DateTimeParseException) {
        null
    }
}

internal fun parseBudgetCents(input: String): Long? {
    val text = input.trim()
    if (!text.matches(Regex("[0-9]+([,.][0-9]{1,2})?"))) return null

    return try {
        text.replace(',', '.').toBigDecimal().movePointRight(2).longValueExact()
    } catch (_: ArithmeticException) {
        null
    }
}
