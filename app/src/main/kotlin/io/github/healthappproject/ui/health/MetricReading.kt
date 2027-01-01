// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.health

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.healthappproject.R

internal data class MetricReading(val metric: HealthMetric, val value: String?, val detail: String? = null) {
    @Composable fun unit(): String? = metric.unit.label?.takeIf { value != null }?.let { stringResource(it) }

    @Composable fun valueWithUnit(): String =
        listOfNotNull(value ?: stringResource(R.string.today_no_data), unit()).joinToString(" ")

    @Composable
    fun description(): String = listOfNotNull(stringResource(metric.title), valueWithUnit(), detail)
        .joinToString(", ")
}
