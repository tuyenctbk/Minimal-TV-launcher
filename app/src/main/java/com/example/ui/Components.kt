package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import kotlinx.coroutines.delay

// Premium gradient colors for the Elegant Dark TV atmosphere
val CinematicDarkBg = Color(0xFF09090B)       // zinc-950
val CinematicDarkSurface = Color(0xFF18181B)  // zinc-900
val CinematicBlueGlow = Color(0xFF312E81)     // Indigo-900
val CinematicVioletGlow = Color(0xFF4F46E5)   // Indigo-600
val AccentOrange = Color(0xFF6366F1)           // Indigo-500 branding
val AccentGreen = Color(0xFF10B981)            // Emerald-500

// Helper function to safely convert standard drawable to ImageBitmap for Compose Image
fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
        return drawable.bitmap.asImageBitmap()
    }
    val width = drawable.intrinsicWidth.coerceIn(96, 256)
    val height = drawable.intrinsicHeight.coerceIn(96, 256)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap.asImageBitmap()
}

/**
 * TV Focusable Card which scales up and shows a thick high-contrast border
 * when selected, ideal for remote control focus indicators.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TvFocusableCard(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    testTag: String = "",
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.09f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tvCardScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.5.dp else 1.dp,
        animationSpec = tween(durationMillis = 160),
        label = "tvCardBorderWidth"
    )
    val elevation by animateDpAsState(
        targetValue = if (isFocused) 14.dp else 2.dp,
        animationSpec = tween(durationMillis = 180),
        label = "tvCardElevation"
    )
    val containerColor by animateColorAsState(
        targetValue = if (isFocused) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = 160),
        label = "tvCardContainerColor"
    )
    val borderColors = if (isFocused) {
        listOf(Color(0xFF38BDF8), MaterialTheme.colorScheme.primary, Color(0xFFA5B4FC))
    } else {
        listOf(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    }

    Card(
        modifier = modifier
            .testTag(testTag)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(borderColors),
                shape = RoundedCornerShape(16.dp)
            )
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .focusable(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isFocused) {
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            content(isFocused)
        }
    }
}

/**
 * Custom TV-friendly Numeric PIN Entry Dialog.
 * Uses a grid layout that can be navigated with remote controllers (D-pad).
 */
@Composable
fun TvPinPadDialog(
    title: String = stringResource(R.string.pin_dialog_title_default),
    expectedLength: Int = 4,
    errorText: String = "",
    errorTrigger: Int = 0,
    lockoutUntilMs: Long = 0L,
    onDismiss: () -> Unit,
    onPinEntered: (String) -> Unit,
    onForgotPinClicked: (() -> Unit)? = null
) {
    var enteredText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var lockoutSecondsLeft by remember(lockoutUntilMs) {
        mutableIntStateOf(
            if (lockoutUntilMs > System.currentTimeMillis()) {
                ((lockoutUntilMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            } else {
                0
            }
        )
    }
    val shakeOffset = remember { Animatable(0f) }
    val firstKeyFocusRequester = remember { FocusRequester() }

    LaunchedEffect(lockoutUntilMs) {
        while (lockoutUntilMs > System.currentTimeMillis()) {
            val remaining = ((lockoutUntilMs - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            lockoutSecondsLeft = remaining
            if (remaining <= 0) break
            delay(1000L)
        }
        lockoutSecondsLeft = 0
    }

    LaunchedEffect(Unit) {
        try {
            firstKeyFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(errorTrigger) {
        if (errorTrigger > 0) {
            errorMessage = errorText
            enteredText = ""
            for (delta in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(durationMillis = 40))
            }
        }
    }

    val isLockedOut = lockoutSecondsLeft > 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .wrapContentHeight()
                .padding(16.dp)
                .graphicsLayer { translationX = shakeOffset.value },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )

                // Entered dots representation with smooth pop animation
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until expectedLength) {
                        val active = i < enteredText.length
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                errorMessage.isNotEmpty() -> MaterialTheme.colorScheme.error
                                active -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                            },
                            animationSpec = tween(150),
                            label = "pinDotColor_$i"
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (active) 1.25f else 1.0f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "pinDotScale_$i"
                        )
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .scale(dotScale)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                if (isLockedOut) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.pin_lockout_message, lockoutSecondsLeft),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // 3x4 layout for digits, back, and clear
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("Clear", "0", "Delete")
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    keys.forEach { rowKeys ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            rowKeys.forEach { key ->
                                var isBtnFocused by remember { mutableStateOf(false) }
                                val btnScale by animateFloatAsState(
                                    targetValue = if (isBtnFocused) 1.07f else 1.0f,
                                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                    label = "pinKeyScale_$key"
                                )
                                val btnBg by animateColorAsState(
                                    targetValue = if (isBtnFocused) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    },
                                    animationSpec = tween(120),
                                    label = "pinKeyBg_$key"
                                )
                                val btnTextCol = if (isBtnFocused) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }

                                val keyModifier = if (key == "1") {
                                    Modifier.focusRequester(firstKeyFocusRequester)
                                } else {
                                    Modifier
                                }

                                Box(
                                    modifier = keyModifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .scale(if (isLockedOut) 1.0f else btnScale)
                                        .alpha(if (isLockedOut) 0.45f else 1.0f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(btnBg)
                                        .border(
                                            width = if (isBtnFocused && !isLockedOut) 2.dp else 1.dp,
                                            color = if (isBtnFocused && !isLockedOut) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .onFocusChanged { isBtnFocused = it.isFocused }
                                        .focusable(enabled = !isLockedOut)
                                        .clickable(enabled = !isLockedOut) {
                                            when (key) {
                                                "Clear" -> {
                                                    enteredText = ""
                                                    errorMessage = ""
                                                }
                                                "Delete" -> {
                                                    if (enteredText.isNotEmpty()) {
                                                        enteredText = enteredText.dropLast(1)
                                                    }
                                                    errorMessage = ""
                                                }
                                                else -> {
                                                    if (enteredText.length < expectedLength) {
                                                        enteredText += key
                                                        errorMessage = ""
                                                    }
                                                    if (enteredText.length == expectedLength) {
                                                        onPinEntered(enteredText)
                                                        enteredText = ""
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (key == "Delete") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = stringResource(R.string.pin_key_delete),
                                            tint = btnTextCol
                                        )
                                    } else {
                                        Text(
                                            text = if (key == "Clear") stringResource(R.string.pin_key_clear) else key,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = btnTextCol
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Forgot PIN action button
                if (onForgotPinClicked != null) {
                    var isForgotFocused by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isForgotFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
                            .border(
                                width = if (isForgotFocused) 1.dp else 0.dp,
                                color = if (isForgotFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .onFocusChanged { isForgotFocused = it.isFocused }
                            .focusable()
                            .clickable { onForgotPinClicked() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.forgot_pin_security_btn),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                // Explicit D-pad friendly cancel button
                var isCancelFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCancelFocused) MaterialTheme.colorScheme.error else Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isCancelFocused = it.isFocused }
                        .border(
                            width = 1.dp,
                            color = if (isCancelFocused) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        )
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = if (isCancelFocused) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * TV-Friendly PIN Recovery Dialog using a parent-configured secret security question.
 * Never reveals any secret or OTP on screen, closing child bypass loopholes.
 */
@Composable
fun TvPinRecoveryDialog(
    securityQuestion: String,
    hasSecurityQuestionConfigured: Boolean,
    onDismiss: () -> Unit,
    onVerifyAnswer: (answer: String, onResult: (Boolean) -> Unit) -> Unit,
    onResetPin: (answer: String, newPin: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    var step by remember { mutableIntStateOf(1) } // 1 = Answer Security Question, 2 = Set New PIN
    var answerInput by remember { mutableStateOf("") }
    var verifiedAnswer by remember { mutableStateOf("") }
    var newPinText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var failedAnswerAttempts by remember { mutableIntStateOf(0) }
    var answerCooldownSeconds by remember { mutableIntStateOf(0) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(answerCooldownSeconds) {
        if (answerCooldownSeconds > 0) {
            delay(1000L)
            answerCooldownSeconds -= 1
        }
    }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            for (delta in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) {
                shakeOffset.animateTo(delta, animationSpec = tween(durationMillis = 36))
            }
        }
    }

    val incorrectAnswerErr = stringResource(R.string.security_q_wrong_answer)
    val pinLengthErrMsg = stringResource(R.string.recovery_err_pin_length)
    val resetFailedErr = stringResource(R.string.security_q_reset_failed)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .wrapContentHeight()
                .padding(16.dp)
                .graphicsLayer { translationX = shakeOffset.value },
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = if (hasSecurityQuestionConfigured) Icons.Default.VerifiedUser else Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )

                Text(
                    text = when {
                        !hasSecurityQuestionConfigured -> stringResource(R.string.recovery_not_configured_title)
                        step == 1 -> stringResource(R.string.security_q_recovery_title)
                        else -> stringResource(R.string.recovery_step_3_title)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )

                if (!hasSecurityQuestionConfigured) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.recovery_not_configured_desc),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                } else if (step == 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.security_q_prompt_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = securityQuestion,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it
                            errorMessage = ""
                        },
                        enabled = answerCooldownSeconds == 0,
                        placeholder = { Text(stringResource(R.string.security_q_answer_placeholder)) },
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
                            .testTag("security_answer_input")
                    )

                    if (answerCooldownSeconds > 0) {
                        Text(
                            text = stringResource(R.string.pin_lockout_message, answerCooldownSeconds),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                    } else if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }

                    var isVerifyFocused by remember { mutableStateOf(false) }
                    val canVerify = answerInput.isNotBlank() && answerCooldownSeconds == 0
                    Button(
                        onClick = {
                            val candidate = answerInput.trim()
                            onVerifyAnswer(candidate) { matched ->
                                if (matched) {
                                    verifiedAnswer = candidate
                                    errorMessage = ""
                                    failedAnswerAttempts = 0
                                    step = 2
                                } else {
                                    failedAnswerAttempts += 1
                                    if (failedAnswerAttempts >= 3) {
                                        answerCooldownSeconds = 15
                                        failedAnswerAttempts = 0
                                    }
                                    errorMessage = incorrectAnswerErr
                                    answerInput = ""
                                    shakeTrigger += 1
                                }
                            }
                        },
                        enabled = canVerify,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("verify_security_answer_button")
                            .onFocusChanged { isVerifyFocused = it.isFocused }
                            .border(
                                width = if (isVerifyFocused) 2.dp else 0.dp,
                                color = Color.White,
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.security_q_verify_btn),
                            color = if (canVerify) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.security_q_verified_prompt),
                        style = MaterialTheme.typography.bodyMedium.copy(color = AccentGreen),
                        textAlign = TextAlign.Center
                    )

                    // 4-digit PIN representation
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 0 until 4) {
                            val filled = i < newPinText.length
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f))
                            )
                        }
                    }

                    if (errorMessage.isNotEmpty()) {
                        Text(text = errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("Clear", "0", "Delete")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        keys.forEach { rowKeys ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowKeys.forEach { key ->
                                    var isFocused by remember { mutableStateOf(false) }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                            .onFocusChanged { isFocused = it.isFocused }
                                            .focusable()
                                            .clickable {
                                                errorMessage = ""
                                                when (key) {
                                                    "Clear" -> newPinText = ""
                                                    "Delete" -> if (newPinText.isNotEmpty()) newPinText = newPinText.dropLast(1)
                                                    else -> {
                                                        if (newPinText.length < 4) newPinText += key
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key == "Delete") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = stringResource(R.string.pin_key_delete),
                                                tint = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = if (key == "Clear") stringResource(R.string.pin_key_clear) else key,
                                                color = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    var isSaveFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = {
                            if (newPinText.length == 4) {
                                onResetPin(
                                    verifiedAnswer,
                                    newPinText,
                                    { onDismiss() },
                                    { err -> errorMessage = err.ifBlank { resetFailedErr } }
                                )
                            } else {
                                errorMessage = pinLengthErrMsg
                            }
                        },
                        enabled = newPinText.length == 4,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (newPinText.length == 4) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .onFocusChanged { isSaveFocused = it.isFocused }
                            .border(
                                width = if (isSaveFocused) 2.dp else 1.dp,
                                color = if (isSaveFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        Text(
                            text = stringResource(R.string.recovery_btn_save),
                            color = if (newPinText.length == 4) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Close / Cancel
                var isCloseFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onFocusChanged { isCloseFocused = it.isFocused }
                        .border(
                            width = 1.dp,
                            color = if (isCloseFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp)
                        )
                ) {
                    Text(stringResource(R.string.btn_close), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))
                }
            }
        }
    }
}

/**
 * TV Fullscreen Lock Screen showing Screen Time limits or Bedtime rest messages.
 */
@Composable
fun FullscreenLockOverlay(
    reason: LockReason,
    pauseRemainingMs: Long = -1L,
    customMessage: String = "",
    morningAlarmUnlockLabel: String = "",
    onBypassClicked: () -> Unit
) {
    val bgStart = MaterialTheme.colorScheme.surface
    val bgEnd = MaterialTheme.colorScheme.background
    val entranceScale = remember { Animatable(0.92f) }
    val entranceAlpha = remember { Animatable(0f) }
    val bypassFocusRequester = remember { FocusRequester() }

    LaunchedEffect(reason) {
        entranceAlpha.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(reason) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        try {
            bypassFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(bgStart, bgEnd),
                    radius = 1200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .scale(entranceScale.value)
                .alpha(entranceAlpha.value)
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
        ) {
            val icon = when (reason) {
                LockReason.PAUSED -> Icons.Default.PauseCircle
                LockReason.BEDTIME -> Icons.Default.Bedtime
                LockReason.MORNING_ALARM -> Icons.Default.Alarm
                else -> Icons.Default.Timer
            }
            val title = when (reason) {
                LockReason.PAUSED -> stringResource(R.string.lock_paused_title)
                LockReason.BEDTIME -> stringResource(R.string.lock_bedtime_title)
                LockReason.MORNING_ALARM -> stringResource(R.string.lock_morning_alarm_title)
                else -> stringResource(R.string.lock_screentime_title)
            }
            val defaultDesc = when (reason) {
                LockReason.PAUSED -> stringResource(R.string.lock_paused_desc)
                LockReason.BEDTIME -> stringResource(R.string.lock_bedtime_desc)
                LockReason.MORNING_ALARM -> stringResource(R.string.lock_morning_alarm_desc)
                else -> stringResource(R.string.lock_screentime_desc)
            }
            val desc = if (customMessage.isNotBlank() && (reason == LockReason.BEDTIME || reason == LockReason.MORNING_ALARM)) {
                customMessage
            } else {
                defaultDesc
            }
            val accentColor = when (reason) {
                LockReason.PAUSED -> MaterialTheme.colorScheme.primary
                LockReason.BEDTIME -> CinematicVioletGlow
                LockReason.MORNING_ALARM -> Color(0xFFF59E0B)
                else -> AccentOrange
            }
            val actionLabel = if (reason == LockReason.PAUSED) {
                stringResource(R.string.btn_resume_tv)
            } else {
                stringResource(R.string.btn_parental_override)
            }

            Box(
                modifier = Modifier
                    .size(124.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(2.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("lock_overlay_title")
            )

            Text(
                text = desc,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .testTag("lock_overlay_message")
            )

            if (reason == LockReason.MORNING_ALARM && morningAlarmUnlockLabel.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .testTag("lock_morning_alarm_unlock_pill")
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.16f))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.morning_alarm_unlocks_at, morningAlarmUnlockLabel),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color(0xFFF59E0B),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            if (reason == LockReason.PAUSED && pauseRemainingMs > 0L) {
                val totalSecs = ((pauseRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                val mins = totalSecs / 60
                val secs = totalSecs % 60
                val countdownText = if (mins > 0) {
                    stringResource(R.string.lock_paused_countdown, mins, secs)
                } else {
                    stringResource(R.string.lock_paused_countdown_secs, secs)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .testTag("lock_paused_countdown_pill")
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            var isBypassBtnFocused by remember { mutableStateOf(false) }
            val bypassScale by animateFloatAsState(
                targetValue = if (isBypassBtnFocused) 1.08f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "bypassScale"
            )

            Button(
                onClick = onBypassClicked,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBypassBtnFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .testTag("lock_override_button")
                    .focusRequester(bypassFocusRequester)
                    .scale(bypassScale)
                    .onFocusChanged { isBypassBtnFocused = it.isFocused }
                    .border(
                        width = 2.dp,
                        color = if (isBypassBtnFocused) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (reason == LockReason.PAUSED) Icons.Default.PlayArrow else Icons.Default.SupervisorAccount,
                        contentDescription = null,
                        tint = if (isBypassBtnFocused) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isBypassBtnFocused) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

/**
 * TV App Options Dialog allowing parents/users to launch, toggle block, view info, or uninstall an app.
 */
@Composable
fun TvAppOptionsDialog(
    appName: String,
    packageName: String,
    icon: Drawable,
    isBlocked: Boolean,
    isPinned: Boolean = false,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onTogglePin: (() -> Unit)? = null,
    onToggleBlock: () -> Unit,
    onUninstallApp: () -> Unit,
    onAppInfo: () -> Unit
) {
    val openFocusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        try {
            openFocusRequester.requestFocus()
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
                .widthIn(max = 440.dp)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header with App Icon and Names (cached ImageBitmap)
                val cachedIconBitmap = remember(packageName, icon) { drawableToImageBitmap(icon) }
                androidx.compose.foundation.Image(
                    bitmap = cachedIconBitmap,
                    contentDescription = appName,
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Action 1: Open App
                var isOpenFocused by remember { mutableStateOf(false) }
                val openScale by animateFloatAsState(
                    targetValue = if (isOpenFocused) 1.03f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "appOptOpenScale"
                )
                Button(
                    onClick = onOpenApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOpenFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(openFocusRequester)
                        .scale(openScale)
                        .onFocusChanged { isOpenFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isOpenFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = if (isOpenFocused) Color.White else MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_dialog_open),
                        color = if (isOpenFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Action 1b: Pin / Unpin Favorite
                if (onTogglePin != null) {
                    var isPinFocused by remember { mutableStateOf(false) }
                    Button(
                        onClick = onTogglePin,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPinFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_option_pin_toggle")
                            .onFocusChanged { isPinFocused = it.isFocused }
                            .border(
                                1.dp,
                                if (isPinFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Icon(
                            imageVector = if (isPinned) Icons.Default.Star else Icons.Default.StarOutline,
                            contentDescription = null,
                            tint = if (isPinFocused) Color.White else Color(0xFFF59E0B)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isPinned) stringResource(R.string.app_dialog_unpin) else stringResource(R.string.app_dialog_pin),
                            color = if (isPinFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Action 2: Block / Unblock Toggle
                var isBlockFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onToggleBlock,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBlockFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isBlockFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isBlockFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(
                        imageVector = if (isBlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isBlockFocused) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBlocked) stringResource(R.string.app_dialog_unblock) else stringResource(R.string.app_dialog_block),
                        color = if (isBlockFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Action 3: App Info / Settings
                var isInfoFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onAppInfo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isInfoFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isInfoFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isInfoFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = if (isInfoFocused) Color.White else MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_dialog_info),
                        color = if (isInfoFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Action 4: Uninstall from TV
                var isUninstallFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onUninstallApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isUninstallFocused) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isUninstallFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isUninstallFocused) Color.White else MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = if (isUninstallFocused) Color.White else MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.app_dialog_uninstall),
                        color = if (isUninstallFocused) Color.White else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Action 5: Cancel / Dismiss
                var isCancelFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isCancelFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isCancelFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                            RoundedCornerShape(8.dp)
                        )
                ) {
                    Text(
                        text = stringResource(R.string.btn_cancel),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
