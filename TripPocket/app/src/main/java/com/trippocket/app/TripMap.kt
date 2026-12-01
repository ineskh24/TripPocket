package com.trippocket.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private const val TRIP_MAP_STYLE = "https://tiles.openfreemap.org/styles/liberty"

@Composable
@Suppress("DEPRECATION")
internal fun TripMap(
    trip: TripEntity,
    viewModel: TripsViewModel? = null,
    sharedActivities: List<TripActivityEntity> = emptyList()
) {
    val context = LocalContext.current
    val locale = LocalResources.current.configuration.locales[0]
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val activities = if (viewModel != null) {
        val flow = remember(trip.id, viewModel) {
            viewModel.observeActivities(trip.id)
        }
        flow.collectAsState(initial = emptyList()).value
    } else {
        sharedActivities
    }

    val places = if (viewModel != null) {
        val flow = remember(trip.id, viewModel) {
            viewModel.observePlaces(trip.id)
        }
        flow.collectAsState(initial = emptyList()).value
    } else {
        emptyList<TripPlaceEntity>()
    }
    val pins = remember(activities, places) {
        val activityPins = activities.mapNotNull { activity ->
            val latitude = activity.latitude ?: return@mapNotNull null
            val longitude = activity.longitude ?: return@mapNotNull null

            MarkerOptions()
                .position(LatLng(latitude, longitude))
                .title(activity.title)
                .snippet(activity.place)
        }

        val placePins = places.map { place ->
            MarkerOptions()
                .position(LatLng(place.latitude, place.longitude))
                .title(place.name)
        }

        activityPins + placePins
    }

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context)
    }

    var readyMap by remember(mapView) { mutableStateOf<MapLibreMap?>(null) }
    var destinationCenter by remember(trip.id) { mutableStateOf<LatLng?>(null) }

    DisposableEffect(mapView, lifecycle) {
        mapView.onCreate(null)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }

        lifecycle.addObserver(observer)
        mapView.getMapAsync { map ->
            map.setStyle(Style.Builder().fromUri(TRIP_MAP_STYLE)) {
                readyMap = map
            }
        }

        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                mapView.onPause()
            }
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                mapView.onStop()
            }
            mapView.onDestroy()
        }
    }

    LaunchedEffect(trip.destination, locale, pins.isEmpty()) {
        if (pins.isEmpty()) {
            destinationCenter = findActivityAddresses(
                context = context,
                place = "",
                destination = trip.destination,
                locale = locale
            ).firstOrNull()?.let { match ->
                LatLng(match.latitude, match.longitude)
            }
        }
    }

    LaunchedEffect(readyMap, pins, destinationCenter) {
        val map = readyMap ?: return@LaunchedEffect
        map.clear()
        pins.forEach { map.addMarker(it) }

        val positions = pins.map { it.position }.distinct()
        when {
            positions.size > 1 -> {
                val bounds = LatLngBounds.Builder()
                positions.forEach { bounds.include(it) }
                map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), 72))
            }

            positions.size == 1 -> {
                map.moveCamera(CameraUpdateFactory.newLatLngZoom(positions.first(), 14.0))
            }

            else -> {
                destinationCenter?.let {
                    map.moveCamera(CameraUpdateFactory.newLatLngZoom(it, 12.0))
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
        )

        if (pins.isEmpty()) {
            Text(stringResource(R.string.tp_map_empty))
        }

        if (viewModel != null) {
            TripPlaces(trip = trip, viewModel = viewModel)
        }
}}