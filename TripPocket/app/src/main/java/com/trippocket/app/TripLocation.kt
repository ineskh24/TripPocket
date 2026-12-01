package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal

@Composable
fun TripLocation(onPositionChanged: (Double?, Double?) -> Unit) {
    val strings = LocalResources.current
    val context = LocalContext.current
    val locationManager = remember(context) {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var request by remember { mutableStateOf<CancellationSignal?>(null) }

    DisposableEffect(Unit) {
        onDispose { request?.cancel() }
    }

    fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED
    }

    fun readLocation() {
        onPositionChanged(null, null)
        val precise = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val approximate = hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)

        if (!precise && !approximate) {
            message = strings.getString(R.string.tp_location_permission)
            return
        }

        val providers = if (precise) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER)
        }
        val provider = providers.firstOrNull { locationManager.isProviderEnabled(it) }

        if (provider == null) {
            message = strings.getString(R.string.tp_location_no_provider)
            return
        }

        val signal = CancellationSignal()
        request = signal
        message = null

        try {
            LocationManagerCompat.getCurrentLocation(
                locationManager,
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (request === signal) {
                    request = null
                    onPositionChanged(location?.latitude, location?.longitude)
                    message = if (location == null) {
                        strings.getString(R.string.tp_location_unavailable)
                    } else {
                        strings.getString(
                            R.string.tp_coordinates,
                            location.latitude,
                            location.longitude
                        )
                    }
                }
            }
        } catch (_: SecurityException) {
            request = null
            message = strings.getString(R.string.tp_location_permission_lost)
        } catch (_: IllegalArgumentException) {
            request = null
            message = strings.getString(R.string.tp_location_provider_lost)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        readLocation()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(strings.getString(R.string.tp_places), style = MaterialTheme.typography.titleLarge)

        Button(
            enabled = request == null,
            onClick = {
                if (
                    hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) ||
                    hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                ) {
                    readLocation()
                } else {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
        ) {
            Text(if (request == null) strings.getString(R.string.tp_location_current) else strings.getString(R.string.tp_location_searching))
        }

        message?.let { Text(it) }
    }
}
