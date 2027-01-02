// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun rememberHealthFormat(): HealthFormat {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { HealthFormat(locale) }
}

internal class HealthFormat(private val locale: Locale) {
    private val date = dateFormat("EEEEMMMMd")
    private val dateWithYear = dateFormat("yEEEEMMMMd")
    private val shortDate = dateFormat("Md")
    private val wholeNumbers = NumberFormat.getIntegerInstance(locale)
    private val decimalNumbers = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 1
    }

    val decimalSeparator: Char = DecimalFormatSymbols.getInstance(locale).decimalSeparator

    fun input(value: Double, unit: MetricUnit): String = NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = false
        maximumFractionDigits = unit.decimalPlaces
    }.format(unit.displayValue(value))

    fun day(value: LocalDate, today: LocalDate = value): String =
        measurementDay(value, today).replaceFirstChar { it.titlecase(locale) }

    fun measurementDay(value: LocalDate, today: LocalDate): String = if (value.year == today.year) {
        date.format(value)
    } else {
        dateWithYear.format(value)
    }

    fun weekday(value: DayOfWeek): String = value.getDisplayName(TextStyle.NARROW_STANDALONE, locale).uppercase(locale)

    fun number(value: Double, unit: MetricUnit): String = when {
        value == 0.0 -> whole(0)
        unit.decimalPlaces > 0 -> decimal(unit.displayValue(value))
        else -> whole(unit.displayValue(value))
    }

    fun monthDay(value: LocalDate): String = shortDate.format(value)

    fun whole(value: Number): String = wholeNumbers.format(value)

    fun decimal(value: Double): String = decimalNumbers.format(value)

    private fun dateFormat(skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
}
