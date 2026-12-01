package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import java.math.BigDecimal
import java.time.LocalDate
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import android.content.Context
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import androidx.compose.material3.FloatingActionButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.compose.material.icons.filled.Map
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.graphics.Color


@Composable
fun TripNavigation(
    trips: List<TripEntity>,
    saveState: TripSaveState,
    onAdd: (TripEntity) -> Unit,
    onResetSaveState: () -> Unit,
    viewModel: TripsViewModel,
    profileUser: FirebaseUser,
    onSignOut: () -> Unit,
    onLanguageChanged: (String) -> Unit
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route

    val mainTabs = listOf(
        Triple("trips", R.string.tp_nav_home, Icons.Filled.Home),
        Triple("notifications", R.string.tp_nav_notifications, Icons.Filled.Notifications),
        Triple("visited-map", R.string.tp_map, Icons.Filled.Map),
        Triple("settings", R.string.tp_nav_profile, Icons.Filled.Person)
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (mainTabs.any { it.first == currentRoute }) {
                NavigationBar(
                    containerColor = Color(0xFFDCEBFF),
                    contentColor = Color(0xFF17365D),
                    tonalElevation = 0.dp
                ) {
                    mainTabs.forEach { (route, labelId, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo("trips") {
                                            this.saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(imageVector = icon, contentDescription = null)
                            },
                            label = { Text(stringResource(labelId)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF124BA4),
                                selectedTextColor = Color(0xFF124BA4),
                                indicatorColor = Color(0xFFBFD9FF),
                                unselectedIconColor = Color(0xFF355578),
                                unselectedTextColor = Color(0xFF355578)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "trips",
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
        ) {
            composable("trips") {
                TripsScreen(
                    trips = trips,
                    saveState = saveState,
                    onAdd = onAdd,
                    onResetSaveState = onResetSaveState,
                    onOpenTrip = { tripId -> navController.navigate("trips/$tripId") },
                    loadDestinations = viewModel::listDestinations,
                    observeExpenses = viewModel::observeExpenses
                )
            }

            composable(
                route = "trips/{tripId}",
                arguments = listOf(navArgument("tripId") { type = NavType.LongType })
            ) { detailEntry ->
                val tripId = detailEntry.arguments?.getLong("tripId")

                TripDetailsScreen(
                    trip = trips.firstOrNull { it.id == tripId },
                    onBack = { navController.popBackStack() },
                    viewModel = viewModel
                )
            }

            composable("notifications") {
                TripReminderInbox(accountId = profileUser.uid)
            }
            composable("visited-map") {
                VisitedCountriesMap(trips = trips, viewModel = viewModel)
            }
            composable("settings") {
                TripSettingsScreen(
                    user = profileUser,
                    onBack = { navController.popBackStack() },
                    onSignOut = onSignOut,
                    onLanguageChanged = onLanguageChanged
                )
            }
        }
    }
}

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TripDetailsScreen(
        trip: TripEntity?,
        onBack: () -> Unit,
        viewModel: TripsViewModel
    ) {
        var selectedTab by rememberSaveable(trip?.id) { mutableIntStateOf(0) }
        var addActivityRequested by rememberSaveable(trip?.id) {
            mutableStateOf(false)
        }

        val tabs = listOf(
            stringResource(R.string.tp_schedule),
            stringResource(R.string.tp_budget),
            stringResource(R.string.tp_map)
        )
        val addActivityLabel = stringResource(R.string.tp_activity_add)
            .removePrefix("+ ")

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (trip != null && selectedTab == 0) {
                    FloatingActionButton(
                        onClick = { addActivityRequested = true },
                        modifier = Modifier.semantics {
                            contentDescription = addActivityLabel
                        },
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
                        Text(trip?.destination ?: stringResource(R.string.tp_trip_details))
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.tp_back)
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (trip == null) {
                Text(
                    text = stringResource(R.string.tp_trip_unavailable),
                    modifier = Modifier.padding(innerPadding).padding(16.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title) }
                            )
                        }
                    }

                    key(selectedTab) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                                .padding(bottom = if (selectedTab == 0) 72.dp else 0.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            when (selectedTab) {
                                0 -> {
                                    TripOverview(trip)
                                    TripProgram(
                                        trip = trip,
                                        viewModel = viewModel,
                                        addActivityRequested = addActivityRequested,
                                        onAddActivityRequestHandled = {
                                            addActivityRequested = false
                                        }
                                    )
                                }

                                1 -> TripBudget(trip = trip, viewModel = viewModel)
                                2 -> TripMap(trip = trip, viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    internal fun TripOverview(
        trip: TripEntity,
        showBudget: Boolean = true
    ) {
        val strings = LocalResources.current
        val departure = LocalDate.parse(trip.departureDate)
            .format(tripDateFormat(strings.configuration.locales[0]))
        val returnDate = LocalDate.parse(trip.returnDate)
            .format(tripDateFormat(strings.configuration.locales[0]))
        val budget = tripEuroFormat(strings.configuration.locales[0])
            .format(BigDecimal.valueOf(trip.budgetCents, 2))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            trip.coverUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = strings.getString(
                        R.string.tp_cover_description,
                        trip.destination
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.getString(R.string.tp_trip_dates),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = strings.getString(R.string.tp_trip_date_range, departure, returnDate),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = strings.getString(R.string.tp_budget_planned, budget),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun TripSettingsScreen(
        user: FirebaseUser,
        onBack: () -> Unit,
        onSignOut: () -> Unit,
        onLanguageChanged: (String) -> Unit
    ) {
        val context = LocalContext.current
        val preferences = remember(context) {
            context.getSharedPreferences("trippocket_profiles", Context.MODE_PRIVATE)
        }
        val phoneKey = "phone_${user.uid}"
        val nameRequiredMessage = stringResource(R.string.tp_profile_name_required)
        val profileSaveErrorMessage = stringResource(R.string.tp_profile_save_error)
        val clipboard = LocalClipboardManager.current
        var friendIdCopied by remember(user.uid) { mutableStateOf(false) }
        var name by rememberSaveable(user.uid) {
            mutableStateOf(user.displayName.orEmpty())
        }
        var phone by rememberSaveable(user.uid) {
            mutableStateOf(preferences.getString(phoneKey, "").orEmpty())
        }
        var saving by remember(user.uid) { mutableStateOf(false) }
        var saved by remember(user.uid) { mutableStateOf(false) }
        var error by remember(user.uid) { mutableStateOf<String?>(null) }
        var showLanguageDialog by rememberSaveable(user.uid) {
            mutableStateOf(false)
        }
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.tp_settings)) },
                    navigationIcon = {
                        IconButton(onClick = onBack, enabled = !saving) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.tp_back)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(R.string.tp_profile),
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        saved = false
                        error = null
                    },
                    label = { Text(stringResource(R.string.tp_profile_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true
                )

                Text(
                    stringResource(R.string.tp_profile_email),
                    style = MaterialTheme.typography.labelLarge
                )
                Text(user.email.orEmpty(), style = MaterialTheme.typography.bodyLarge)

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        saved = false
                        error = null
                    },
                    label = { Text(stringResource(R.string.tp_profile_phone)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    singleLine = true
                )

                Button(
                    enabled = !saving,
                    onClick = {
                        val updatedName = name.trim()
                        val updatedPhone = phone.trim()

                        error = null
                        saved = false

                        if (updatedName.isBlank()) {
                            error = nameRequiredMessage
                        } else {
                            saving = true
                            val update = userProfileChangeRequest {
                                displayName = updatedName
                            }

                            user.updateProfile(update).addOnCompleteListener { task ->
                                saving = false

                                if (task.isSuccessful) {
                                    preferences.edit().putString(phoneKey, updatedPhone).apply()
                                    name = updatedName
                                    phone = updatedPhone
                                    saved = true
                                } else {
                                    error = profileSaveErrorMessage
                                }
                            }
                        }
                    }
                ) {
                    Text(stringResource(if (saving) R.string.tp_profile_saving else R.string.tp_profile_save))
                }

                if (saved) {
                    Text(
                        stringResource(R.string.tp_profile_saved),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    onClick = { showLanguageDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = null
                    )
                    Text(
                        text = stringResource(R.string.tp_language),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.tp_friend_id),
                    style = MaterialTheme.typography.titleMedium
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    onClick = {
                        clipboard.setText(AnnotatedString(user.uid))
                        friendIdCopied = true
                    }
                ) {
                    Text(stringResource(R.string.tp_friend_id_copy))
                }

                if (friendIdCopied) {
                    Text(
                        text = stringResource(R.string.tp_friend_id_copied),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TripInvitations(userUid = user.uid)

                FilledTonalButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !saving,
                    onClick = onSignOut,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text(stringResource(R.string.tp_sign_out))
                }
            }
        }
        if (showLanguageDialog) {
            AlertDialog(
                onDismissRequest = { showLanguageDialog = false },
                title = { Text(stringResource(R.string.tp_language)) },
                text = {
                    Column {
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showLanguageDialog = false
                                onLanguageChanged("fr")
                            }
                        ) {
                            Text("Français")
                        }

                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                showLanguageDialog = false
                                onLanguageChanged("en")
                            }
                        ) {
                            Text("English")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showLanguageDialog = false }) {
                        Text(stringResource(R.string.tp_cancel))
                    }
                }
            )
        }
    }

