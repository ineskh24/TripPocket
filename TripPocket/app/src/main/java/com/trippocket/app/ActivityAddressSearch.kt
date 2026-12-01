package com.trippocket.app

import android.content.Context
import android.location.Geocoder
import android.net.Uri
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

internal data class ActivityAddressMatch(
    val address: String,
    val latitude: Double,
    val longitude: Double
)

internal suspend fun findActivityAddresses(
    context: Context,
    place: String,
    destination: String,
    locale: Locale
): List<ActivityAddressMatch> = withContext(Dispatchers.IO) {
    val query = listOf(place.trim(), destination.trim())
        .filter { it.isNotEmpty() }
        .joinToString(", ")

    if (query.isBlank()) return@withContext emptyList()

    val androidMatches = findWithAndroid(context, query, locale)
    if (androidMatches.isNotEmpty()) {
        androidMatches
    } else {
        findWithPhoton(query, locale)
    }
}

@Suppress("DEPRECATION")
private fun findWithAndroid(
    context: Context,
    query: String,
    locale: Locale
): List<ActivityAddressMatch> {
    if (!Geocoder.isPresent()) return emptyList()

    return try {
        Geocoder(context.applicationContext, locale)
            .getFromLocationName(query, 4)
            .orEmpty()
            .filter { it.hasLatitude() && it.hasLongitude() }
            .map { address ->
                ActivityAddressMatch(
                    address = address.getAddressLine(0)
                        ?.takeIf { it.isNotBlank() } ?: query,
                    latitude = address.latitude,
                    longitude = address.longitude
                )
            }
            .distinctBy { it.latitude to it.longitude }
    } catch (_: IOException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    }
}

private fun findWithPhoton(
    query: String,
    locale: Locale
): List<ActivityAddressMatch> {
    val uri = Uri.parse("https://photon.komoot.io/api/")
        .buildUpon()
        .appendQueryParameter("q", query)
        .appendQueryParameter("limit", "4")
        .appendQueryParameter("lang", if (locale.language == "fr") "fr" else "en")
        .build()

    val connection = URL(uri.toString()).openConnection() as HttpURLConnection

    return try {
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "TripPocket-Android/1.0")

        if (connection.responseCode != HttpURLConnection.HTTP_OK) return emptyList()

        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use {
            it.readText()
        }
        val features = JSONObject(body).optJSONArray("features") ?: return emptyList()

        buildList {
            for (index in 0 until features.length()) {
                val feature = features.optJSONObject(index) ?: continue
                val geometry = feature.optJSONObject("geometry") ?: continue
                val coordinates = geometry.optJSONArray("coordinates") ?: continue
                val longitude = coordinates.optDouble(0)
                val latitude = coordinates.optDouble(1)

                if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) continue

                val properties = feature.optJSONObject("properties") ?: continue
                val street = listOf(
                    properties.optString("housenumber"),
                    properties.optString("street")
                ).filter { it.isNotBlank() }.joinToString(" ")

                val address = listOf(
                    properties.optString("name"),
                    street,
                    properties.optString("postcode"),
                    properties.optString("city").ifBlank {
                        properties.optString("locality")
                    },
                    properties.optString("country")
                ).filter { it.isNotBlank() }.distinct().joinToString(", ")

                add(ActivityAddressMatch(address.ifBlank { query }, latitude, longitude))
            }
        }.distinctBy { it.latitude to it.longitude }
    } catch (_: IOException) {
        emptyList()
    } catch (_: JSONException) {
        emptyList()
    } finally {
        connection.disconnect()
    }
}