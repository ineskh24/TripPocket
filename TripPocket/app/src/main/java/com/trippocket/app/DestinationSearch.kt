package com.trippocket.app

import androidx.compose.ui.platform.LocalResources
import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.text.Normalizer
import java.util.Locale

private fun searchText(value: String): String {
    return Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .trim()
        .lowercase(Locale.ROOT)
}

@Suppress("DiscouragedApi")
internal fun cityPhotoUri(context: Context, photoName: String): String? {
    val packageName = context.packageName
    val resourceId = context.resources.getIdentifier(photoName, "drawable", packageName)
    return if (resourceId == 0) null else "android.resource://$packageName/drawable/$photoName"
}

@Composable
internal fun DestinationSuggestions(
    query: String,
    loadDestinations: suspend () -> List<DestinationSuggestion>,
    onSelect: (DestinationSuggestion, String?) -> Unit
) {
    val strings = LocalResources.current
    val context = LocalContext.current
    var destinations by remember { mutableStateOf(emptyList<DestinationSuggestion>()) }
    var loadFailed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            destinations = loadDestinations()
        } catch (_: SQLiteException) {
            loadFailed = true
        }
    }

    val search = searchText(query)
    if (search.length < 2) return

    if (loadFailed) {
        Text(strings.getString(R.string.tp_catalog_error))
        return
    }

    val locale = strings.configuration.locales[0]
    val matches = destinations.filter { destination ->
        val city = searchText(destination.cityName)
        val country = searchText(destination.countryName)
        val localizedCountry = searchText(destination.localizedCountryName(locale))
        "$city $country".contains(search) || "$city $localizedCountry".contains(search)
    }.take(4)

    matches.forEach { destination ->
        val photo = cityPhotoUri(context, destination.photoName)

        TextButton(onClick = { onSelect(destination, photo) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (photo != null) {
                    AsyncImage(
                        model = photo,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Column {
                    Text(destination.cityName)
                    Text(
                        text = destination.localizedCountryName(locale),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun DestinationSuggestion.localizedCountryName(locale: Locale): String {
    val code = cityId.substringBefore('-').uppercase(Locale.ROOT)
    return Locale.Builder().setRegion(code).build().getDisplayCountry(locale)
        .ifBlank { countryName }
}
