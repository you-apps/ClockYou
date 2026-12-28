package com.bnyro.clock.presentation.screens.alarm

import android.content.res.Configuration.ORIENTATION_PORTRAIT
import androidx.compose.animation.core.Ease
import androidx.compose.animation.core.EaseInOutBack
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bnyro.clock.R
import com.bnyro.clock.presentation.screens.settings.model.SettingsModel
import com.bnyro.clock.ui.theme.ClockYouTheme
import com.bnyro.clock.util.ThemeUtil
import com.bnyro.clock.util.TimeHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun OldAlarmAlertScreen(
    onDismiss: () -> Unit,
    onSnooze: (minutes: Int) -> Unit,
    label: String? = null,
    snoozeEnabled: Boolean,
    snoozeTime: Int,
    alarmTimeMillis: Long,
    isSnoozed: Boolean
) {
    ClassicRingingAlert(painterResource(id = R.drawable.ic_alarm)) {
        AlarmControls(label, alarmTimeMillis, isSnoozed, snoozeTime, snoozeEnabled, onSnooze, onDismiss)
    }
}

@Composable
private fun AlarmControls(
    label: String?,
    alarmTimeMillis: Long,
    isSnoozed: Boolean,
    snoozeTime: Int,
    snoozeEnabled: Boolean,
    onSnooze: (minutes: Int) -> Unit,
    onDismiss: () -> Unit
) {
    ClassicRingingTitle(
        label?.takeIf { it.isNotBlank() } ?: stringResource(
            R.string.alarm_time_label,
            TimeHelper.millisToFormatted(LocalContext.current, alarmTimeMillis)
        ),
        labelIcon = Icons.Rounded.Alarm
    )
    if (isSnoozed) {
        Text(
            text = stringResource(
                R.string.snoozed_alarm_set_for,
                TimeHelper.millisToFormatted(LocalContext.current, alarmTimeMillis)
            ),
            style = MaterialTheme.typography.titleMedium
        )
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = {
                onDismiss.invoke()
            }
        ) {
            Row(Modifier.padding(8.dp)) {
                Icon(
                    modifier = Modifier.align(alignment = Alignment.CenterVertically),
                    imageVector = Icons.Rounded.AlarmOff,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.dismiss),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
        if (snoozeEnabled) {
            Spacer(modifier = Modifier.height(32.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                var snoozeMins by remember { mutableIntStateOf(snoozeTime) }
                FilledTonalIconButton(onClick = {
                    snoozeMins -= 1
                    if (snoozeMins <= 0) snoozeMins = 1
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.subtract_minutes, 1)
                    )
                }
                FilledTonalButton(
                    onClick = {
                        onSnooze.invoke(snoozeMins)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.snooze_minutes, snoozeMins),
                        style = MaterialTheme.typography.titleLarge
                    )

                }
                FilledTonalIconButton(onClick = { snoozeMins += 5 }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.add_minutes, 5)
                    )
                }
            }
        }
    }
}

/**
 * The shape every ringing screen takes: a dark page carrying the icon of whatever is ringing beside
 * the controls that answer it, side by side when the phone is on its side.
 */
@Composable
private fun ClassicRingingAlert(icon: Painter, controls: @Composable ColumnScope.() -> Unit) {
    val settingsModel: SettingsModel = viewModel()
    ClockYouTheme(
        darkTheme = true,
        customColorScheme = ThemeUtil.getSchemeFromSeed(
            settingsModel.customColor,
            true
        )
    ) {
        val orientation = LocalConfiguration.current.orientation
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (orientation == ORIENTATION_PORTRAIT) {
                Column(
                    modifier = Modifier.fillMaxSize().safeDrawingPadding(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RingingIcon(icon)
                    controls()
                }
            } else {
                Row(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(2f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RingingIcon(icon)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(3f),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = controls
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassicRingingTitle(label: String, labelIcon: ImageVector) {
    val context = LocalContext.current
    val now by produceState(
        initialValue = TimeHelper.formatTime(context, TimeHelper.getTimeByZone(), false)
    ) {
        while (isActive) {
            value = TimeHelper.formatTime(context, TimeHelper.getTimeByZone(), false)
            delay(1000)
        }
    }
    Text(text = now, style = MaterialTheme.typography.displayLarge)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = labelIcon, contentDescription = null)
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun RingingIcon(icon: Painter) {
    val infiniteTransition = rememberInfiniteTransition(label = "")
    val rotation by infiniteTransition.animateFloat(
        initialValue = -10F,
        targetValue = 10F,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = EaseInOutBack),
            repeatMode = RepeatMode.Reverse
        ),
        label = ""
    )
    val offset by infiniteTransition.animateFloat(
        initialValue = 10F,
        targetValue = -10F,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = Ease),
            repeatMode = RepeatMode.Reverse
        ),
        label = ""
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset(y = offset.dp)
            .rotate(rotation)
    ) {
        Image(
            modifier = Modifier.size(250.dp),
            painter = icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.primary)
        )
    }
}