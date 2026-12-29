package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

private const val TOTAL_ONBOARDING_STEPS = 4

@Composable
fun OnboardingScreen(
    initialThemeMode: String,
    initialDailyLimitMinutes: Int,
    onPreviewThemeChange: (String) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit = {},
    onBackFromFirstStep: (() -> Unit)? = null,
    onComplete: (
        themeMode: String,
        dailyLimitMinutes: Int,
        customPin: String?,
        securityQuestion: String?,
        securityAnswer: String?
    ) -> Unit
) {
    var currentStep by remember { mutableIntStateOf(0) }
    var selectedTheme by remember { mutableStateOf(initialThemeMode) }
    var selectedLimit by remember { mutableIntStateOf(initialDailyLimitMinutes) }
    var customPin by remember { mutableStateOf("") }
    var disclosureAccepted by remember { mutableStateOf(true) }

    val presetQuestions = listOf(
        stringResource(R.string.security_q_preset_1),
        stringResource(R.string.security_q_preset_2),
        stringResource(R.string.security_q_preset_3),
        stringResource(R.string.security_q_preset_4)
    )
    var selectedQuestionIndex by remember { mutableIntStateOf(0) }
    var securityAnswer by remember { mutableStateOf("") }

    val primaryActionFocusRequester = remember { FocusRequester() }

    BackHandler(enabled = currentStep > 0 || onBackFromFirstStep != null) {
        if (currentStep > 0) {
            currentStep = (currentStep - 1).coerceAtLeast(0)
        } else {
            onBackFromFirstStep?.invoke()
        }
    }

    LaunchedEffect(currentStep) {
        try {
            primaryActionFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    ),
                    radius = 1400f
                )
            )
    ) {
        val isCompact = maxWidth < 640.dp
        val horizontalPadding = if (isCompact) 20.dp else 48.dp
        val verticalPadding = if (isCompact) 18.dp else 28.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Brand pill + Step indicator + Skip button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_background),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.onboarding_step_indicator,
                                currentStep + 1,
                                TOTAL_ONBOARDING_STEPS
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }

                // Step progress dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TOTAL_ONBOARDING_STEPS) { index ->
                        val isActive = index == currentStep
                        val isDone = index < currentStep
                        val dotWidth by animateDpAsState(
                            targetValue = if (isActive) 28.dp else 8.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "onboardingDotWidth_$index"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                isActive -> MaterialTheme.colorScheme.primary
                                isDone -> AccentGreen
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                            },
                            animationSpec = tween(220),
                            label = "onboardingDotColor_$index"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Skip Setup button (always accessible on TV remote)
                var isSkipFocused by remember { mutableStateOf(false) }
                val skipScale by animateFloatAsState(
                    targetValue = if (isSkipFocused) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "skipScale"
                )
                val canSkip = !(currentStep == 1 && !disclosureAccepted)
                Box(
                    modifier = Modifier
                        .scale(skipScale)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isSkipFocused && canSkip) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = if (canSkip) 0.6f else 0.3f)
                        )
                        .border(
                            width = if (isSkipFocused && canSkip) 2.dp else 1.dp,
                            color = if (isSkipFocused && canSkip) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .onFocusChanged { isSkipFocused = it.isFocused }
                        .focusable(enabled = canSkip)
                        .clickable(enabled = canSkip) {
                            onComplete(selectedTheme, selectedLimit, null, null, null)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_btn_skip),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSkipFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                    )
                }
            }

            // Center animated content stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 980.dp)
                    .padding(vertical = if (isCompact) 12.dp else 20.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        val slideIn = slideInHorizontally(
                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                        ) { width -> if (forward) width / 8 else -width / 8 }
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        ) { width -> if (forward) -width / 8 else width / 8 }
                        (fadeIn(tween(260)) + slideIn) togetherWith (fadeOut(tween(180)) + slideOut)
                    },
                    label = "onboardingStepTransition"
                ) { step ->
                    when (step) {
                        0 -> WelcomeStepContent(isCompact = isCompact)
                        1 -> SupervisionDisclosureStepContent(
                            accepted = disclosureAccepted,
                            onToggleAccepted = { disclosureAccepted = !disclosureAccepted }
                        )
                        2 -> QuickSetupStepContent(
                            isCompact = isCompact,
                            selectedTheme = selectedTheme,
                            selectedLimit = selectedLimit,
                            onSelectTheme = { mode ->
                                selectedTheme = mode
                                onPreviewThemeChange(mode)
                            },
                            onSelectLimit = { mins -> selectedLimit = mins },
                            onOpenDefaultHomeSettings = onOpenDefaultHomeSettings
                        )
                        else -> PinSetupStepContent(
                            pinText = customPin,
                            onPinChanged = { customPin = it },
                            selectedQuestion = presetQuestions[selectedQuestionIndex % presetQuestions.size],
                            onCycleQuestion = {
                                selectedQuestionIndex = (selectedQuestionIndex + 1) % presetQuestions.size
                            },
                            securityAnswer = securityAnswer,
                            onSecurityAnswerChanged = { securityAnswer = it }
                        )
                    }
                }
            }

            // Bottom Navigation Bar (Back + Primary Action)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 980.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStep > 0) {
                    var isBackFocused by remember { mutableStateOf(false) }
                    val backScale by animateFloatAsState(
                        targetValue = if (isBackFocused) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "onboardingBackScale"
                    )
                    Button(
                        onClick = { currentStep -= 1 },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBackFocused) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        modifier = Modifier
                            .scale(backScale)
                            .onFocusChanged { isBackFocused = it.isFocused }
                            .border(
                                width = if (isBackFocused) 2.dp else 1.dp,
                                color = if (isBackFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.onboarding_btn_back),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                val isLastStep = currentStep == TOTAL_ONBOARDING_STEPS - 1
                val canProceed = when (currentStep) {
                    1 -> disclosureAccepted
                    else -> true
                }
                var isNextFocused by remember { mutableStateOf(false) }
                val nextScale by animateFloatAsState(
                    targetValue = if (isNextFocused) 1.06f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "onboardingNextScale"
                )
                Button(
                    onClick = {
                        if (isLastStep) {
                            val cleanAnswer = securityAnswer.trim().takeIf { it.length >= 2 }
                            val chosenQuestion = if (cleanAnswer != null) {
                                presetQuestions[selectedQuestionIndex % presetQuestions.size]
                            } else {
                                null
                            }
                            onComplete(
                                selectedTheme,
                                selectedLimit,
                                customPin.takeIf { it.length == 4 },
                                chosenQuestion,
                                cleanAnswer
                            )
                        } else {
                            currentStep += 1
                        }
                    },
                    enabled = canProceed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                    modifier = Modifier
                        .focusRequester(primaryActionFocusRequester)
                        .scale(nextScale)
                        .onFocusChanged { isNextFocused = it.isFocused }
                        .border(
                            width = if (isNextFocused) 2.5.dp else 1.dp,
                            color = if (isNextFocused) Color.White else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Text(
                        text = if (isLastStep) {
                            stringResource(R.string.onboarding_btn_finish)
                        } else {
                            stringResource(R.string.onboarding_btn_next)
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLastStep) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStepContent(isCompact: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (isCompact) 14.dp else 22.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = (if (isCompact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineLarge).copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.onboarding_welcome_desc),
            style = MaterialTheme.typography.bodyLarge.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f)
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 720.dp)
        )

        val cards = listOf(
            Triple(
                Icons.Default.GridView,
                stringResource(R.string.onboarding_feature_clean_title),
                stringResource(R.string.onboarding_feature_clean_desc)
            ),
            Triple(
                Icons.Default.Shield,
                stringResource(R.string.onboarding_feature_guard_title),
                stringResource(R.string.onboarding_feature_guard_desc)
            ),
            Triple(
                Icons.Default.PrivacyTip,
                stringResource(R.string.onboarding_feature_privacy_title),
                stringResource(R.string.onboarding_feature_privacy_desc)
            )
        )

        if (isCompact) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                cards.forEach { (icon, title, desc) ->
                    OnboardingFeatureCard(icon = icon, title = title, desc = desc, modifier = Modifier.fillMaxWidth())
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                cards.forEach { (icon, title, desc) ->
                    OnboardingFeatureCard(icon = icon, title = title, desc = desc, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
            RoundedCornerShape(18.dp)
        ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    lineHeight = 18.sp
                )
            )
        }
    }
}

@Composable
private fun SupervisionDisclosureStepContent(
    accepted: Boolean,
    onToggleAccepted: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }

        Text(
            text = stringResource(R.string.onboarding_disclosure_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.onboarding_disclosure_desc),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f)
            ),
            textAlign = TextAlign.Center
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listOf(
                    R.string.onboarding_disclosure_point_1,
                    R.string.onboarding_disclosure_point_2,
                    R.string.onboarding_disclosure_point_3
                ).forEach { pointRes ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(pointRes),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }

        var isConsentFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (accepted) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    width = if (isConsentFocused) 2.dp else 1.dp,
                    color = if (isConsentFocused) Color.White else if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp)
                )
                .onFocusChanged { isConsentFocused = it.isFocused }
                .focusable()
                .clickable { onToggleAccepted() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (accepted) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (accepted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.onboarding_disclosure_consent),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
private fun QuickSetupStepContent(
    isCompact: Boolean,
    selectedTheme: String,
    selectedLimit: Int,
    onSelectTheme: (String) -> Unit,
    onSelectLimit: (Int) -> Unit,
    onOpenDefaultHomeSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 860.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.onboarding_setup_title),
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.onboarding_setup_desc),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.onboarding_theme_section),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                Triple("DARK", Icons.Default.DarkMode, R.string.theme_dark_title),
                Triple("LIGHT", Icons.Default.LightMode, R.string.theme_light_title)
            ).forEach { (mode, icon, labelRes) ->
                val isSelected = selectedTheme == mode
                var isFocused by remember { mutableStateOf(false) }
                val scale by animateFloatAsState(
                    targetValue = if (isFocused) 1.03f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "onboardThemeScale_$mode"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .scale(scale)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(
                            width = if (isFocused || isSelected) 2.dp else 1.dp,
                            color = if (isFocused) Color.White else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .onFocusChanged { isFocused = it.isFocused }
                        .focusable()
                        .clickable { onSelectTheme(mode) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.selected_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.onboarding_limit_section),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            modifier = Modifier.fillMaxWidth()
        )

        val quickLimits = listOf(0, 30, 60, 120)
        if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                quickLimits.forEach { mins ->
                    OnboardingLimitOption(
                        minutes = mins,
                        isSelected = selectedLimit == mins,
                        onSelect = { onSelectLimit(mins) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                quickLimits.forEach { mins ->
                    OnboardingLimitOption(
                        minutes = mins,
                        isSelected = selectedLimit == mins,
                        onSelect = { onSelectLimit(mins) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingLimitOption(
    minutes: Int,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "onboardLimitScale_$minutes"
    )
    Row(
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onSelect() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (minutes == 0) Icons.Default.AllInclusive else Icons.Default.Timer,
            contentDescription = null,
            tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (minutes == 0) stringResource(R.string.unlimited_play) else stringResource(R.string.screentime_limit_minutes, minutes),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        )
    }
}

@Composable
private fun PinSetupStepContent(
    pinText: String,
    onPinChanged: (String) -> Unit,
    selectedQuestion: String,
    onCycleQuestion: () -> Unit,
    securityAnswer: String,
    onSecurityAnswerChanged: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }

        Text(
            text = stringResource(R.string.onboarding_pin_title),
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(R.string.onboarding_pin_desc),
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
            ),
            textAlign = TextAlign.Center
        )

        // 4-digit PIN dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 4) {
                val active = i < pinText.length
                val dotScale by animateFloatAsState(
                    targetValue = if (active) 1.25f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "onboardPinDot_$i"
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .scale(dotScale)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                        )
                )
            }
        }

        Text(
            text = if (pinText.length == 4) {
                stringResource(R.string.onboarding_pin_custom_ready)
            } else {
                stringResource(R.string.onboarding_pin_default_note)
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (pinText.length == 4) AccentGreen else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        )

        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("Clear", "0", "Delete")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            keys.forEach { rowKeys ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowKeys.forEach { key ->
                        var isKeyFocused by remember { mutableStateOf(false) }
                        val keyScale by animateFloatAsState(
                            targetValue = if (isKeyFocused) 1.07f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "onboardKeyScale_$key"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .scale(keyScale)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isKeyFocused) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                )
                                .border(
                                    width = if (isKeyFocused) 2.dp else 1.dp,
                                    color = if (isKeyFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged { isKeyFocused = it.isFocused }
                                .focusable()
                                .clickable {
                                    when (key) {
                                        "Clear" -> onPinChanged("")
                                        "Delete" -> if (pinText.isNotEmpty()) onPinChanged(pinText.dropLast(1))
                                        else -> if (pinText.length < 4) onPinChanged(pinText + key)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (key == "Delete") {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = stringResource(R.string.pin_key_delete),
                                    tint = if (isKeyFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Text(
                                    text = if (key == "Clear") stringResource(R.string.pin_key_clear) else key,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = if (isKeyFocused) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Optional Parent Security Question Setup Card (safe offline PIN recovery without on-screen codes)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.onboarding_security_q_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = stringResource(R.string.onboarding_security_q_desc),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                    )
                )

                var isQuestionFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_security_q_cycle")
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isQuestionFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                        .border(
                            width = if (isQuestionFocused) 2.dp else 1.dp,
                            color = if (isQuestionFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .onFocusChanged { isQuestionFocused = it.isFocused }
                        .focusable()
                        .clickable { onCycleQuestion() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedQuestion,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = stringResource(R.string.onboarding_security_q_tap_hint),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                OutlinedTextField(
                    value = securityAnswer,
                    onValueChange = onSecurityAnswerChanged,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.security_q_new_answer_placeholder),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_security_q_answer")
                )
            }
        }
    }
}
