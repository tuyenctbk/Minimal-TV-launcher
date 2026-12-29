package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Calm living-room Ambient Idle Clock screen displaying the time, date, active child profile,
 * family notice board message, bedtime info, and daily routine streak. Tap or press any key to wake.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeAmbientClockScreen(
    currentTime: String,
    profileName: String,
    avatarColorKey: String,
    familyMessage: String,
    bedtimeLabel: String?,
    dailyRoutine: DailyRoutineSummary,
    onWake: () -> Unit,
    messageHeader: String? = null,
    burnInDriftEnabled: Boolean = true,
    isNightDimActive: Boolean = false
) {
    BackHandler {
        onWake()
    }

    val wakeFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            wakeFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    var driftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(burnInDriftEnabled) {
        if (burnInDriftEnabled) {
            while (true) {
                delay(60_000L)
                driftStep = (driftStep + 1) % 12
            }
        } else {
            driftStep = 0
        }
    }
    val (rawDriftX, rawDriftY) = remember(burnInDriftEnabled, driftStep) {
        if (burnInDriftEnabled) computeBurnInDriftOffset(driftStep) else 0f to 0f
    }
    val driftOffsetX by animateDpAsState(
        targetValue = rawDriftX.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "ambientDriftX"
    )
    val driftOffsetY by animateDpAsState(
        targetValue = rawDriftY.dp,
        animationSpec = tween(durationMillis = 1200),
        label = "ambientDriftY"
    )

    val dateFormatter = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
    val todayDateLabel = remember(currentTime) { dateFormatter.format(Date()) }
    val avatarColor = resolveProfileAvatarColor(avatarColorKey)
    val wakeActionLabel = stringResource(R.string.ambient_wake_hint)
    val resolvedHeader = messageHeader ?: stringResource(R.string.ambient_family_note_header)

    val bgTopColor = if (isNightDimActive) Color(0xFF0A0604).copy(alpha = 0.96f) else Color(0xFF0E1629).copy(alpha = 0.88f)
    val bgBottomColor = if (isNightDimActive) Color(0xFF020203).copy(alpha = 0.99f) else Color(0xFF060913).copy(alpha = 0.96f)
    val clockColor = if (isNightDimActive) Color(0xFFFCD9B6).copy(alpha = 0.72f) else Color.White
    val primaryTextColor = if (isNightDimActive) Color(0xFFFDE6CC).copy(alpha = 0.78f) else Color.White
    val subtleTextColor = if (isNightDimActive) Color(0xFFE5C4A1).copy(alpha = 0.56f) else Color.White.copy(alpha = 0.72f)
    val accentTint = if (isNightDimActive) Color(0xFFF59E0B).copy(alpha = 0.82f) else Color(0xFF38BDF8)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ambient_clock_overlay")
            .background(
                Brush.radialGradient(
                    colors = listOf(bgTopColor, bgBottomColor),
                    radius = 1200f
                )
            )
            .focusRequester(wakeFocusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    onWake()
                    true
                } else {
                    false
                }
            }
            .pointerInput(onWake) {
                detectTapGestures(onTap = { onWake() })
            }
            .semantics {
                onClick(label = wakeActionLabel) {
                    onWake()
                    true
                }
            }
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxWidth < 600.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .offset(x = driftOffsetX, y = driftOffsetY)
                .verticalScroll(rememberScrollState())
                .testTag("ambient_clock_drift_container"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 18.dp)
        ) {
            // Active Kid Profile + Bedtime Chip Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(avatarColor.copy(alpha = 0.18f))
                        .border(1.dp, avatarColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(avatarColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profileName.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        )
                    }
                    Text(
                        text = profileName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                }

                if (!bedtimeLabel.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = bedtimeLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
                if (isNightDimActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .testTag("ambient_night_mode_badge")
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.12f))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = accentTint,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.ambient_night_mode_badge),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = accentTint,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            // Giant Living-Room Digital Clock
            Text(
                text = currentTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (isCompact) 42.sp else 76.sp,
                    lineHeight = if (isCompact) 48.sp else 84.sp,
                    fontWeight = FontWeight.ExtraLight,
                    color = clockColor,
                    letterSpacing = (-1.0).sp
                ),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("ambient_clock_time")
            )

            Text(
                text = todayDateLabel,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = subtleTextColor,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.5.sp
                ),
                textAlign = TextAlign.Center
            )

            // Family Notice Board Card
            val displayMessage = familyMessage.ifBlank {
                stringResource(R.string.ambient_default_message)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ambient_family_message_card")
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = if (isNightDimActive) 0.04f else 0.08f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (isNightDimActive) 0.09f else 0.16f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(24.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = resolvedHeader,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = accentTint,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        modifier = Modifier.testTag("ambient_family_note_header")
                    )
                    Text(
                        text = displayMessage,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            color = primaryTextColor,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Chore Progress & Balanced-Viewing Streak Summary Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dailyRoutine.totalChores > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.routine_chores_progress,
                                dailyRoutine.choresCompletedToday,
                                dailyRoutine.totalChores
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                if (dailyRoutine.balancedViewingStreakDays > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentGreen.copy(alpha = 0.18f))
                            .border(1.dp, AccentGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                R.string.routine_streak_days,
                                dailyRoutine.balancedViewingStreakDays
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.ambient_wake_hint),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = Color.White.copy(alpha = 0.52f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("ambient_wake_hint")
            )
        }
    }
}
