package com.semyqofu.secuex.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.semyqofu.secuex.AuthMode
import com.semyqofu.secuex.LoginUiState
import com.semyqofu.secuex.R
import com.semyqofu.secuex.matrix.DEFAULT_SCROLL_HAPTIC_STEP_DP
import com.semyqofu.secuex.ui.haptics.LocalSecuexHaptics
import com.semyqofu.secuex.ui.haptics.rememberScrollHapticConnection
import com.semyqofu.secuex.ui.theme.SecuexSpacing
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun LoginScreen(
    state: LoginUiState,
    onAuthModeChanged: (AuthMode) -> Unit,
    onServerChanged: (String) -> Unit,
    onUsernameChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onConfirmPasswordChanged: (String) -> Unit,
    onRegistrationTokenChanged: (String) -> Unit,
    onProbeServer: () -> Unit,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onPrepareSsoUrl: suspend () -> String,
    onDemoMode: () -> Unit,
    scrollHapticsEnabled: Boolean = true,
    scrollHapticStepDp: Int = DEFAULT_SCROLL_HAPTIC_STEP_DP
) {
    val context = LocalContext.current
    val haptics = LocalSecuexHaptics.current
    val scrollHapticConnection = rememberScrollHapticConnection(
        enabled = scrollHapticsEnabled,
        stepDp = scrollHapticStepDp
    )
    val scope = rememberCoroutineScope()
    var passwordVisible by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    val infiniteTransition = rememberInfiniteTransition(label = "heroSpin")
    val heroRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heroRotation"
    )

    val presetServers = listOf("matrix.org", "dagami.best", "mozilla.org")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .nestedScroll(scrollHapticConnection)
                    .verticalScroll(scrollState)
                    .padding(horizontal = SecuexSpacing.lg, vertical = SecuexSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SecuexSpacing.md)
            ) {
                // Expressive Hero Card
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(SecuexSpacing.lg),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.md)
                    ) {
                        Box(
                            modifier = Modifier.size(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .rotate(heroRotation)
                                    .clip(MaterialShapes.Cookie9Sided.toShape())
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_monochrome),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(64.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.login_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Homeserver Section
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Text(
                            text = stringResource(R.string.login_homeserver_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(SecuexSpacing.xxs)
                        ) {
                            presetServers.forEach { preset ->
                                val selected = state.serverInput.equals(preset, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        haptics.tick()
                                        onServerChanged(preset)
                                    },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.serverInput,
                            onValueChange = onServerChanged,
                            label = { Text(stringResource(R.string.login_server_label)) },
                            placeholder = { Text(stringResource(R.string.login_server_placeholder)) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Dns, contentDescription = null)
                            },
                            trailingIcon = {
                                TextButton(
                                    onClick = {
                                        haptics.click()
                                        onProbeServer()
                                    },
                                    enabled = !state.isDiscovering && state.serverInput.isNotBlank()
                                ) {
                                    Text(stringResource(R.string.login_check))
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) haptics.tick() }
                        )

                        AnimatedVisibility(visible = state.isDiscovering) {
                            LinearWavyProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        state.discoveredServer?.let { info ->
                            val regLabel = when {
                                info.supportsOpenRegistration -> stringResource(R.string.login_reg_open)
                                info.supportsTokenRegistration -> stringResource(R.string.login_reg_token)
                                info.registrationSupported -> stringResource(R.string.login_reg_captcha)
                                !info.registrationNote.isNullOrBlank() ->
                                    stringResource(R.string.login_reg_note, info.registrationNote)
                                else -> stringResource(R.string.login_reg_closed)
                            }
                            val ssoLabel = stringResource(
                                R.string.login_sso_status,
                                stringResource(if (info.supportsSso) R.string.yes else R.string.no)
                            )
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(SecuexSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${info.baseUrl}\n$regLabel • $ssoLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Credentials & Registration Section
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(SecuexSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SecuexSpacing.xs)
                        ) {
                            AuthMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.authMode == mode,
                                    onClick = {
                                        haptics.tick()
                                        onAuthModeChanged(mode)
                                    },
                                    label = { Text(stringResource(mode.labelRes)) }
                                )
                            }
                        }

                        AnimatedVisibility(visible = state.errorMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(SecuexSpacing.sm)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.username,
                            onValueChange = onUsernameChanged,
                            label = {
                                Text(
                                    stringResource(
                                        if (state.authMode == AuthMode.REGISTER) R.string.login_desired_username
                                        else R.string.login_username_label
                                    )
                                )
                            },
                            placeholder = {
                                Text(
                                    stringResource(
                                        if (state.authMode == AuthMode.REGISTER) R.string.login_username_placeholder_reg
                                        else R.string.login_username_placeholder_login
                                    )
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) haptics.tick() }
                        )

                        OutlinedTextField(
                            value = state.password,
                            onValueChange = onPasswordChanged,
                            label = { Text(stringResource(R.string.login_password_label)) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = {
                                    haptics.tick()
                                    passwordVisible = !passwordVisible
                                }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = stringResource(R.string.login_toggle_password)
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (state.authMode == AuthMode.REGISTER) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (state.authMode == AuthMode.SIGN_IN) {
                                        haptics.click()
                                        onSignIn()
                                    }
                                }
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) haptics.tick() }
                        )

                        AnimatedVisibility(visible = state.authMode == AuthMode.REGISTER) {
                            Column(verticalArrangement = Arrangement.spacedBy(SecuexSpacing.sm)) {
                                OutlinedTextField(
                                    value = state.confirmPassword,
                                    onValueChange = onConfirmPasswordChanged,
                                    label = { Text(stringResource(R.string.login_confirm_password_label)) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (it.isFocused) haptics.tick() }
                                )

                                OutlinedTextField(
                                    value = state.registrationToken,
                                    onValueChange = onRegistrationTokenChanged,
                                    label = { Text(stringResource(R.string.login_reg_token_label)) },
                                    leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        haptics.click()
                                        onRegister()
                                    }),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { if (it.isFocused) haptics.tick() }
                                )
                            }
                        }

                        AnimatedVisibility(visible = state.errorMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(SecuexSpacing.sm)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(SecuexSpacing.xxs))

                        val mediumHeight = ButtonDefaults.MediumContainerHeight
                        Button(
                            onClick = {
                                haptics.click()
                                if (state.authMode == AuthMode.REGISTER) onRegister() else onSignIn()
                            },
                            enabled = !state.isLoggingIn,
                            shapes = ButtonDefaults.shapesFor(mediumHeight),
                            contentPadding = ButtonDefaults.contentPaddingFor(mediumHeight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(mediumHeight)
                        ) {
                            if (state.isLoggingIn) {
                                LoadingIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(
                                    text = stringResource(
                                        if (state.authMode == AuthMode.REGISTER) R.string.login_btn_register
                                        else R.string.login_btn_sign_in
                                    ),
                                    style = ButtonDefaults.textStyleFor(mediumHeight)
                                )
                            }
                        }

                        var isOpeningBrowser by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = {
                                if (isOpeningBrowser) return@OutlinedButton
                                haptics.click()
                                isOpeningBrowser = true
                                scope.launch {
                                    try {
                                        val ssoUrl = onPrepareSsoUrl()
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(ssoUrl))
                                            )
                                        }
                                    } finally {
                                        isOpeningBrowser = false
                                    }
                                }
                            },
                            enabled = !state.isLoggingIn && !isOpeningBrowser && state.serverInput.isNotBlank(),
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isOpeningBrowser) {
                                LoadingIndicator(modifier = Modifier.size(18.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.size(SecuexSpacing.xs))
                            Text(stringResource(R.string.login_btn_sso))
                        }

                        FilledTonalButton(
                            onClick = {
                                haptics.click()
                                onDemoMode()
                            },
                            enabled = !state.isLoggingIn,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(SecuexSpacing.xs))
                            Text(stringResource(R.string.login_btn_demo))
                        }
                    }
                }
            }
        }
    }
}
