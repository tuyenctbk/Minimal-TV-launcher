package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import java.util.Locale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppRestriction
import com.example.data.KidProfile
import com.example.data.parseBlockedPackages

/**
 * TV-friendly editor dialog for modifying an existing child profile's name, avatar color,
 * daily screen time limit, bedtime schedule, and per-child blocked apps list.
 */
@Composable
fun ParentalProfileEditorDialog(
    profile: KidProfile,
    availableApps: List<AppRestriction>,
    use24HourClock: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        avatarColorKey: String,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartHour: Int,
        bedtimeEndHour: Int,
        blockedPackages: Set<String>
    ) -> Unit
) {
    var editedName by remember(profile.id) { mutableStateOf(profile.name) }
    var editedColor by remember(profile.id) { mutableStateOf(profile.avatarColorKey) }
    var editedLimitMins by remember(profile.id) { mutableIntStateOf(profile.dailyLimitMinutes) }
    var editedBedtimeEnabled by remember(profile.id) { mutableStateOf(profile.bedtimeEnabled) }
    var editedBedtimeStartHr by remember(profile.id) { mutableIntStateOf(profile.bedtimeStartHour) }
    var editedBlocked by remember(profile.id) {
        mutableStateOf(parseBlockedPackages(profile.blockedPackagesCsv))
    }

    val sortedApps = remember(availableApps) {
        availableApps.sortedBy { it.appName.lowercase() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .heightIn(max = 640.dp)
                .testTag("profile_editor_dialog")
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.profiles_edit_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("profile_editor_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.btn_cancel),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    placeholder = { Text(stringResource(R.string.profiles_add_placeholder)) },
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
                        .testTag("edit_profile_name_input")
                )

                // Avatar color swatches
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE").forEach { colorKey ->
                        val swatch = resolveProfileAvatarColor(colorKey)
                        val isChosen = editedColor == colorKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("edit_profile_color_$colorKey")
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isChosen) 3.dp else 1.dp,
                                    color = if (isChosen) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { editedColor = colorKey }
                        )
                    }
                }

                // Daily screen time limit options
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(0, 30, 60, 90, 120).forEach { mins ->
                        val isChosen = editedLimitMins == mins
                        val label = if (mins == 0) {
                            stringResource(R.string.unlimited_play)
                        } else {
                            stringResource(R.string.profiles_limit_summary, mins)
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_profile_limit_$mins")
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .clickable { editedLimitMins = mins }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChosen) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }

                // Bedtime toggle + start hour chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editedBedtimeEnabled = !editedBedtimeEnabled }
                        .testTag("edit_profile_bedtime_toggle"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.profiles_bedtime_enabled_label),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                    Switch(
                        checked = editedBedtimeEnabled,
                        onCheckedChange = { editedBedtimeEnabled = it }
                    )
                }

                if (editedBedtimeEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(19, 20, 21, 22).forEach { hr ->
                            val isChosen = editedBedtimeStartHr == hr
                            val hrLabel = if (use24HourClock) {
                                String.format(Locale.getDefault(), "%02d:00", hr)
                            } else {
                                stringResource(R.string.bedtime_time_format_pm, hr - 12, 0)
                            }
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("edit_profile_bedtime_$hr")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isChosen) Color(0xFFF59E0B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable { editedBedtimeStartHr = hr }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = hrLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isChosen) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }

                // Per-Child Blocked Apps Checklist
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.profiles_blocked_apps_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                    Text(
                        text = stringResource(R.string.profiles_blocked_apps_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                        )
                    )

                    if (sortedApps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.profiles_no_apps_available),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            sortedApps.forEach { app ->
                                val isBlockedForKid = app.packageName in editedBlocked
                                var isFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("edit_profile_app_toggle_${app.packageName}")
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isBlockedForKid) {
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            }
                                        )
                                        .border(
                                            width = if (isFocused) 2.dp else 1.dp,
                                            color = when {
                                                isFocused -> MaterialTheme.colorScheme.primary
                                                isBlockedForKid -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .onFocusChanged { isFocused = it.isFocused }
                                        .focusable()
                                        .clickable {
                                            editedBlocked = if (isBlockedForKid) {
                                                editedBlocked - app.packageName
                                            } else {
                                                editedBlocked + app.packageName
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = app.appName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (isBlockedForKid) Icons.Default.Block else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isBlockedForKid) MaterialTheme.colorScheme.error else AccentGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.btn_cancel))
                }
                Button(
                    onClick = {
                        if (editedName.isNotBlank()) {
                            onSave(
                                editedName.trim(),
                                editedColor,
                                editedLimitMins,
                                editedBedtimeEnabled,
                                editedBedtimeStartHr,
                                profile.bedtimeEndHour,
                                editedBlocked
                            )
                        }
                    },
                    enabled = editedName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_editor_save_btn")
                ) {
                    Text(
                        text = stringResource(R.string.profiles_save_btn),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
