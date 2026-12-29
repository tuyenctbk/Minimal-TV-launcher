package com.example.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ParentalSettings
import java.util.Locale

@Composable
fun PauseAndFocusDialog(
    isHomeworkMode: Boolean,
    onDismiss: () -> Unit,
    onSelectBreakDuration: (durationMinutes: Int) -> Unit,
    onToggleHomeworkMode: (enabled: Boolean) -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            firstFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .wrapContentHeight()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PauseCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.pause_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.pause_dialog_desc),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Timed Break Duration Grid (2x2)
                val breakOptions = listOf(
                    15 to R.string.pause_option_15m,
                    30 to R.string.pause_option_30m,
                    60 to R.string.pause_option_60m,
                    0 to R.string.pause_option_indefinite
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    breakOptions.chunked(2).forEachIndexed { rowIndex, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEachIndexed { colIndex, (minutes, labelRes) ->
                                var isFocused by remember { mutableStateOf(false) }
                                val scale by animateFloatAsState(
                                    targetValue = if (isFocused) 1.04f else 1.0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "breakOptionScale_$minutes"
                                )
                                val btnModifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .scale(scale)
                                    .testTag("pause_option_${minutes}m")
                                    .then(if (rowIndex == 0 && colIndex == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .border(
                                        width = if (isFocused) 2.dp else 1.dp,
                                        color = if (isFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                Button(
                                    onClick = { onSelectBreakDuration(minutes) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = btnModifier
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (minutes > 0) Icons.Default.Timer else Icons.Default.PauseCircle,
                                            contentDescription = null,
                                            tint = if (isFocused) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(labelRes),
                                            color = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                // Homework Mode Section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isHomeworkMode) {
                                AccentGreen.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isHomeworkMode) AccentGreen.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = if (isHomeworkMode) AccentGreen else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.homework_mode_title),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = stringResource(R.string.homework_mode_desc),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                            )
                        )
                    }
                }

                var isHomeworkFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = { onToggleHomeworkMode(!isHomeworkMode) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            isHomeworkFocused -> MaterialTheme.colorScheme.primary
                            isHomeworkMode -> AccentGreen
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                        }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("homework_mode_dialog_toggle")
                        .onFocusChanged { isHomeworkFocused = it.isFocused }
                        .border(
                            width = if (isHomeworkFocused) 2.dp else 0.dp,
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isHomeworkMode) R.string.homework_mode_turn_off else R.string.homework_mode_turn_on
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                var isCancelFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onFocusChanged { isCancelFocused = it.isFocused }
                        .border(
                            width = 1.dp,
                            color = if (isCancelFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}

@Composable
fun ScreentimeStatusCard(
    settings: ParentalSettings,
    remainingMs: Long,
    isBypassed: Boolean,
    onExtendClicked: () -> Unit
) {
    var isPillFocused by remember { mutableStateOf(false) }

    val containerBg = if (isBypassed) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(containerBg)
            .border(
                width = if (isPillFocused) 2.dp else 1.dp,
                color = if (isPillFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(27.dp)
            )
            .onFocusChanged { isPillFocused = it.isFocused }
            .focusable()
            .clickable {
                if (settings.dailyLimitMinutes > 0 && !isBypassed) {
                    onExtendClicked()
                }
            }
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        val icon = if (isBypassed) Icons.Default.SupervisorAccount else Icons.Default.Shield
        val color = if (isBypassed) MaterialTheme.colorScheme.primary else AccentGreen

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )

        Column {
            Text(
                text = if (isBypassed) stringResource(R.string.supervisor_mode) else stringResource(R.string.remaining_screentime),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontWeight = FontWeight.Medium
                )
            )

            val text = when {
                isBypassed -> stringResource(R.string.unlimited_session)
                settings.dailyLimitMinutes == 0 -> stringResource(R.string.unlimited_play)
                else -> {
                    val remainingMins = (remainingMs / (60 * 1000L)).toInt()
                    val remainingSecs = ((remainingMs % (60 * 1000L)) / 1000L).toInt()
                    if (remainingMins > 0) stringResource(R.string.remaining_mins, remainingMins) else stringResource(R.string.remaining_secs, remainingSecs)
                }
            }

            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        // If child screentime has a countdown limit, display a quick "+15" pill parents can click easily
        if (settings.dailyLimitMinutes > 0 && !isBypassed) {
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(R.string.plus_mins_short, 15),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = AccentOrange
                    )
                )
            }
        }
    }
}

internal fun launchApp(
    context: Context,
    app: LauncherAppItem,
    viewModel: LauncherViewModel
) {
    try {
        val pm = context.packageManager
        val launchIntent = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
            ?: Intent(Intent.ACTION_MAIN).apply {
                component = ComponentName(app.packageName, app.activityName)
                addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            }
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launchIntent)
        viewModel.logAppLaunch(app.packageName, app.appName)
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.toast_launch_failed, e.message ?: ""), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun LauncherAppGridTile(
    app: LauncherAppItem,
    isCompact: Boolean,
    gridDensity: String = "COMFORTABLE",
    isBypassed: Boolean,
    onLaunch: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cachedBitmap = remember(app.packageName, app.icon) {
        drawableToImageBitmap(app.icon)
    }
    val normalizedDensity = gridDensity.uppercase(Locale.ROOT)
    val tileCardSize = when (normalizedDensity) {
        "COMPACT" -> if (isCompact) 66.dp else 78.dp
        "LARGE" -> if (isCompact) 96.dp else 118.dp
        else -> if (isCompact) 78.dp else 94.dp
    }
    val tileIconSize = when (normalizedDensity) {
        "COMPACT" -> if (isCompact) 34.dp else 40.dp
        "LARGE" -> if (isCompact) 50.dp else 62.dp
        else -> if (isCompact) 40.dp else 48.dp
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        TvFocusableCard(
            onClick = onLaunch,
            onLongClick = onLongPress,
            modifier = Modifier.size(tileCardSize),
            testTag = "app_item_${app.packageName}"
        ) { isFocused ->
            val iconScale by animateFloatAsState(
                targetValue = if (isFocused) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "appIconScale"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    bitmap = cachedBitmap,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(tileIconSize)
                        .scale(iconScale)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            // Star badge if pinned to favorites
            if (app.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(20.dp)
                        .background(Color(0xFFF59E0B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = stringResource(R.string.app_pinned_badge),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            // Draw restricted small icon badge if blocked or daily limit exhausted
            if (app.isBlocked || app.isDailyLimitReached) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .background(if (app.isBlocked) AccentOrange else Color(0xFFF43F5E), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (app.isBlocked) Icons.Default.Lock else Icons.Default.TimerOff,
                        contentDescription = if (app.isBlocked) {
                            stringResource(R.string.app_blocked_badge)
                        } else {
                            stringResource(R.string.app_limit_badge_reached)
                        },
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else if (app.dailyLimitMinutes > 0 && !isBypassed) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_limit_badge_mins, app.remainingAppMinutes),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (app.remainingAppMinutes <= 5) Color(0xFFF59E0B) else Color.White
                        )
                    )
                }
            }
        }

        Text(
            text = app.appName,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )

        Text(
            text = getCategoryLabel(app.category),
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
