package com.trippocket.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

@Composable
internal fun TripPocketBrand(onLogin: Boolean) {
    val tripColor = if (isSystemInDarkTheme()) Color.White else Color.Black
    val pocketColor = MaterialTheme.colorScheme.primary

    val wordmark = buildAnnotatedString {
        withStyle(SpanStyle(color = tripColor)) {
            append("Trip")
        }
        withStyle(SpanStyle(color = pocketColor)) {
            append("Pocket")
        }
    }

    val logo = painterResource(R.drawable.icone_trippocket_voyage_et_aventure)

    if (onLogin) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = logo,
                contentDescription = null,
                modifier = Modifier.size(96.dp)
            )
            Text(
                text = wordmark,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = logo,
                contentDescription = null,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = wordmark,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}