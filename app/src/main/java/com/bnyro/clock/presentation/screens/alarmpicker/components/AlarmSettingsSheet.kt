package com.bnyro.clock.presentation.screens.alarmpicker.components
import com.bnyro.clock.ui.theme.resolveLabelColor
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bnyro.clock.R
import com.bnyro.clock.domain.model.Alarm
import com.bnyro.clock.domain.model.PickerStyle
import com.bnyro.clock.presentation.components.ClockTimePicker
import com.bnyro.clock.presentation.components.DialogButton
import com.bnyro.clock.presentation.components.DialogButtonStyle
import com.bnyro.clock.presentation.components.LabelColorPreference
import com.bnyro.clock.presentation.components.ScrollPickerDialog
import com.bnyro.clock.presentation.components.SwitchItem
import com.bnyro.clock.presentation.components.SwitchWithDivider
import com.bnyro.clock.presentation.features.RingtonePickerDialog
import com.bnyro.clock.presentation.features.VibrationPatternPickerDialog
import com.bnyro.clock.presentation.screens.alarm.components.AlarmTimePicker
import com.bnyro.clock.presentation.screens.alarm.components.ScrollAlarmTimePicker
import com.bnyro.clock.util.Preferences
import com.bnyro.clock.util.TimeHelper

@Composable
fun AlarmPicker(
    currentAlarm: Alarm,
    advanced: Boolean,
    onSave: (Alarm) -> Unit,
    onDelete: ((Alarm) -> Unit)? = null,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var showRingtoneDialog by remember { mutableStateOf(false) }
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showVibrationDialog by remember { mutableStateOf(false) }
    var wannadeletequestion by remember { mutableStateOf(false) }

    var labelColor by remember { mutableIntStateOf(currentAlarm.labelColor) }
    var label by remember { mutableStateOf(currentAlarm.label ?: "") }

    val isNewAlarm = currentAlarm.id == 0L
    val chosenDays = remember {
        (if (isNewAlarm) listOf(0, 1, 2, 3, 4, 5, 6) else currentAlarm.days).toMutableStateList()
    }
    var vibrationEnabled by remember {
        mutableStateOf(currentAlarm.vibrate)
    }
    var vibrationPattern by remember {
        mutableStateOf(currentAlarm.vibrationPattern)
    }
    var vibrationPatternName by remember {
        mutableStateOf(currentAlarm.vibrationPatternName)
    }
    val defaultSoundUri = remember {
        Preferences.instance.getString(Preferences.defaultAlarmSoundUriKey, null)
    }
    val defaultSoundName = remember {
        Preferences.instance.getString(Preferences.defaultAlarmSoundNameKey, null)
    }
    var soundName by remember {
        mutableStateOf(currentAlarm.soundName ?: if (isNewAlarm) defaultSoundName else null)
    }
    var soundUri by remember {
        mutableStateOf(currentAlarm.soundUri ?: if (isNewAlarm) defaultSoundUri else null)
    }
    val displaySoundName = soundName ?: defaultSoundName ?: stringResource(R.string.default_sound)

    var startDate by remember { mutableLongStateOf(currentAlarm.startDate) }
    var repeatDuration by remember { mutableStateOf(currentAlarm.repeatDuration) }
    var repeatDurationUnit by remember { mutableStateOf(currentAlarm.repeatDurationUnit) }
    var repeatInterval by remember { mutableIntStateOf(currentAlarm.repeatInterval) }
    var repeatUnit by remember { mutableStateOf(currentAlarm.repeatUnit) }
    var repeatAnchor by remember { mutableStateOf(currentAlarm.repeatAnchor) }
    var endDate by remember { mutableStateOf(currentAlarm.endDate) }
    var endOccurrences by remember { mutableStateOf(currentAlarm.endOccurrences) }

    var snoozeMinutes by remember { mutableIntStateOf(currentAlarm.snoozeMinutes) }
    var snoozeEnabled by remember { mutableStateOf(currentAlarm.snoozeEnabled) }
    var soundEnabled by remember { mutableStateOf(currentAlarm.soundEnabled) }
    var autoSnoozeEnabled by remember { mutableStateOf(currentAlarm.autoSnoozeEnabled) }

    val initialTime = remember { TimeHelper.millisToTime(currentAlarm.time) }
    var hours by remember { mutableIntStateOf(initialTime.hours) }
    var minutes by remember { mutableIntStateOf(initialTime.minutes) }

    val scrollState = rememberScrollState()

    val pickerStyle = remember {
        PickerStyle.valueOf(
            Preferences.instance.getString(
                Preferences.alarmPickerStyleKey,
                PickerStyle.WHEEL.name
            ) ?: PickerStyle.WHEEL.name
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 8.dp, vertical = 16.dp)
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            when (pickerStyle) {
                PickerStyle.WHEEL -> ScrollAlarmTimePicker(
                    initialHours = hours,
                    initialMinutes = minutes,
                    onHoursChanged = { hours = it },
                    onMinutesChanged = { minutes = it }
                )

                PickerStyle.NUMBER_PAD -> AlarmTimePicker(
                    initialHours = hours,
                    initialMinutes = minutes,
                    isEditing = currentAlarm.id != 0L,
                    onHoursChanged = { hours = it },
                    onMinutesChanged = { minutes = it }
                )

                PickerStyle.CLOCK -> ClockTimePicker(
                    initialHours = hours,
                    initialMinutes = minutes,
                    is24Hour = DateFormat.is24HourFormat(context),
                    onHoursChanged = { hours = it },
                    onMinutesChanged = { minutes = it }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Column {
                RecurrencePicker(
                    advanced = advanced,
                    startDate = startDate,
                    repeatDuration = repeatDuration,
                    repeatDurationUnit = repeatDurationUnit,
                    repeatInterval = repeatInterval,
                    repeatUnit = repeatUnit,
                    repeatAnchor = repeatAnchor,
                    chosenDays = chosenDays,
                    endDate = endDate,
                    endOccurrences = endOccurrences,
                    onStartDateChange = { startDate = it },
                    onRepeatDurationChange = { duration, unit ->
                        repeatDuration = duration
                        repeatDurationUnit = unit
                    },
                    onRepeatIntervalChange = { repeatInterval = it },
                    onRepeatUnitChange = { repeatUnit = it },
                    onRepeatAnchorChange = { repeatAnchor = it },
                    onEndChange = { newEndDate, newEndOccurrences ->
                        endDate = newEndDate
                        endOccurrences = newEndOccurrences
                    }
                )
                Row(
                    modifier = Modifier.padding(8.dp, 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = label,
                        onValueChange = {
                            label = it
                        },
                        label = {
                            Text(text = stringResource(id = R.string.alarm_name))
                        },
                        singleLine = false,
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Default
                        ),
                        leadingIcon = {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.Label, contentDescription = null, tint = resolveLabelColor(labelColor))
                        }
                    )
                }
                LabelColorPreference(color = labelColor, onColorSelected = { labelColor = it })
                SwitchWithDivider(
                    title = stringResource(R.string.sound),
                    description = displaySoundName,
                    isChecked = soundEnabled,
                    icon = Icons.Rounded.Alarm,
                    onClick = {
                        showRingtoneDialog = true
                    },
                    onChecked = {
                        soundEnabled = it
                    }
                )
                val vibrationPatternNameDisplay =
                    if (vibrationPatternName == "Default") {
                        stringResource(R.string.default_vibration_pattern)
                    } else {
                        vibrationPatternName
                    }

                SwitchWithDivider(
                    title = stringResource(R.string.vibrate),
                    description = stringResource(
                        id = R.string.vibration_pattern,
                        vibrationPatternNameDisplay
                    ),
                    isChecked = vibrationEnabled,
                    icon = Icons.Rounded.Vibration,
                    onClick = {
                        showVibrationDialog = true
                    },
                    onChecked = { newValue ->
                        vibrationEnabled = newValue
                    }
                )
                SwitchWithDivider(
                    title = stringResource(R.string.snooze),
                    description = with(snoozeMinutes) {
                        pluralStringResource(
                            id = R.plurals.duration_minutes,
                            count = this,
                            this
                        )
                    },
                    isChecked = snoozeEnabled,
                    icon = Icons.Rounded.Snooze,
                    onClick = {
                        showSnoozeDialog = true
                    },
                    onChecked = {
                        snoozeEnabled = it
                    }
                )
                if (snoozeEnabled) {
                    SwitchWithDivider(
                        title = stringResource(R.string.auto_snooze),
                        description = pluralStringResource(
                            id = R.plurals.auto_snooze_limit,
                            count = Alarm.MAX_AUTO_SNOOZES,
                            Alarm.MAX_AUTO_SNOOZES
                        ),
                        isChecked = autoSnoozeEnabled,
                        icon = Icons.Rounded.Snooze,
                        onClick = { autoSnoozeEnabled = !autoSnoozeEnabled },
                        onChecked = { autoSnoozeEnabled = it }
                    )
                }
        }}

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isNewAlarm && onDelete != null) {
                FilledTonalButton(
                    onClick = { wannadeletequestion = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(text = stringResource(R.string.delete))
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { onCancel.invoke() }) {
                Text(text = stringResource(id = android.R.string.cancel))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(onClick = {
                val isOneTimeScheduled = !advanced && chosenDays.isNotEmpty() && repeatInterval == 0

                val alarm =
                    currentAlarm.copy(
                        time = (hours * 60 + minutes) * 60 * 1000L,
                        labelColor = labelColor,
                        label = label.takeIf { l -> l.isNotBlank() },
                        days = chosenDays.sorted(),
                        vibrate = vibrationEnabled,
                        soundName = soundName,
                        soundUri = soundUri,
                        snoozeEnabled = snoozeEnabled,
                        snoozeMinutes = snoozeMinutes,
                        soundEnabled = soundEnabled,
                        autoSnoozeEnabled = autoSnoozeEnabled,
                        vibrationPattern = vibrationPattern,
                        vibrationPatternName = vibrationPatternName,
                        startDate = startDate,
                        repeatDuration = repeatDuration,
                        repeatDurationUnit = repeatDurationUnit,
                        repeatInterval = if (isOneTimeScheduled) 0 else repeatInterval,
                        repeatUnit = repeatUnit,
                        repeatAnchor = repeatAnchor,
                        endDate = if (isOneTimeScheduled) null else endDate,
                        endOccurrences = if (isOneTimeScheduled) 1 else endOccurrences,
                        advanced = advanced
                    )
                onSave(alarm)
            }) {
                Text(text = stringResource(R.string.save))
            }
        }
    }
    if (showRingtoneDialog) {
        RingtonePickerDialog(onDismissRequest = {
            showRingtoneDialog = false
        }) { title, uri ->
            soundUri = uri?.toString()
            soundName = title
        }
    }
    if (showSnoozeDialog) {
        ScrollPickerDialog(
            onDismissRequest = { showSnoozeDialog = false },
            title = stringResource(R.string.select_snooze_time),
            unit = stringResource(R.string.minutes),
            value = snoozeMinutes,
            maxValue = 120,
            offset = 1,
            label = { it.toString() },
            onValueSet = {
                snoozeMinutes = it
                showSnoozeDialog = false
            }
        )
    }
    if (showVibrationDialog) {
        VibrationPatternPickerDialog(
            onDismissRequest = { showVibrationDialog = false },
            onSelectPattern = {
                vibrationPattern = it.pattern
                vibrationPatternName = it.name
                showVibrationDialog = false
            },
            selectedPattern = vibrationPatternName
        )
    }
    if (wannadeletequestion) {
        AlertDialog(
            onDismissRequest = { wannadeletequestion = false },
            title = {
                Text(text = stringResource(R.string.delete_alarms))
            },
            text = {
                Text(text = stringResource(R.string.irreversible))
            },
            confirmButton = {
                DialogButton(label = R.string.delete, style = DialogButtonStyle.DESTRUCTIVE) {
                    onDelete?.invoke(currentAlarm)
                    wannadeletequestion = false
                }
            },
            dismissButton = {
                DialogButton(label = android.R.string.cancel, style = DialogButtonStyle.SECONDARY) {
                    wannadeletequestion = false
                }
            }
        )
    }
}