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
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

@Composable
fun TripPlaces(trip: TripEntity, viewModel: TripsViewModel) {
    val strings = LocalResources.current
    val context = LocalContext.current
    val placesFlow = remember(trip.id, viewModel) {
        viewModel.observePlaces(trip.id)
    }
    val places by placesFlow.collectAsState(initial = emptyList())
    val saveState by viewModel.placeSaveState.collectAsState()

    var latitude by rememberSaveable(trip.id) { mutableStateOf<Double?>(null) }
    var longitude by rememberSaveable(trip.id) { mutableStateOf<Double?>(null) }
    var showDialog by rememberSaveable(trip.id) { mutableStateOf(false) }
    var name by rememberSaveable(trip.id) { mutableStateOf("") }

    val currentLatitude = latitude
    val currentLongitude = longitude
    val canEdit = saveState == TripSaveState.IDLE || saveState == TripSaveState.ERROR

    LaunchedEffect(saveState) {
        if (saveState == TripSaveState.SAVED) {
            showDialog = false
            name = ""
            viewModel.resetPlaceSaveState()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TripLocation { newLatitude, newLongitude ->
            latitude = newLatitude
            longitude = newLongitude
        }

        if (currentLatitude != null && currentLongitude != null) {
            Button(
                enabled = canEdit,
                onClick = {
                    viewModel.resetPlaceSaveState()
                    name = ""
                    showDialog = true
                }
            ) {
                Text(strings.getString(R.string.tp_place_save_position))
            }
        }

        if (places.isEmpty()) {
            Text(strings.getString(R.string.tp_place_empty))
        }

        places.forEach { place ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        strings.getString(
                            R.string.tp_coordinates,
                            place.latitude,
                            place.longitude
                        )
                    )

                    TextButton(
                        onClick = {
                            val coordinates = "${place.latitude},${place.longitude}"
                            val query = Uri.encode("$coordinates(${place.name})")
                            val mapUri = Uri.parse("geo:0,0?q=$query")

                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, mapUri))
                            } catch (_: ActivityNotFoundException) {
                                val webUri = Uri.parse(
                                    "https://www.google.com/maps/search/?api=1&query=" +
                                            Uri.encode(coordinates)
                                )

                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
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
            }
        }
    }

    if (showDialog && currentLatitude != null && currentLongitude != null) {
        val dismiss: () -> Unit = {
            if (canEdit) {
                showDialog = false
                viewModel.resetPlaceSaveState()
            }
        }

        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(strings.getString(R.string.tp_place_new)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.getString(R.string.tp_place_name)) },
                        enabled = canEdit,
                        singleLine = true
                    )
                    if (saveState == TripSaveState.ERROR) {
                        Text(
                            strings.getString(R.string.tp_place_save_error),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = canEdit && name.isNotBlank(),
                    onClick = {
                        viewModel.addPlace(
                            TripPlaceEntity(
                                tripId = trip.id,
                                name = name.trim(),
                                latitude = currentLatitude,
                                longitude = currentLongitude
                            )
                        )
                    }
                ) {
                    Text(
                        if (saveState == TripSaveState.SAVING) strings.getString(R.string.tp_profile_saving)
                        else strings.getString(R.string.tp_save)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = dismiss, enabled = canEdit) {
                    Text(strings.getString(R.string.tp_cancel))
                }
            }
        )
    }
}
