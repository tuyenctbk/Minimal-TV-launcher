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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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

/**
 * Modular settings card for Ambient Idle Clock Mode & Family Notice Board message,
 * embedded inside Display & Theme settings.
 */
@Composable
fun ParentalAmbientClockCard(
    settings: ParentalSettings,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectIdleMinutes: (Int) -> Unit,
    onUpdateMessage: (String) -> Unit,
    onToggleBurnInDrift: (Boolean) -> Unit = {},
    onToggleNightDim: (Boolean) -> Unit = {},
    onUpdateScheduledMessages: (morning: String, afternoon: String, evening: String) -> Unit = { _, _, _ -> }
) {
    var familyMsg by remember { mutableStateOf(settings.ambientFamilyMessage) }
    var morningMsg by remember { mutableStateOf(settings.ambientMorningMessage) }
    var afternoonMsg by remember { mutableStateOf(settings.ambientAfternoonMessage) }
    var eveningMsg by remember { mutableStateOf(settings.ambientEveningMessage) }

    LaunchedEffect(settings.ambientFamilyMessage) {
        if (settings.ambientFamilyMessage != familyMsg.trim()) {
            familyMsg = settings.ambientFamilyMessage
        }
    }
    LaunchedEffect(settings.ambientMorningMessage) {
        if (settings.ambientMorningMessage != morningMsg.trim()) {
            morningMsg = settings.ambientMorningMessage
        }
    }
    LaunchedEffect(settings.ambientAfternoonMessage) {
        if (settings.ambientAfternoonMessage != afternoonMsg.trim()) {
            afternoonMsg = settings.ambientAfternoonMessage
        }
    }
    LaunchedEffect(settings.ambientEveningMessage) {
        if (settings.ambientEveningMessage != eveningMsg.trim()) {
            eveningMsg = settings.ambientEveningMessage
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleEnabled(!settings.ambientClockEnabled) }
                    .testTag("ambient_clock_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ambient_settings_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = stringResource(R.string.ambient_settings_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Switch(
                    checked = settings.ambientClockEnabled,
                    onCheckedChange = onToggleEnabled
                )
            }

            AnimatedVisibility(
                visible = settings.ambientClockEnabled,
                enter = fadeIn(tween(200)) + expandVertically(),
                exit = fadeOut(tween(150)) + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.ambient_idle_timeout_label),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 2, 5, 10, 15).forEach { mins ->
                            val isSelected = settings.ambientIdleMinutes == mins
                            var isChipFocused by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ambient_idle_$mins")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> Color(0xFF0EA5E9)
                                            isChipFocused -> Color(0xFF0EA5E9).copy(alpha = 0.22f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        }
                                    )
                                    .border(
                                        width = if (isChipFocused) 2.dp else 1.dp,
                                        color = if (isChipFocused || isSelected) Color(0xFF0EA5E9) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .onFocusChanged { isChipFocused = it.isFocused }
                                    .focusable()
                                    .clickable { onSelectIdleMinutes(mins) }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mins == 0) {
                                        stringResource(R.string.ambient_idle_manual)
                                    } else {
                                        stringResource(R.string.ambient_idle_mins_chip, mins)
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = familyMsg,
                        onValueChange = { input ->
                            val clipped = input.take(160)
                            familyMsg = clipped
                            onUpdateMessage(clipped)
                        },
                        label = { Text(stringResource(R.string.ambient_message_label)) },
                        placeholder = { Text(stringResource(R.string.ambient_message_hint)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_message_input")
                    )

                    val presets = listOf(
                        stringResource(R.string.ambient_preset_1),
                        stringResource(R.string.ambient_preset_2),
                        stringResource(R.string.ambient_preset_3)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEachIndexed { idx, preset ->
                            val isSelected = familyMsg.trim() == preset
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("ambient_preset_$idx")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable {
                                        familyMsg = preset
                                        onUpdateMessage(preset)
                                    }
                                    .padding(horizontal = 12.dp),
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

                    // OLED Burn-in Drift Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleBurnInDrift(!settings.ambientBurnInDriftEnabled) }
                            .testTag("ambient_drift_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ambient_drift_toggle_label),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = stringResource(R.string.ambient_drift_toggle_desc),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )
                        }
                        Switch(
                            checked = settings.ambientBurnInDriftEnabled,
                            onCheckedChange = onToggleBurnInDrift
                        )
                    }

                    // Dim Night Mode Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleNightDim(!settings.ambientNightDimEnabled) }
                            .testTag("ambient_night_dim_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ambient_night_dim_toggle_label),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = stringResource(R.string.ambient_night_dim_toggle_desc),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )
                        }
                        Switch(
                            checked = settings.ambientNightDimEnabled,
                            onCheckedChange = onToggleNightDim
                        )
                    }

                    // Scheduled Family Notes (Morning / Afternoon / Evening)
                    Text(
                        text = stringResource(R.string.ambient_scheduled_notes_title),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        )
                    )
                    OutlinedTextField(
                        value = morningMsg,
                        onValueChange = { input ->
                            val clipped = input.take(160)
                            morningMsg = clipped
                            onUpdateScheduledMessages(clipped, afternoonMsg, eveningMsg)
                        },
                        label = { Text(stringResource(R.string.ambient_morning_note_label)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_msg_morning")
                    )
                    OutlinedTextField(
                        value = afternoonMsg,
                        onValueChange = { input ->
                            val clipped = input.take(160)
                            afternoonMsg = clipped
                            onUpdateScheduledMessages(morningMsg, clipped, eveningMsg)
                        },
                        label = { Text(stringResource(R.string.ambient_afternoon_note_label)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_msg_afternoon")
                    )
                    OutlinedTextField(
                        value = eveningMsg,
                        onValueChange = { input ->
                            val clipped = input.take(160)
                            eveningMsg = clipped
                            onUpdateScheduledMessages(morningMsg, afternoonMsg, clipped)
                        },
                        label = { Text(stringResource(R.string.ambient_evening_note_label)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_msg_evening")
                    )
                }
            }
        }
    }
}
