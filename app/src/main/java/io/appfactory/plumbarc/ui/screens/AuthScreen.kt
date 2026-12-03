package io.appfactory.plumbarc.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.plumbarc.R
import io.appfactory.plumbarc.platform.DistributionInfo
import io.appfactory.plumbarc.ui.PlumbArcAction
import io.appfactory.plumbarc.ui.PlumbArcUiState
import io.appfactory.plumbarc.ui.components.PlumbArcBrandEmblem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(uiState.authSucceededEvent) {
        if (uiState.authSucceededEvent) {
            onAction(PlumbArcAction.ConsumeAuthSuccessEvent)
            onNavigateBack()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text =
                        stringResource(
                            if (DistributionInfo.IS_FOSS) R.string.auth_title_foss else R.string.auth_title_play,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onAction(PlumbArcAction.ClearAuthMessages)
                            onNavigateBack()
                        },
                        modifier = Modifier.testTag("btn_auth_back"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PlumbArcBrandEmblem(sizeDp = 84.dp)
            if (DistributionInfo.IS_FOSS || !uiState.supportsCloudAccount) {
                FossOfflineAuthCard(onContinueOffline = onNavigateBack)
            } else {
                PlayAuthFormContent(
                    uiState = uiState,
                    onAction = onAction,
                    onContinueOffline = {
                        onAction(PlumbArcAction.ClearAuthMessages)
                        onNavigateBack()
                    },
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FossOfflineAuthCard(onContinueOffline: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth().testTag("foss_offline_auth_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = stringResource(R.string.auth_foss_card_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.auth_foss_card_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_continue_offline"),
            ) {
                Text(
                    stringResource(R.string.auth_btn_continue_offline),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PlayAuthFormContent(
    uiState: PlumbArcUiState,
    onAction: (PlumbArcAction) -> Unit,
    onContinueOffline: () -> Unit,
) {
    val activity = LocalContext.current as? Activity
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.auth_play_hero_title),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center,
    )
    Text(
        text = stringResource(R.string.auth_play_hero_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )

    uiState.authError?.let { errorMsg ->
        AuthBanner(text = errorMsg, isError = true, tag = "auth_error_banner")
    }
    uiState.authInfoMessage?.let { infoMsg ->
        AuthBanner(text = infoMsg, isError = false, tag = "auth_info_banner")
    }

    GoogleSignInButton(
        isLoading = uiState.authLoading,
        onClick = { onAction(PlumbArcAction.SignIn(activity)) },
    )
    OrEmailDivider()

    EmailAuthCard(
        isCreateAccount = isCreateAccount,
        displayName = displayName,
        email = email,
        password = password,
        passwordVisible = passwordVisible,
        isLoading = uiState.authLoading,
        onModeChange = { create ->
            isCreateAccount = create
            onAction(PlumbArcAction.ClearAuthMessages)
        },
        onNameChange = { displayName = it },
        onEmailChange = { email = it },
        onPasswordChange = { password = it },
        onTogglePasswordVisibility = { passwordVisible = !passwordVisible },
        onForgotPassword = { showResetDialog = true },
        onSubmit = {
            if (isCreateAccount) {
                onAction(PlumbArcAction.CreateAccountWithEmail(email, password, displayName))
            } else {
                onAction(PlumbArcAction.SignInWithEmail(email, password))
            }
        },
    )

    OutlinedButton(
        onClick = onContinueOffline,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_continue_offline"),
    ) {
        Text(
            stringResource(R.string.auth_btn_continue_offline_later),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onSendReset = { resetEmail ->
                onAction(PlumbArcAction.SendPasswordReset(resetEmail))
                showResetDialog = false
            },
        )
    }
}

@Composable
private fun GoogleSignInButton(isLoading: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_google"),
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(stringResource(R.string.auth_btn_google), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun OrEmailDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = stringResource(R.string.auth_or_email),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun EmailAuthCard(
    isCreateAccount: Boolean,
    displayName: String,
    email: String,
    password: String,
    passwordVisible: Boolean,
    isLoading: Boolean,
    onModeChange: (Boolean) -> Unit,
    onNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onForgotPassword: () -> Unit,
    onSubmit: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EmailAuthModeRow(isCreateAccount = isCreateAccount, onModeChange = onModeChange)
            if (isCreateAccount) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.auth_field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
                )
            }
            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text(stringResource(R.string.auth_field_email)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
            )
            PasswordInputField(
                password = password,
                passwordVisible = passwordVisible,
                showMinLengthHint = isCreateAccount,
                onPasswordChange = onPasswordChange,
                onTogglePasswordVisibility = onTogglePasswordVisibility,
            )
            if (!isCreateAccount) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(
                        onClick = onForgotPassword,
                        modifier = Modifier.testTag("btn_forgot_password"),
                    ) {
                        Text(stringResource(R.string.auth_btn_forgot_password))
                    }
                }
            }
            Button(
                onClick = onSubmit,
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_auth_submit"),
            ) {
                Text(
                    text =
                    stringResource(
                        if (isCreateAccount) R.string.auth_btn_create_account else R.string.auth_btn_sign_in_email,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmailAuthModeRow(isCreateAccount: Boolean, onModeChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !isCreateAccount,
            onClick = { onModeChange(false) },
            label = {
                Text(stringResource(R.string.auth_mode_sign_in), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f).testTag("auth_mode_signin"),
        )
        FilterChip(
            selected = isCreateAccount,
            onClick = { onModeChange(true) },
            label = {
                Text(stringResource(R.string.auth_btn_create_account), maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            modifier = Modifier.weight(1f).testTag("auth_mode_signup"),
        )
    }
}

@Composable
private fun PasswordInputField(
    password: String,
    passwordVisible: Boolean,
    showMinLengthHint: Boolean,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
) {
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.auth_field_password)) },
        singleLine = true,
        visualTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        supportingText = if (showMinLengthHint) {
            { Text(stringResource(R.string.auth_password_min_length)) }
        } else {
            null
        },
        trailingIcon = {
            IconButton(
                onClick = onTogglePasswordVisibility,
                modifier = Modifier.testTag("auth_toggle_password"),
            ) {
                Icon(
                    imageVector =
                    if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription =
                    stringResource(
                        if (passwordVisible) R.string.password_hide_cd else R.string.password_show_cd,
                    ),
                )
            }
        },
        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
    )
}

@Composable
private fun AuthBanner(text: String, isError: Boolean, tag: String) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.Info,
                contentDescription = null,
                tint =
                if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color =
                if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ForgotPasswordDialog(initialEmail: String, onDismiss: () -> Unit, onSendReset: (String) -> Unit) {
    var resetEmail by rememberSaveable { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.auth_reset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.auth_reset_body),
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(stringResource(R.string.auth_field_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("reset_email_input"),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSendReset(resetEmail) }, modifier = Modifier.testTag("btn_send_reset")) {
                Text(stringResource(R.string.auth_reset_btn_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
