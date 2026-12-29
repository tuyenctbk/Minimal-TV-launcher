package com.example.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.BuildConfig
import com.example.R
import com.example.data.ParentalSettings

/**
 * Tab to manage profile name, parental PIN, auto-lock, security question recovery, local JSON backup/restore, and support actions.
 */
@Composable
fun PinConfigurationTab(
    settings: ParentalSettings,
    viewModel: LauncherViewModel
) {
    var pinText by remember { mutableStateOf("") }
    var successMsg by remember { mutableStateOf("") }
    var errMsg by remember { mutableStateOf("") }

    val defaultProfileName = stringResource(R.string.default_profile_name)
    var profileNameInput by remember(settings.profileName) { mutableStateOf(settings.profileName.ifEmpty { defaultProfileName }) }
    var profileSuccessMsg by remember { mutableStateOf("") }

    val presetQuestions = listOf(
        stringResource(R.string.security_q_preset_1),
        stringResource(R.string.security_q_preset_2),
        stringResource(R.string.security_q_preset_3),
        stringResource(R.string.security_q_preset_4)
    )
    var selectedQuestion by remember(settings.securityQuestion, presetQuestions) {
        mutableStateOf(settings.securityQuestion.ifBlank { presetQuestions.first() })
    }
    var securityAnswerInput by remember { mutableStateOf("") }
    var securitySuccessMsg by remember { mutableStateOf("") }
    var securityErrMsg by remember { mutableStateOf("") }

    val pinSavedMsg = stringResource(R.string.pin_saved_success)
    val pinLengthMsg = stringResource(R.string.recovery_err_pin_length)
    val profileSavedMsg = stringResource(R.string.toast_profile_saved)
    val securitySavedMsg = stringResource(R.string.security_q_saved_success)
    val securityAnswerEmptyErr = stringResource(R.string.security_q_empty_answer_err)
    val uiState by viewModel.uiState.collectAsState()
    val successState = uiState as? LauncherUiState.Success
    val kidProfiles = successState?.kidProfiles ?: emptyList()
    val availableApps = successState?.restrictions ?: emptyList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("security_lazy_column"),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // MULTI-CHILD PROFILES MANAGER
        item(key = "kid_profiles_manager") {
            KidProfilesSettingsSection(
                profiles = kidProfiles,
                activeProfileId = settings.activeProfileId,
                use24HourClock = settings.use24HourClock,
                availableApps = availableApps,
                onSwitchProfile = { profile ->
                    viewModel.touchParentSessionActivity()
                    viewModel.switchKidProfile(profile.id)
                },
                onAddProfile = { name, colorKey, limitMins, bedtimeHr ->
                    viewModel.touchParentSessionActivity()
                    viewModel.addKidProfile(
                        name = name,
                        avatarColorKey = colorKey,
                        dailyLimitMinutes = limitMins,
                        bedtimeStartHour = bedtimeHr
                    )
                },
                onUpdateProfile = { profileId, name, colorKey, limitMins, bedtimeEnabled, bedtimeStartHr, bedtimeEndHr, blockedPkgs ->
                    viewModel.touchParentSessionActivity()
                    viewModel.updateKidProfile(
                        profileId = profileId,
                        name = name,
                        avatarColorKey = colorKey,
                        dailyLimitMinutes = limitMins,
                        bedtimeEnabled = bedtimeEnabled,
                        bedtimeStartHour = bedtimeStartHr,
                        bedtimeEndHour = bedtimeEndHr,
                        blockedPackages = blockedPkgs
                    )
                },
                onDeleteProfile = { profile ->
                    viewModel.touchParentSessionActivity()
                    viewModel.deleteKidProfile(profile.id)
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        }

        // LIVING ROOM PROFILE NAME SECTION
        item {
            Text(
                text = stringResource(R.string.profile_name_label),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = stringResource(R.string.profile_name_desc),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = {
                        profileNameInput = it
                        profileSuccessMsg = ""
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                )

                var isSaveProfileFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (profileNameInput.isNotBlank()) {
                            viewModel.setProfileName(profileNameInput.trim())
                            profileSuccessMsg = profileSavedMsg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSaveProfileFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .onFocusChanged { isSaveProfileFocused = it.isFocused }
                        .border(1.dp, if (isSaveProfileFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = stringResource(R.string.profile_name_save),
                        color = if (isSaveProfileFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (profileSuccessMsg.isNotEmpty()) {
                Text(text = profileSuccessMsg, color = AccentGreen, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        }

        // PIN MANAGEMENT SECTION
        item {
            Text(
                text = stringResource(R.string.pin_mgmt_title),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = stringResource(R.string.pin_mgmt_desc),
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = stringResource(R.string.pin_current_protection),
                        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    )
                    val maskedChar = stringResource(R.string.pin_masked_char)
                    Text(
                        text = settings.pin.map { maskedChar }.joinToString(" "),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.pin_enter_4_digits_change),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 4) {
                    val active = i < pinText.length
                    val dotColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(dotColor)
                    )
                }
            }

            if (successMsg.isNotEmpty()) {
                Text(text = successMsg, color = AccentGreen, style = MaterialTheme.typography.bodyMedium)
            }
            if (errMsg.isNotEmpty()) {
                Text(text = errMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(8.dp))

            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("Clear", "0", "Delete")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
            ) {
                keys.forEach { rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        rowKeys.forEach { key ->
                            var isFocused by remember { mutableStateOf(false) }
                            val bg = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bg)
                                    .border(1.dp, if (isFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .focusable()
                                    .clickable {
                                        successMsg = ""
                                        errMsg = ""
                                        when (key) {
                                            "Clear" -> pinText = ""
                                            "Delete" -> if (pinText.isNotEmpty()) pinText = pinText.dropLast(1)
                                            else -> {
                                                if (pinText.length < 4) {
                                                    pinText += key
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
                                        tint = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (key == "Clear") stringResource(R.string.pin_key_clear) else key,
                                        color = if (isFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                var isSavePinFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = {
                        if (pinText.length == 4) {
                            viewModel.setParentPin(pinText)
                            successMsg = pinSavedMsg
                            pinText = ""
                        } else {
                            errMsg = pinLengthMsg
                        }
                    },
                    enabled = pinText.length == 4,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pinText.length == 4) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onFocusChanged { isSavePinFocused = it.isFocused }
                        .border(
                            1.dp,
                            if (isSavePinFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                            RoundedCornerShape(8.dp)
                        )
                ) {
                    Text(
                        text = stringResource(R.string.recovery_btn_save),
                        color = if (pinText.length == 4) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // PARENT SESSION AUTO-LOCK SECTION
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.autolock_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = stringResource(R.string.autolock_section_desc),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)),
                modifier = Modifier.padding(bottom = 10.dp)
            )

            val autoLockOptions = listOf(
                5 to stringResource(R.string.autolock_option_mins, 5),
                15 to stringResource(R.string.autolock_option_mins, 15),
                30 to stringResource(R.string.autolock_option_mins, 30),
                0 to stringResource(R.string.autolock_option_off)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                autoLockOptions.forEach { (mins, label) ->
                    val isSelected = settings.parentAutoLockMinutes == mins
                    var isFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .testTag("autolock_option_$mins")
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = if (isFocused) Color.White else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .onFocusChanged { isFocused = it.isFocused }
                            .focusable()
                            .clickable {
                                viewModel.touchParentSessionActivity()
                                viewModel.setParentAutoLockMinutes(mins)
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }

        // SECURE PARENT SECURITY QUESTION RECOVERY SECTION
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            val isSecurityConfigured = settings.securityQuestion.isNotBlank() && settings.securityAnswerHash.isNotBlank()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.security_q_mgmt_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background((if (isSecurityConfigured) AccentGreen else AccentOrange).copy(alpha = 0.16f))
                        .border(1.dp, (if (isSecurityConfigured) AccentGreen else AccentOrange).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isSecurityConfigured) stringResource(R.string.security_q_status_set) else stringResource(R.string.security_q_status_not_set),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isSecurityConfigured) AccentGreen else AccentOrange
                        )
                    )
                }
            }

            Text(
                text = stringResource(R.string.security_q_mgmt_desc),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)),
                modifier = Modifier.padding(top = 4.dp)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.security_q_choose_label),
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                    )

                    presetQuestions.forEachIndexed { idx, question ->
                        val isSelected = selectedQuestion == question
                        var isFocused by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        isFocused -> MaterialTheme.colorScheme.surfaceVariant
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isFocused || isSelected) 1.5.dp else 1.dp,
                                    color = if (isFocused) Color.White else if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .onFocusChanged { isFocused = it.isFocused }
                                .focusable()
                                .clickable {
                                    viewModel.touchParentSessionActivity()
                                    selectedQuestion = question
                                    securitySuccessMsg = ""
                                    securityErrMsg = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("security_question_option_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = question,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = securityAnswerInput,
                        onValueChange = {
                            securityAnswerInput = it
                            securitySuccessMsg = ""
                            securityErrMsg = ""
                        },
                        placeholder = { Text(stringResource(R.string.security_q_new_answer_placeholder)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_question_answer_field")
                    )

                    var isSaveSecurityFocused by remember { mutableStateOf(false) }
                    val canSaveSecurity = securityAnswerInput.trim().length >= 2
                    Button(
                        onClick = {
                            viewModel.touchParentSessionActivity()
                            val cleanAnswer = securityAnswerInput.trim()
                            if (cleanAnswer.length >= 2) {
                                viewModel.setSecurityQuestion(selectedQuestion, cleanAnswer) { saved ->
                                    if (saved) {
                                        securityAnswerInput = ""
                                        securityErrMsg = ""
                                        securitySuccessMsg = securitySavedMsg
                                    } else {
                                        securityErrMsg = securityAnswerEmptyErr
                                    }
                                }
                            } else {
                                securitySuccessMsg = ""
                                securityErrMsg = securityAnswerEmptyErr
                            }
                        },
                        enabled = canSaveSecurity,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canSaveSecurity) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_security_question_button")
                            .onFocusChanged { isSaveSecurityFocused = it.isFocused }
                            .border(
                                1.dp,
                                if (isSaveSecurityFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = if (canSaveSecurity) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.security_q_save_btn),
                            color = if (canSaveSecurity) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (securitySuccessMsg.isNotEmpty()) {
                        Text(text = securitySuccessMsg, color = AccentGreen, style = MaterialTheme.typography.bodySmall)
                    }
                    if (securityErrMsg.isNotEmpty()) {
                        Text(text = securityErrMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // BACKUP & RESTORE FAMILY SETUP (Zero-permission Storage Access Framework JSON export/import)
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            val backupContext = LocalContext.current
            val exportLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    viewModel.exportBackupToUri(backupContext, uri) { success ->
                        val msgRes = if (success) R.string.toast_backup_exported else R.string.toast_backup_export_failed
                        Toast.makeText(backupContext, backupContext.getString(msgRes), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.importBackupFromUri(backupContext, uri) { result ->
                        result.onSuccess { ruleCount ->
                            Toast.makeText(
                                backupContext,
                                backupContext.getString(R.string.toast_backup_imported, ruleCount),
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure {
                            Toast.makeText(
                                backupContext,
                                backupContext.getString(R.string.toast_backup_import_failed),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.backup_section_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                            Text(
                                text = stringResource(R.string.backup_section_desc),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        var isExportFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                viewModel.touchParentSessionActivity()
                                try {
                                    exportLauncher.launch("minimal_tv_launcher_backup.json")
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        backupContext,
                                        backupContext.getString(R.string.toast_backup_export_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isExportFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_backup_button")
                                .onFocusChanged { isExportFocused = it.isFocused }
                                .border(
                                    width = 1.dp,
                                    color = if (isExportFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = null,
                                tint = if (isExportFocused) Color.White else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_export_backup),
                                color = if (isExportFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        var isImportFocused by remember { mutableStateOf(false) }
                        Button(
                            onClick = {
                                viewModel.touchParentSessionActivity()
                                try {
                                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                                } catch (_: Exception) {
                                    Toast.makeText(
                                        backupContext,
                                        backupContext.getString(R.string.toast_backup_import_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isImportFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_backup_button")
                                .onFocusChanged { isImportFocused = it.isFocused }
                                .border(
                                    width = 1.dp,
                                    color = if (isImportFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = if (isImportFocused) Color.White else AccentGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_import_backup),
                                color = if (isImportFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // APP SUPPORT, RATING & SHARING SECTION
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(8.dp))

            val context = LocalContext.current

            Text(
                text = stringResource(R.string.support_section_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = stringResource(R.string.support_section_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                var isRateFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = { viewModel.rateApp(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRateFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isRateFocused = it.isFocused }
                        .border(1.dp, if (isRateFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color(0xFFF59E0B))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_rate_app),
                        color = if (isRateFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                var isShareFocused by remember { mutableStateOf(false) }
                Button(
                    onClick = { viewModel.shareApp(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isShareFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isShareFocused = it.isFocused }
                        .border(1.dp, if (isShareFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_share_app),
                        color = if (isShareFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            var isReplayFocused by remember { mutableStateOf(false) }
            Button(
                onClick = { viewModel.replayOnboarding() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isReplayFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isReplayFocused = it.isFocused }
                    .border(1.dp, if (isReplayFocused) Color.White else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (isReplayFocused) Color.White else MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.btn_replay_onboarding),
                    color = if (isReplayFocused) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_version_label, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
