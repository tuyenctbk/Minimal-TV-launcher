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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppRestriction
import com.example.data.KidProfile
import com.example.data.parseBlockedPackages
import java.util.Locale

/**
 * Multi-Child Profile Manager embedded in Parental Settings -> Security & Profile.
 * Parents can view, switch, edit (with per-child blocked apps), add (up to 6), and delete child profiles.
 */
@Composable
fun KidProfilesSettingsSection(
    profiles: List<KidProfile>,
    activeProfileId: Int,
    use24HourClock: Boolean,
    availableApps: List<AppRestriction> = emptyList(),
    onSwitchProfile: (KidProfile) -> Unit,
    onAddProfile: (name: String, colorKey: String, dailyLimitMinutes: Int, bedtimeStartHour: Int) -> Unit,
    onUpdateProfile: (
        profileId: Int,
        name: String,
        avatarColorKey: String,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartHour: Int,
        bedtimeEndHour: Int,
        blockedPackages: Set<String>
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteProfile: (KidProfile) -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf("OCEAN") }
    var selectedLimitMins by remember { mutableIntStateOf(60) }
    var selectedBedtimeHr by remember { mutableIntStateOf(20) }
    var editingProfile by remember { mutableStateOf<KidProfile?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.profiles_settings_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
        }
        Text(
            text = stringResource(R.string.profiles_settings_desc),
            style = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
            )
        )

        // Existing Kid Profiles List
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            profiles.forEach { profile ->
                val isActive = profile.id == activeProfileId || (activeProfileId == 0 && profile.isActive)
                val avatarColor = resolveProfileAvatarColor(profile.avatarColorKey)
                var isRowFocused by remember { mutableStateOf(false) }

                val limitLabel = if (profile.dailyLimitMinutes > 0) {
                    stringResource(R.string.profiles_limit_summary, profile.dailyLimitMinutes)
                } else {
                    stringResource(R.string.unlimited_play)
                }
                val bedtimeLabel = if (profile.bedtimeEnabled) {
                    val formattedHr = if (use24HourClock) {
                        String.format(Locale.getDefault(), "%02d:00", profile.bedtimeStartHour)
                    } else {
                        val hr12 = if (profile.bedtimeStartHour > 12) profile.bedtimeStartHour - 12 else if (profile.bedtimeStartHour == 0) 12 else profile.bedtimeStartHour
                        stringResource(
                            if (profile.bedtimeStartHour >= 12) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                            hr12,
                            0
                        )
                    }
                    stringResource(R.string.profiles_bedtime_summary, formattedHr)
                } else {
                    stringResource(R.string.bedtime_paused_bullet)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_profile_row_${profile.id}")
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isActive) avatarColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = if (isRowFocused || isActive) 1.5.dp else 1.dp,
                            color = when {
                                isRowFocused -> MaterialTheme.colorScheme.primary
                                isActive -> avatarColor
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .onFocusChanged { isRowFocused = it.isFocused }
                        .focusable()
                        .clickable { onSwitchProfile(profile) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(avatarColor.copy(alpha = 0.22f))
                            .border(1.5.dp, avatarColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = avatarColor
                            )
                        )
                    }

                    val blockedCount = parseBlockedPackages(profile.blockedPackagesCsv).size
                    val subtitleText = if (blockedCount > 0) {
                        val blockedLabel = stringResource(R.string.profiles_blocked_apps_count, blockedCount)
                        "$limitLabel • $bedtimeLabel • $blockedLabel"
                    } else {
                        "$limitLabel • $bedtimeLabel"
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentGreen.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AccentGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.profiles_active_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = AccentGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = { editingProfile = profile },
                        modifier = Modifier.testTag("settings_profile_edit_${profile.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.profiles_edit_cd, profile.name),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (profiles.size > 1) {
                        IconButton(
                            onClick = { onDeleteProfile(profile) },
                            modifier = Modifier.testTag("settings_profile_delete_${profile.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.profiles_delete_cd, profile.name),
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Add New Child Profile Card (max 6 profiles)
        if (profiles.size < 6) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.profiles_add_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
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
                        .testTag("add_kid_profile_name_input")
                )

                // Avatar Color Selector
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("INDIGO", "OCEAN", "EMERALD", "AMBER", "ROSE").forEach { colorKey ->
                        val swatch = resolveProfileAvatarColor(colorKey)
                        val isChosen = selectedColor == colorKey
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("profile_color_$colorKey")
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isChosen) 3.dp else 1.dp,
                                    color = if (isChosen) Color.White else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = colorKey }
                        )
                    }
                }

                // Quick Limit & Bedtime Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(30, 60, 90, 120).forEach { mins ->
                        val isChosen = selectedLimitMins == mins
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .clickable { selectedLimitMins = mins }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.profiles_limit_summary, mins),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isChosen) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                    listOf(20, 21, 22).forEach { hr ->
                        val isChosen = selectedBedtimeHr == hr
                        val hrLabel = if (use24HourClock) {
                            String.format(Locale.getDefault(), "%02d:00", hr)
                        } else {
                            stringResource(R.string.bedtime_time_format_pm, hr - 12, 0)
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isChosen) Color(0xFFF59E0B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .clickable { selectedBedtimeHr = hr }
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

                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAddProfile(newName.trim(), selectedColor, selectedLimitMins, selectedBedtimeHr)
                            newName = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_kid_profile_button")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.profiles_add_btn),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    editingProfile?.let { target ->
        ParentalProfileEditorDialog(
            profile = target,
            availableApps = availableApps,
            use24HourClock = use24HourClock,
            onDismiss = { editingProfile = null },
            onSave = { name, colorKey, limitMins, bedtimeEnabled, bedtimeStartHr, bedtimeEndHr, blockedPkgs ->
                editingProfile = null
                onUpdateProfile(
                    target.id,
                    name,
                    colorKey,
                    limitMins,
                    bedtimeEnabled,
                    bedtimeStartHr,
                    bedtimeEndHr,
                    blockedPkgs
                )
            }
        )
    }
}
