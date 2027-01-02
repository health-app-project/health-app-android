// SPDX-License-Identifier: AGPL-3.0-only

package io.github.healthappproject.ui.measurement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import io.github.healthappproject.R
import io.github.healthappproject.ui.health.HealthFormat
import io.github.healthappproject.ui.health.MeasurementPoint
import io.github.healthappproject.ui.health.MeasurementValueError
import io.github.healthappproject.ui.health.MetricReading
import io.github.healthappproject.ui.health.parseMeasurement
import io.github.healthappproject.ui.health.rememberHealthFormat
import io.github.healthappproject.ui.theme.AppDimens
import io.github.healthappproject.ui.theme.AppShapes
import io.github.healthappproject.ui.theme.AppTheme
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MeasurementSheet(draft: MeasurementDraft, latest: MeasurementPoint?, actions: MeasurementActions) {
    val format = rememberHealthFormat()
    val editing = draft.original != null
    val saving = draft.saving
    val parsed = draft.metric.parseMeasurement(draft.text, format.decimalSeparator)
    val today = LocalDate.now()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val focus = remember { FocusRequester() }
    var chooseDate by rememberSaveable { mutableStateOf(false) }
    val busy by rememberUpdatedState(saving)
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !busy || it != SheetValue.Hidden },
    )
    ModalBottomSheet(
        onDismissRequest = actions.cancel,
        sheetState = sheet,
        shape = AppShapes.measurementSheet,
        containerColor = AppTheme.colors.surface,
        contentColor = AppTheme.colors.ink,
        scrimColor = AppTheme.colors.scrim,
        dragHandle = null,
    ) {
        if (!editing && !chooseDate) FocusMeasurementField(sheet, focus)
        Column(Modifier.fillMaxWidth().padding(AppDimens.space5)) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppDimens.space3),
            ) {
                MeasurementTitle(draft)
                MeasurementField(draft, latest, format, parsed.error, focus)
                MeasurementDateButton(draft.date, today, format, !saving) {
                    focusManager.clearFocus()
                    keyboard?.hide()
                    chooseDate = true
                }
                draft.error?.let { MeasurementError(stringResource(it)) }
            }
            MeasurementButtons(
                editing,
                saving,
                parsed.value != null,
                onSave = { parsed.value?.let(actions.save) },
                actions = actions,
            )
        }
    }
    if (chooseDate) {
        MeasurementCalendar(draft.date, today, onDismiss = { chooseDate = false }) {
            draft.date = it
            draft.error = null
            chooseDate = false
        }
    }
}

@Composable
private fun MeasurementTitle(draft: MeasurementDraft) {
    val type = requireNotNull(draft.metric.measurement)
    Text(
        stringResource(if (draft.original == null) type.addTitle else type.editTitle),
        modifier = Modifier.semantics { heading() },
        style = AppTheme.typography.headline,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusMeasurementField(sheet: SheetState, focus: FocusRequester) {
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(sheet) {
        snapshotFlow { sheet.isVisible }.first { it }
        focus.requestFocus()
        keyboard?.show()
    }
}

@Composable
private fun MeasurementField(
    draft: MeasurementDraft,
    latest: MeasurementPoint?,
    format: HealthFormat,
    error: MeasurementValueError?,
    focus: FocusRequester,
) {
    val metric = draft.metric
    val limits = requireNotNull(metric.measurement).limits
    val unit = stringResource(requireNotNull(metric.unit.label))
    OutlinedTextField(
        value = draft.text,
        onValueChange = {
            draft.text = it
            draft.error = null
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        enabled = !draft.saving,
        singleLine = true,
        label = { Text(stringResource(metric.title)) },
        suffix = { Text(unit, color = AppTheme.colors.inkMuted) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (metric.unit.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
        ),
        textStyle = AppTheme.typography.headline,
        shape = AppShapes.medium,
        isError = error != null,
        supportingText = {
            when (error) {
                MeasurementValueError.LIMITS -> MeasurementError(
                    stringResource(
                        R.string.measurement_limits,
                        format.whole(limits.first),
                        format.whole(limits.last),
                        unit,
                    ),
                )

                MeasurementValueError.FORMAT -> MeasurementError(stringResource(R.string.measurement_format))

                null -> if (latest != null && draft.original == null) {
                    val reading = MetricReading(metric, format.number(latest.record.value, metric.unit))
                    Text(
                        stringResource(R.string.measurement_latest, reading.valueWithUnit()),
                        style = AppTheme.typography.bodySm,
                        color = AppTheme.colors.inkMuted,
                    )
                }
            }
        },
    )
}

@Composable
private fun MeasurementDateButton(
    date: LocalDate,
    today: LocalDate,
    format: HealthFormat,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    Column {
        Text(stringResource(R.string.measurement_date), style = AppTheme.typography.label)
        OutlinedButton(
            onClick = onSelect,
            modifier = Modifier.fillMaxWidth().heightIn(min = AppDimens.sizeButton),
            enabled = enabled,
            shape = AppShapes.medium,
        ) {
            val label = if (date == today) stringResource(R.string.today_title) else format.day(date, today)
            Text(label, Modifier.weight(1f), color = AppTheme.colors.ink, style = AppTheme.typography.body)
            Icon(
                painterResource(R.drawable.ic_down),
                contentDescription = null,
                modifier = Modifier.size(AppDimens.sizeIcon),
            )
        }
    }
}

@Composable
private fun MeasurementButtons(
    editing: Boolean,
    saving: Boolean,
    valid: Boolean,
    onSave: () -> Unit,
    actions: MeasurementActions,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth().padding(top = AppDimens.space3).heightIn(min = AppDimens.sizeButton),
            enabled = valid && !saving,
        ) {
            Text(stringResource(R.string.measurement_save))
        }
        FlowRow(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = actions.cancel,
                enabled = !saving,
            ) { Text(stringResource(R.string.measurement_cancel)) }
            if (editing) {
                TextButton(
                    onClick = actions.delete,
                    enabled = !saving,
                ) { Text(stringResource(R.string.measurement_delete)) }
            }
        }
    }
}

@Composable
private fun MeasurementError(message: String) {
    Row(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(AppDimens.space1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_error),
            contentDescription = null,
            modifier = Modifier.size(AppDimens.sizeIcon),
            tint = AppTheme.colors.error,
        )
        Text(message, style = AppTheme.typography.bodySm, color = AppTheme.colors.error)
    }
}
