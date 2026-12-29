package com.example.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ParentalSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tab to manage total daily screentime allowances for weekdays and weekends.
 */
@Composable
fun ScreentimeLimitsTab(
    settings: ParentalSettings,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val successState = uiState as? LauncherUiState.Success
    val choreRewards = successState?.choreRewards ?: emptyList()
    val kidProfiles = successState?.kidProfiles ?: emptyList()
    val profileNameById = remember(kidProfiles) { kidProfiles.associate { it.id to it.name } }
    val todayDateKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var newChoreTitle by remember { mutableStateOf("") }
    var newChoreMinutes by remember { mutableIntStateOf(15) }
    var newChoreProfileId by remember { mutableIntStateOf(0) }
    LaunchedEffect(kidProfiles) {
        if (newChoreProfileId != 0 && kidProfiles.none { it.id == newChoreProfileId }) {
            newChoreProfileId = 0
        }
    }
    val limits = listOf(0, 15, 30, 45, 60, 90, 120, 180, 240) // minutes. 0 = unlimited
    val weekendLimits = listOf(0, 30, 45, 60, 90, 120, 180, 240)
    val effectiveLimit = viewModel.getEffectiveDailyLimitMinutes(settings)
    val isWeekendLimitActiveNow = settings.weekendDailyLimitEnabled && viewModel.isWeekendToday()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("screentime_lazy_column"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item(key = "screentime_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.screentime_title),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                )
                Text(
                    text = stringResource(R.string.screentime_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f))
                )
            }
        }

        item(key = "screentime_summary") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.HourglassEmpty,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.screentime_current_limit),
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    )
                    Text(
                        text = if (effectiveLimit > 0) stringResource(R.string.screentime_limit_minutes, effectiveLimit) else stringResource(R.string.screentime_unlimited_play),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    )
                }
                if (isWeekendLimitActiveNow) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.screentime_weekend_active_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        )
                    }
                }
            }
        }

        item(key = "weekday_section_label") {
            Text(
                text = if (settings.weekendDailyLimitEnabled) {
                    stringResource(R.string.screentime_weekday_section)
                } else {
                    stringResource(R.string.screentime_select_duration)
                },
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground),
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(limits, key = { "weekday_$it" }) { minutes ->
            ScreentimeLimitOptionRow(
                minutes = minutes,
                isSelected = settings.dailyLimitMinutes == minutes,
                testTag = "weekday_limit_option_$minutes",
                onClick = {
                    viewModel.touchParentSessionActivity()
                    viewModel.setDailyLimit(minutes)
                }
            )
        }

        item(key = "weekend_toggle_card") {
            var isToggleFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("weekend_screentime_toggle")
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isToggleFocused) 2.dp else 1.dp,
                        color = if (isToggleFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .onFocusChanged { isToggleFocused = it.isFocused }
                    .focusable()
                    .clickable {
                        viewModel.touchParentSessionActivity()
                        viewModel.setWeekendDailyLimitEnabled(!settings.weekendDailyLimitEnabled)
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        tint = if (settings.weekendDailyLimitEnabled) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.screentime_weekend_toggle_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = stringResource(R.string.screentime_weekend_toggle_desc),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                            )
                        )
                    }
                }
                Switch(
                    checked = settings.weekendDailyLimitEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.touchParentSessionActivity()
                        viewModel.setWeekendDailyLimitEnabled(enabled)
                    }
                )
            }
        }

        if (settings.weekendDailyLimitEnabled) {
            item(key = "weekend_section_label") {
                Text(
                    text = stringResource(R.string.screentime_weekend_section),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981)
                    ),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(weekendLimits, key = { "weekend_$it" }) { minutes ->
                ScreentimeLimitOptionRow(
                    minutes = minutes,
                    isSelected = settings.weekendDailyLimitMinutes == minutes,
                    accentColor = Color(0xFF10B981),
                    testTag = "weekend_limit_option_$minutes",
                    onClick = {
                        viewModel.touchParentSessionActivity()
                        viewModel.setWeekendDailyLimitMinutes(minutes)
                    }
                )
            }
        }

        // CHORE & READING BONUS TIME CHECKLIST SECTION
        item(key = "chore_section_divider") {
            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
            )
        }

        item(key = "chore_section_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.chore_bonus_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Text(
                        text = stringResource(R.string.chore_bonus_desc),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
                        )
                    )
                }
            }
        }

        if (choreRewards.isEmpty()) {
            item(key = "chore_empty_hint") {
                Text(
                    text = stringResource(R.string.chore_empty_list_hint),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }

        items(choreRewards, key = { "chore_${it.id}" }) { chore ->
            val awardedToday = chore.lastAwardedDate == todayDateKey
            var isAwardFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        width = 1.dp,
                        color = if (awardedToday) Color(0xFF10B981).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("settings_chore_row_${chore.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val assignedLabel = if (chore.profileId == 0) {
                    stringResource(R.string.chore_assign_all_kids)
                } else {
                    profileNameById[chore.profileId] ?: stringResource(R.string.chore_assign_all_kids)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chore.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (awardedToday) {
                            "$assignedLabel • ${stringResource(R.string.chore_bonus_awarded_today)}"
                        } else {
                            assignedLabel
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = if (awardedToday) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                }
                Button(
                    onClick = {
                        viewModel.touchParentSessionActivity()
                        viewModel.awardChoreReward(chore)
                        Toast.makeText(
                            context,
                            context.getString(R.string.chore_bonus_toast_awarded, chore.bonusMinutes, chore.title),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAwardFocused) MaterialTheme.colorScheme.primary else Color(0xFF10B981)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_chore_award_${chore.id}")
                        .onFocusChanged { isAwardFocused = it.isFocused }
                ) {
                    Text(
                        text = stringResource(R.string.chore_bonus_award_btn, chore.bonusMinutes),
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                IconButton(
                    onClick = {
                        viewModel.touchParentSessionActivity()
                        viewModel.deleteChoreReward(chore.id)
                    },
                    modifier = Modifier.testTag("settings_chore_delete_${chore.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.chore_delete_cd),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item(key = "chore_add_card") {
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
                    text = stringResource(R.string.chore_add_label),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                OutlinedTextField(
                    value = newChoreTitle,
                    onValueChange = { newChoreTitle = it },
                    placeholder = { Text(stringResource(R.string.chore_add_placeholder)) },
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
                        .testTag("chore_title_input")
                )
                if (kidProfiles.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.chore_assign_label),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        val allSelected = newChoreProfileId == 0
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("chore_assign_profile_0")
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (allSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                                .clickable { newChoreProfileId = 0 }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.chore_assign_all_kids),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (allSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                        kidProfiles.forEach { profile ->
                            val isSelected = newChoreProfileId == profile.id
                            val avatarColor = resolveProfileAvatarColor(profile.avatarColorKey)
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chore_assign_profile_${profile.id}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) avatarColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable { newChoreProfileId = profile.id }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        val isSelected = newChoreMinutes == mins
                        var isChipFocused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isChipFocused -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    }
                                )
                                .border(
                                    width = if (isChipFocused) 2.dp else 1.dp,
                                    color = if (isChipFocused || isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged { isChipFocused = it.isFocused }
                                .focusable()
                                .clickable { newChoreMinutes = mins }
                                .padding(horizontal = 14.dp)
                                .testTag("chore_mins_chip_$mins"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.plus_mins_short, mins),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (newChoreTitle.isNotBlank()) {
                                viewModel.touchParentSessionActivity()
                                viewModel.addChoreReward(newChoreTitle, newChoreMinutes, newChoreProfileId)
                                newChoreTitle = ""
                            }
                        },
                        enabled = newChoreTitle.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("chore_add_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.chore_add_btn), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreentimeLimitOptionRow(
    minutes: Int,
    isSelected: Boolean,
    testTag: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    var isItemFocused by remember { mutableStateOf(false) }

    val bg = when {
        isSelected -> accentColor
        isItemFocused -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
    }

    val contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                width = if (isItemFocused) 2.dp else 1.dp,
                color = if (isItemFocused) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isItemFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (minutes == 0) Icons.Default.AllInclusive else Icons.Default.Timer,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = if (minutes == 0) stringResource(R.string.screentime_no_limits) else stringResource(R.string.screentime_limit_minutes, minutes),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = contentColor),
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
        }
    }
}
