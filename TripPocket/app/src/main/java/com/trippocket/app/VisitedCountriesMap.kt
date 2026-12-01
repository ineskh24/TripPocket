package com.trippocket.app

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOutlineColor
import org.maplibre.android.style.sources.GeoJsonSource
import java.net.URI
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight

private const val COUNTRY_SOURCE = "world-countries"

private const val WORLD_STYLE = """
{
  "version": 8,
  "sources": {},
  "layers": [
    {
      "id": "ocean",
      "type": "background",
      "paint": { "background-color": "#80C5F2" }
    }
  ]
}
"""

@Composable
internal fun VisitedCountriesMap(
    trips: List<TripEntity>,
    viewModel: TripsViewModel
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var catalog by remember(viewModel) {
        mutableStateOf<List<DestinationSuggestion>>(emptyList())
    }
    LaunchedEffect(viewModel) {
        catalog = try {
            viewModel.listDestinations()
        } catch (_: SQLiteException) {
            emptyList()
        }
    }

    val today = LocalDate.now()
    val locale = LocalResources.current.configuration.locales[0]
    val dateFormatter = tripDateFormat(locale)

    val visitsByCountry = remember(trips, catalog, today) {
        trips.mapNotNull { trip ->
            val returnDate = parseTripDate(trip.returnDate) ?: return@mapNotNull null
            if (!returnDate.isBefore(today)) return@mapNotNull null

            val countryCode = destinationCountryCode(trip.destination, catalog)
                ?: return@mapNotNull null

            countryCode to trip
        }
            .sortedByDescending { (_, trip) -> trip.returnDate }
            .groupBy(
                keySelector = { it.first },
                valueTransform = { it.second }
            )
    }

    val visitedCodes = visitsByCountry.keys

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context)
    }
    var visitedLayer by remember(mapView) { mutableStateOf<FillLayer?>(null) }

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
            map.setStyle(Style.Builder().fromJson(WORLD_STYLE)) { style ->
                style.addSource(
                    GeoJsonSource(
                        COUNTRY_SOURCE,
                        URI.create("asset://world_countries.geojson")
                    )
                )

                style.addLayer(
                    FillLayer("all-countries", COUNTRY_SOURCE).withProperties(
                        fillColor("#B9C2CD"),
                        fillOutlineColor("#FFFFFF")
                    )
                )

                val orangeLayer = FillLayer("visited-countries", COUNTRY_SOURCE)
                    .withProperties(
                        fillColor("#FF6201" ),
                        fillOutlineColor("#FFFFFF")
                    )
                orangeLayer.setFilter(noCountryMatch())
                style.addLayer(orangeLayer)
                visitedLayer = orangeLayer

                map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(LatLng(18.0, 8.0), 1.0)
                )
            }
        }

        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(visitedLayer, visitedCodes) {
        val filter = if (visitedCodes.isEmpty()) {
            noCountryMatch()
        } else {
            Expression.any(
                *visitedCodes.map { code ->
                    Expression.eq(Expression.get("ISO_A2_EH"), Expression.literal(code))
                }.toTypedArray()
            )
        }
        visitedLayer?.setFilter(filter)
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.tp_visited_map_title),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )


        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(0.85f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visitsByCountry.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.tp_visited_history_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(visitsByCountry.entries.toList(), key = { it.key }) { (code, visits) ->
                val countryName = Locale.Builder()
                    .setRegion(code)
                    .build()
                    .getDisplayCountry(locale)

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = countryName,
                            style = MaterialTheme.typography.titleMedium
                        )

                        visits.forEach { trip ->
                            val departure = parseTripDate(trip.departureDate)
                                ?.format(dateFormatter) ?: trip.departureDate
                            val returnDate = parseTripDate(trip.returnDate)
                                ?.format(dateFormatter) ?: trip.returnDate

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                trip.coverUri?.let { uri ->
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = trip.destination,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.tp_trip_date_range,
                                            departure,
                                            returnDate
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

private fun noCountryMatch(): Expression =
    Expression.eq(Expression.literal(1), Expression.literal(0))

private val countryCodesByName: Map<String, String> by lazy {
    buildMap {
        for (code in Locale.getISOCountries()) {
            val country = Locale.Builder().setRegion(code).build()
            put(normalizeDestination(country.getDisplayCountry(Locale.FRENCH)), code)
            put(normalizeDestination(country.getDisplayCountry(Locale.ENGLISH)), code)
        }
    }
}

private fun destinationCountryCode(
    destination: String,
    catalog: List<DestinationSuggestion>
): String? {
    val countryName = normalizeDestination(destination.substringAfterLast(','))
    countryCodesByName[countryName]?.let { return it }

    val cityName = normalizeDestination(destination.substringBefore(','))
    return catalog.firstOrNull { normalizeDestination(it.cityName) == cityName }
        ?.cityId
        ?.substringBefore('-')
        ?.uppercase(Locale.ROOT)
}

private fun normalizeDestination(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)