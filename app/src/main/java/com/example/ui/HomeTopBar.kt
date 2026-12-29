package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.KidProfile
import com.example.data.ParentalSettings
import java.util.Locale

@Composable
internal fun HomeTopStatusBar(
    settings: ParentalSettings,
    kidProfiles: List<KidProfile>,
    isCompact: Boolean,
    isWideEnoughForClock: Boolean,
    isBypassed: Boolean,
    themeMode: String,
    currentTime: String,
    onOpenProfileSwitcher: () -> Unit,
    onOpenAmbientClock: () -> Unit,
    onOpenChoreBonus: () -> Unit,
    onOpenPauseDialog: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeProfile = kidProfiles.firstOrNull { it.id == settings.activeProfileId }
        ?: kidProfiles.firstOrNull { it.isActive }
    val avatarColor = resolveProfileAvatarColor(activeProfile?.avatarColorKey ?: settings.accentTheme)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isCompact) 48.dp else 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        var isProfileFocused by remember { mutableStateOf(false) }
        val profileScale by animateFloatAsState(
            targetValue = if (isProfileFocused) 1.04f else 1.0f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "profileSwitchScale"
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .minimumInteractiveComponentSize()
                .scale(profileScale)
                .testTag("profile_switcher_button")
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (isProfileFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent
                )
                .border(
                    width = if (isProfileFocused) 1.5.dp else 0.dp,
                    color = if (isProfileFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                    shape = RoundedCornerShape(24.dp)
                )
                .onFocusChanged { isProfileFocused = it.isFocused }
                .focusable()
                .clickable(onClick = onOpenProfileSwitcher)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            val defaultProfile = stringResource(R.string.default_profile_name)
            val profileName = settings.profileName.ifEmpty { defaultProfile }
            val initialLetter = profileName.firstOrNull()?.uppercaseChar()?.toString() ?: defaultProfile.take(1).uppercase()
            Box(
                modifier = Modifier
                    .size(if (isCompact) 36.dp else 40.dp)
                    .clip(CircleShape)
                    .background(avatarColor.copy(alpha = 0.22f))
                    .border(1.5.dp, avatarColor.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initialLetter,
                    style = (if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                        fontWeight = FontWeight.Bold,
                        color = avatarColor
                    )
                )
            }
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.greeting_user, profileName),
                        style = (if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (kidProfiles.size > 1) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = stringResource(R.string.profiles_switch_cd),
                            tint = avatarColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = if (isBypassed) stringResource(R.string.profile_parent) else stringResource(R.string.profile_kid),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
        ) {
            if (!isCompact) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                    )
                    Text(
                        text = stringResource(R.string.status_online),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            if (isWideEnoughForClock || !isCompact) {
                Text(
                    text = currentTime,
                    style = (if (isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge).copy(
                        fontWeight = FontWeight.Light,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.5).sp
                    )
                )
            }

            if (settings.ambientClockEnabled) {
                TopBarCircleActionButton(
                    icon = Icons.Default.AccessTime,
                    contentDescription = stringResource(R.string.ambient_mode_btn_cd),
                    testTag = "ambient_mode_button",
                    isCompact = isCompact,
                    accentTint = Color(0xFF38BDF8),
                    onClick = onOpenAmbientClock
                )
            }

            TopBarCircleActionButton(
                icon = Icons.Default.EmojiEvents,
                contentDescription = stringResource(R.string.chore_bonus_btn_cd),
                testTag = "chore_bonus_button",
                isCompact = isCompact,
                accentTint = Color(0xFFF59E0B),
                onClick = onOpenChoreBonus
            )

            TopBarCircleActionButton(
                icon = Icons.Default.Pause,
                contentDescription = stringResource(R.string.pause_tv_cd),
                testTag = "pause_tv_button",
                isCompact = isCompact,
                accentTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenPauseDialog
            )

            val isLightMode = themeMode == "LIGHT"
            TopBarCircleActionButton(
                icon = if (isLightMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                contentDescription = if (isLightMode) stringResource(R.string.switch_to_dark_mode) else stringResource(R.string.switch_to_light_mode),
                testTag = "theme_toggle_button",
                isCompact = isCompact,
                accentTint = MaterialTheme.colorScheme.onSurface,
                onClick = onToggleTheme
            )

            TopBarCircleActionButton(
                icon = Icons.Default.Settings,
                contentDescription = stringResource(R.string.parent_settings),
                testTag = "parent_settings_button",
                isCompact = isCompact,
                accentTint = MaterialTheme.colorScheme.onSurface,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun TopBarCircleActionButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    isCompact: Boolean,
    accentTint: Color,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.10f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "topBarScale_$testTag"
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(if (isCompact) 42.dp else 44.dp)
            .scale(scale)
            .testTag(testTag)
            .clip(CircleShape)
            .background(if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = CircleShape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isFocused) Color.White else accentTint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SupervisionStatusCard(
    settings: ParentalSettings,
    upcomingBedtime: BedtimeWindow,
    totalLimitMinutes: Int,
    remainingMs: Long,
    isCompact: Boolean,
    isBypassed: Boolean,
    onAskMoreTimeClicked: () -> Unit
) {
    var isDashFocused by remember { mutableStateOf(false) }
    val dashScale by animateFloatAsState(
        targetValue = if (isDashFocused) 1.015f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "dashScale"
    )
    val totalLimitMs = totalLimitMinutes * 60 * 1000L
    val progress = if (totalLimitMinutes > 0) (remainingMs.toFloat() / totalLimitMs).coerceIn(0f, 1f) else 1f
    val remainingText = when {
        isBypassed -> stringResource(R.string.unlimited_session)
        totalLimitMinutes == 0 -> stringResource(R.string.unlimited_play)
        else -> {
            val remainingMins = (remainingMs / (60 * 1000L)).toInt()
            val remainingSecs = ((remainingMs % (60 * 1000L)) / 1000L).toInt()
            if (remainingMins > 0) stringResource(R.string.remaining_mins_short, remainingMins) else stringResource(R.string.remaining_secs_short, remainingSecs)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .scale(dashScale)
            .testTag("supervision_status_card")
            .onFocusChanged { isDashFocused = it.isFocused }
            .focusable()
            .clickable {
                if (totalLimitMinutes > 0 && !isBypassed) {
                    onAskMoreTimeClicked()
                }
            }
            .border(
                width = if (isDashFocused) 2.dp else 1.dp,
                color = if (isDashFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val bedtimeFormatted = if (settings.use24HourClock) {
                String.format(Locale.getDefault(), "%02d:%02d", upcomingBedtime.startHour, upcomingBedtime.startMinute)
            } else {
                val hr12 = if (upcomingBedtime.startHour > 12) upcomingBedtime.startHour - 12 else (if (upcomingBedtime.startHour == 0) 12 else upcomingBedtime.startHour)
                stringResource(
                    if (upcomingBedtime.startHour >= 12) R.string.bedtime_time_format_pm else R.string.bedtime_time_format_am,
                    hr12,
                    upcomingBedtime.startMinute
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isBypassed) stringResource(R.string.supervisor_override_active) else stringResource(R.string.supervision_active),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompact) {
                        Text(
                            text = if (settings.bedtimeEnabled) {
                                stringResource(R.string.next_break_bedtime_bullet, bedtimeFormatted)
                            } else {
                                stringResource(R.string.bedtime_paused_bullet)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = remainingText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }

                    if (totalLimitMinutes > 0 && !isBypassed) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_ask_more_time),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 0.5.sp
                                )
                            )
                        }
                    }
                }
            }

            if (totalLimitMinutes > 0 && !isBypassed) {
                val animatedProgress by animateFloatAsState(
                    targetValue = progress,
                    animationSpec = tween(durationMillis = 500),
                    label = "screentimeProgress"
                )
                val remainingMinutes = (remainingMs / (60 * 1000L)).toInt()
                val barColorStart by animateColorAsState(
                    targetValue = when {
                        remainingMinutes <= 5 -> Color(0xFFF43F5E)
                        remainingMinutes <= 15 -> Color(0xFFF59E0B)
                        else -> MaterialTheme.colorScheme.primary
                    },
                    animationSpec = tween(400),
                    label = "screentimeBarColor"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(barColorStart, MaterialTheme.colorScheme.secondary)
                                )
                            )
                    )
                }
            }
        }
    }
}
