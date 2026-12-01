package com.trippocket.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

internal fun tripPocketLocalizedContext(context: Context): Context {
    val preferences = context.getSharedPreferences("trippocket_settings", Context.MODE_PRIVATE)
    val locale = Locale.forLanguageTag(preferences.getString("language", "fr") ?: "fr")
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(locale)
    return context.createConfigurationContext(configuration)
}

internal fun tripDateFormat(locale: Locale): DateTimeFormatter {
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
}

internal fun tripEuroFormat(locale: Locale): NumberFormat {
    return NumberFormat.getCurrencyInstance(locale).apply {
        currency = Currency.getInstance("EUR")
    }
}

internal fun formatTripEuros(amount: BigDecimal, locale: Locale): String {
    return tripEuroFormat(locale).format(amount)
}

internal fun Resources.expenseCategoryLabel(category: String): String {
    val label = when (category) {
        "Transport" -> R.string.tp_category_transport
        "Hébergement" -> R.string.tp_category_stay
        "Repas" -> R.string.tp_category_meals
        "Activités" -> R.string.tp_category_activities
        "Autre" -> R.string.tp_category_other
        "Santé" -> R.string.tp_category_health
        else -> return category
    }
    return getString(label)
}
