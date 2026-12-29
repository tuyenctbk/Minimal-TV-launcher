package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ParentalSettings
import java.util.Locale

/**
 * Tab to manage bedtime / black-out hours for weekdays and weekends.
 */
@Composable
fun BedtimeScheduleTab(
    settings: ParentalSettings,
    viewModel: LauncherViewModel
) {
    // Bedtime options: standard start hours (5 PM to 1 AM) and end hours (4 AM to 11 AM)
    val startHours = listOf(17, 18, 19, 20, 21, 22, 23, 0, 1)
    val endHours = listOf(4, 5, 6, 7, 8, 9, 10, 11)
    var bedtimeMsg by remember { mutableStateOf(settings.bedtimeCustomMessage) }
    var morningMsg by remember { mutableStateOf(settings.morningAlarmCustomMessage) }

    LaunchedEffect(settings.bedtimeCustomMessage) {
        if (settings.bedtimeCustomMessage != bedtimeMsg) {
            bedtimeMsg = settings.bedtimeCustomMessage
        }
    }
    LaunchedEffect(settings.morningAlarmCustomMessage) {
        if (settings.morningAlarmCustomMessage != morningMsg) {
            morningMsg = settings.morningAlarmCustomMessage
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isNarrow = maxWidth < 560.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.bedtime_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = stringResource(R.string.bedtime_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f))
            )

            // Master Bedtime On / Off Toggle Card
            var isMasterToggleFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isMasterToggleFocused) 2.dp else 1.dp,
                        color = if (isMasterToggleFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .onFocusChanged { isMasterToggleFocused = it.isFocused }
                    .focusable()
                    .clickable {
                        viewModel.touchParentSessionActivity()
                        viewModel.setBedtimeEnabled(!settings.bedtimeEnabled)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("bedtime_master_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = null,
                        tint = if (settings.bedtimeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(26.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.bedtime_enable_label),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = if (settings.bedtimeEnabled) {
                                stringResource(R.string.bedtime_enable_active_desc)
                            } else {
                                stringResource(R.string.bedtime_enable_paused_desc)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.bedtimeEnabled,
                    onCheckedChange = {
                        viewModel.touchParentSessionActivity()
                        viewModel.setBedtimeEnabled(it)
                    }
                )
            }

            AnimatedVisibility(
                visible = settings.bedtimeEnabled,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(160)) + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        text = if (settings.weekendBedtimeEnabled) {
                            stringResource(R.string.bedtime_weekday_section_title)
                        } else {
                            stringResource(R.string.bedtime_daily_section_title)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )

                    BedtimeHourPickerPair(
                        isNarrow = isNarrow,
                        use24HourClock = settings.use24HourClock,
                        startHour = settings.bedtimeStartHour,
                        endHour = settings.bedtimeEndHour,
                        startHours = startHours,
                        endHours = endHours,
                        onStartHourSelected = { hr ->
                            viewModel.touchParentSessionActivity()
                            viewModel.setBedtimeSchedule(hr, settings.bedtimeEndHour)
                        },
                        onEndHourSelected = { hr ->
                            viewModel.touchParentSessionActivity()
                            viewModel.setBedtimeSchedule(settings.bedtimeStartHour, hr)
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Separate Weekend Schedule Toggle Card
                    var isWeekendToggleFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = if (isWeekendToggleFocused) 2.dp else 1.dp,
                                color = if (isWeekendToggleFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .onFocusChanged { isWeekendToggleFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                viewModel.touchParentSessionActivity()
                                viewModel.setWeekendBedtimeEnabled(!settings.weekendBedtimeEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("weekend_bedtime_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Weekend,
                                contentDescription = null,
                                tint = if (settings.weekendBedtimeEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                modifier = Modifier.size(24.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.bedtime_weekend_toggle_label),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.bedtime_weekend_toggle_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.weekendBedtimeEnabled,
                            onCheckedChange = {
                                viewModel.touchParentSessionActivity()
                                viewModel.setWeekendBedtimeEnabled(it)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = settings.weekendBedtimeEnabled,
                        enter = fadeIn(tween(220)) + expandVertically(),
                        exit = fadeOut(tween(160)) + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.bedtime_weekend_section_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            )
                            BedtimeHourPickerPair(
                                isNarrow = isNarrow,
                                use24HourClock = settings.use24HourClock,
                                startHour = settings.weekendBedtimeStartHour,
                                endHour = settings.weekendBedtimeEndHour,
                                startHours = startHours,
                                endHours = endHours,
                                onStartHourSelected = { hr ->
                                    viewModel.touchParentSessionActivity()
                                    viewModel.setWeekendBedtimeSchedule(hr, settings.weekendBedtimeEndHour)
                                },
                                onEndHourSelected = { hr ->
                                    viewModel.touchParentSessionActivity()
                                    viewModel.setWeekendBedtimeSchedule(settings.weekendBedtimeStartHour, hr)
                                }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Custom Bedtime Message Input + Quick TV Remote Presets
                    OutlinedTextField(
                        value = bedtimeMsg,
                        onValueChange = {
                            bedtimeMsg = it
                            viewModel.touchParentSessionActivity()
                            viewModel.setBedtimeCustomMessage(it)
                        },
                        label = { Text(stringResource(R.string.bedtime_custom_message_label)) },
                        placeholder = { Text(stringResource(R.string.bedtime_custom_message_hint)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bedtime_custom_message_input")
                    )

                    Text(
                        text = stringResource(R.string.bedtime_message_presets_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    )
                    val presetMessages = listOf(
                        stringResource(R.string.bedtime_preset_1),
                        stringResource(R.string.bedtime_preset_2),
                        stringResource(R.string.bedtime_preset_3)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetMessages.forEachIndexed { idx, preset ->
                            var isPresetFocused by remember { mutableStateOf(false) }
                            val isSelected = bedtimeMsg == preset
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isPresetFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                    )
                                    .border(
                                        width = if (isPresetFocused) 2.dp else 1.dp,
                                        color = if (isPresetFocused || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .onFocusChanged { isPresetFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        bedtimeMsg = preset
                                        viewModel.touchParentSessionActivity()
                                        viewModel.setBedtimeCustomMessage(preset)
                                    }
                                    .padding(horizontal = 14.dp)
                                    .testTag("bedtime_preset_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

                    // Bedtime Wind-Down Dimming Toggle + Lead-Time Duration Selector
                    var isWindDownToggleFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = if (isWindDownToggleFocused) 2.dp else 1.dp,
                                color = if (isWindDownToggleFocused) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .onFocusChanged { isWindDownToggleFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                viewModel.touchParentSessionActivity()
                                viewModel.setBedtimeWindDownEnabled(!settings.bedtimeWindDownEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("bedtime_wind_down_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BrightnessLow,
                                contentDescription = null,
                                tint = if (settings.bedtimeWindDownEnabled) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                modifier = Modifier.size(24.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.bedtime_wind_down_toggle_label),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = stringResource(R.string.bedtime_wind_down_toggle_desc),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.bedtimeWindDownEnabled,
                            onCheckedChange = {
                                viewModel.touchParentSessionActivity()
                                viewModel.setBedtimeWindDownEnabled(it)
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = settings.bedtimeWindDownEnabled,
                        enter = fadeIn(tween(200)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.bedtime_wind_down_duration_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                )
                            )
                            val windDownDurations = listOf(10, 15, 20, 30)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                windDownDurations.forEach { mins ->
                                    var isChipFocused by remember { mutableStateOf(false) }
                                    val isSelected = settings.bedtimeWindDownMinutes == mins
                                    Box(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> Color(0xFFF59E0B)
                                                    isChipFocused -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .border(
                                                width = if (isChipFocused) 2.dp else 1.dp,
                                                color = if (isChipFocused || isSelected) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .onFocusChanged { isChipFocused = it.isFocused }
                                            .focusable()
                                            .clickable {
                                                viewModel.touchParentSessionActivity()
                                                viewModel.setBedtimeWindDownMinutes(mins)
                                            }
                                            .padding(horizontal = 16.dp)
                                            .testTag("wind_down_mins_$mins"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.bedtime_wind_down_mins_chip, mins),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // Independent Morning Alarm Lock Toggle & Schedule Card
            var isMorningToggleFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isMorningToggleFocused) 2.dp else 1.dp,
                        color = if (isMorningToggleFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .onFocusChanged { isMorningToggleFocused = it.isFocused }
                    .focusable()
                    .clickable {
                        viewModel.touchParentSessionActivity()
                        viewModel.setMorningAlarmLockEnabled(!settings.morningAlarmLockEnabled)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("morning_alarm_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = if (settings.morningAlarmLockEnabled) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        modifier = Modifier.size(24.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.morning_alarm_toggle_label),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = stringResource(R.string.morning_alarm_toggle_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.morningAlarmLockEnabled,
                    onCheckedChange = {
                        viewModel.touchParentSessionActivity()
                        viewModel.setMorningAlarmLockEnabled(it)
                    }
                )
            }

            AnimatedVisibility(
                visible = settings.morningAlarmLockEnabled,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(160)) + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.morning_alarm_time_label),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    val morningSlots = listOf(5 to 0, 6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0, 9 to 0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        morningSlots.forEach { (hr, min) ->
                            var isHrFocused by remember { mutableStateOf(false) }
                            val isSelected = settings.morningAlarmHour == hr && settings.morningAlarmMinute == min
                            val bg = if (isSelected) Color(0xFFF59E0B) else (if (isHrFocused) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
                            val textCol = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            val itemText = if (settings.use24HourClock) {
                                String.format(java.util.Locale.getDefault(), "%02d:%02d", hr, min)
                            } else {
                                val itemHr = if (hr > 12) hr - 12 else (if (hr == 0) 12 else hr)
                                stringResource(
                                    if (hr in 12..23) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                                    itemHr,
                                    min
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(
                                        width = if (isHrFocused) 2.dp else 1.dp,
                                        color = if (isHrFocused || isSelected) Color(0xFFF59E0B) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .onFocusChanged { isHrFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        viewModel.touchParentSessionActivity()
                                        viewModel.setMorningAlarmSchedule(hr, min)
                                    }
                                    .padding(horizontal = 16.dp)
                                    .testTag("morning_alarm_slot_${hr}_${min}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = itemText,
                                    color = textCol,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = morningMsg,
                        onValueChange = {
                            morningMsg = it
                            viewModel.touchParentSessionActivity()
                            viewModel.setMorningAlarmCustomMessage(it)
                        },
                        label = { Text(stringResource(R.string.morning_alarm_custom_message_label)) },
                        placeholder = { Text(stringResource(R.string.morning_alarm_custom_message_hint)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = Color(0xFFF59E0B),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("morning_alarm_custom_message_input")
                    )
                }
            }
        }
    }
}

@Composable
private fun BedtimeHourPickerPair(
    isNarrow: Boolean,
    use24HourClock: Boolean,
    startHour: Int,
    endHour: Int,
    startHours: List<Int>,
    endHours: List<Int>,
    onStartHourSelected: (Int) -> Unit,
    onEndHourSelected: (Int) -> Unit
) {
    val displayStartHr = if (startHour > 12) startHour - 12 else (if (startHour == 0) 12 else startHour)
    val displayStartText = if (use24HourClock) {
        String.format(Locale.getDefault(), "%02d:00", startHour)
    } else {
        stringResource(if (startHour in 12..23) R.string.time_pm_clock else R.string.time_am_clock, displayStartHr)
    }

    val displayEndHr = if (endHour > 12) endHour - 12 else (if (endHour == 0) 12 else endHour)
    val displayEndText = if (use24HourClock) {
        String.format(Locale.getDefault(), "%02d:00", endHour)
    } else {
        stringResource(if (endHour in 12..23) R.string.time_pm_clock else R.string.time_am_clock, displayEndHr)
    }

    @Composable
    fun StartBox(modifier: Modifier) {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = stringResource(R.string.bedtime_start_hour_label), style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)))
            Text(
                text = displayStartText,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            )

            LazyColumn(modifier = Modifier.height(if (isNarrow) 180.dp else 200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(startHours, key = { it }) { hr ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isSelected = startHour == hr
                    val bg = if (isSelected) MaterialTheme.colorScheme.primary else (if (isFocused) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    val textCol = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                    val itemHr = if (hr > 12) hr - 12 else (if (hr == 0) 12 else hr)
                    val itemText = if (use24HourClock) {
                        String.format(Locale.getDefault(), "%02d:00", hr)
                    } else {
                        stringResource(if (hr in 12..23) R.string.time_pm_clock else R.string.time_am_clock, itemHr)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(
                                1.dp,
                                if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable { onStartHourSelected(hr) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = itemText, color = textCol, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }

    @Composable
    fun EndBox(modifier: Modifier) {
        Column(
            modifier = modifier
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = stringResource(R.string.bedtime_end_hour_label), style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)))
            Text(
                text = displayEndText,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
            )

            LazyColumn(modifier = Modifier.height(if (isNarrow) 180.dp else 200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(endHours, key = { it }) { hr ->
                    var isFocused by remember { mutableStateOf(false) }
                    val isSelected = endHour == hr
                    val bg = if (isSelected) Color(0xFF10B981) else (if (isFocused) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                    val textCol = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                    val itemHr = if (hr > 12) hr - 12 else (if (hr == 0) 12 else hr)
                    val itemText = if (use24HourClock) {
                        String.format(Locale.getDefault(), "%02d:00", hr)
                    } else {
                        stringResource(if (hr in 12..23) R.string.time_pm_clock else R.string.time_am_clock, itemHr)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .border(
                                1.dp,
                                if (isFocused) Color(0xFF10B981) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable { onEndHourSelected(hr) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = itemText, color = textCol, style = MaterialTheme.typography.bodyMedium, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }

    if (isNarrow) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StartBox(Modifier.fillMaxWidth())
            EndBox(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StartBox(Modifier.weight(1f))
            EndBox(Modifier.weight(1f))
        }
    }
}
