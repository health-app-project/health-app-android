// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.annotation.StringRes
import io.github.healthappproject.R
import java.time.LocalDate

private const val WEEK_DAYS = 7
private const val MONTH_DAYS = 30

internal enum class HistoryPeriod(val days: Int, @param:StringRes val label: Int) {
    WEEK(WEEK_DAYS, R.string.history_week),
    MONTH(MONTH_DAYS, R.string.history_month),
    ;

    fun startDate(today: LocalDate): LocalDate = today.minusDays(days - 1L)

    fun dates(today: LocalDate): List<LocalDate> = List(days) { startDate(today).plusDays(it.toLong()) }
}
