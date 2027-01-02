// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.measurement

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R
import io.github.healthappproject.ui.health.HistoryPeriod
import io.github.healthappproject.ui.health.calendarDate
import io.github.healthappproject.ui.health.calendarMillis
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeasurementCalendar(
    selected: LocalDate,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val first = HistoryPeriod.MONTH.startDate(today)
    val days = first..today
    val selectable = remember(first, today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = calendarDate(utcTimeMillis) in days
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.takeIf { it in days }?.let(::calendarMillis),
        initialDisplayedMonthMillis = calendarMillis(selected.takeIf { it in days } ?: today),
        yearRange = first.year..today.year,
        selectableDates = selectable,
    )
    val date = state.selectedDateMillis?.let(::calendarDate)?.takeIf { it in days }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { date?.let(onSelect) }, enabled = date != null) {
                Text(stringResource(R.string.measurement_select_date))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.measurement_cancel)) } },
    ) {
        DatePicker(
            state,
            modifier = Modifier.verticalScroll(rememberScrollState()),
            title = null,
            headline = null,
            showModeToggle = false,
        )
    }
}
