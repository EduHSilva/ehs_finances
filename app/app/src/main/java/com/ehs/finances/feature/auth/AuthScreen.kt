package com.ehs.finances.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.ui.components.AppPasswordField
import com.ehs.finances.core.ui.components.AppTextField
import com.ehs.finances.core.ui.components.ContentCard
import com.ehs.finances.core.ui.components.ErrorBanner
import com.ehs.finances.core.ui.components.PrimaryButton
import com.ehs.finances.core.ui.components.SettingsActions
import com.ehs.finances.core.ui.containerViewModel
import com.ehs.finances.core.ui.resolve
import com.ehs.finances.core.ui.theme.FinancesTheme

@Composable
fun AuthScreen() {
    val vm: AuthViewModel = containerViewModel { AuthViewModel(it.authRepository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isRegister = state.mode == AuthMode.REGISTER

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        FinancesTheme.colors.primarySoft.copy(alpha = 0.55f),
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandMark()
                SettingsActions()
            }

            Spacer(Modifier.height(32.dp))
            Text(
                text = strings["landingTitle"],
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings["landingSubtitle"],
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            ContentCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings[if (isRegister) "registerTitle" else "loginTitle"],
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings[if (isRegister) "registerSubtitle" else "loginSubtitle"],
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(18.dp))

                val emailLockedByGoogle = isRegister && state.googleLinkToken != null
                AppTextField(
                    value = state.email,
                    onValueChange = vm::setEmail,
                    label = if (isRegister) strings["emailLabel"] else strings["loginIdentifierLabel"],
                    placeholder = if (isRegister) {
                        strings["emailPlaceholder"]
                    } else {
                        strings["loginIdentifierPlaceholder"]
                    },
                    keyboardType = if (isRegister) KeyboardType.Email else KeyboardType.Text,
                    enabled = !emailLockedByGoogle,
                    isError = state.emailError != null || (!isRegister && state.identifierError != null),
                    supportingText = when {
                        state.emailError != null -> state.emailError?.resolve(strings)
                        !isRegister && state.identifierError != null -> state.identifierError?.resolve(strings)
                        emailLockedByGoogle -> strings["googleEmailLockedHint"]
                        else -> null
                    },
                )
                Spacer(Modifier.height(12.dp))
                if (isRegister) {
                    AppTextField(
                        value = state.username,
                        onValueChange = vm::setUsername,
                        label = strings["usernameLabel"],
                        placeholder = strings["usernamePlaceholder"],
                        enabled = !state.loading,
                        isError = state.usernameError != null,
                        supportingText = state.usernameError?.resolve(strings),
                    )
                    Spacer(Modifier.height(12.dp))
                    AppTextField(
                        value = state.cpf,
                        onValueChange = vm::setCpf,
                        label = strings["cpfLabel"],
                        placeholder = strings["cpfPlaceholder"],
                        keyboardType = KeyboardType.Number,
                        enabled = !state.loading,
                        isError = state.cpfError != null,
                        supportingText = state.cpfError?.resolve(strings),
                    )
                    Spacer(Modifier.height(12.dp))
                }
                AppPasswordField(
                    value = state.password,
                    onValueChange = vm::setPassword,
                    label = strings["passwordLabel"],
                    isError = state.passwordError != null,
                    supportingText = state.passwordError?.resolve(strings),
                )

                state.error?.let { error ->
                    Spacer(Modifier.height(12.dp))
                    ErrorBanner(error.resolve(strings))
                    if (state.cpfConflict) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings["cpfConflictGuidance"],
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = vm::goToLogin,
                            enabled = !state.loading,
                        ) {
                            Text(strings["goToLogin"])
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    text = strings[
                        when {
                            state.loading && isRegister -> "registering"
                            state.loading -> "loggingIn"
                            isRegister -> "registerAction"
                            else -> "loginAction"
                        },
                    ],
                    onClick = vm::submit,
                    modifier = Modifier.fillMaxWidth(),
                    loading = state.loading,
                )

                if (GoogleSignIn.isConfigured) {
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f))
                        Text(
                            text = strings["orDivider"],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                        HorizontalDivider(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))
                    if (isRegister && state.googleLinkToken != null) {
                        Text(
                            text = state.googleLinkEmail?.let {
                                strings.format("googleLinkReadyEmail", "email" to it)
                            } ?: strings["googleLinkReady"],
                            style = MaterialTheme.typography.bodySmall,
                            color = FinancesTheme.colors.success,
                        )
                        TextButton(
                            onClick = vm::clearGoogleLink,
                            enabled = !state.loading,
                        ) {
                            Text(strings["removeGoogleLink"])
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (isRegister) vm.linkGoogleForRegister(context)
                                else vm.signInWithGoogle(context)
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !state.googleLoading && !state.loading,
                        ) {
                            GoogleGlyph()
                            Spacer(Modifier.width(10.dp))
                            Text(
                                when {
                                    state.googleLoading && isRegister -> strings["loading"]
                                    state.googleLoading -> strings["loggingIn"]
                                    isRegister -> strings["linkGoogleOptional"]
                                    else -> strings["continueWithGoogle"]
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings[if (isRegister) "haveAccount" else "needAccount"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = vm::toggleMode, enabled = !state.loading) {
                        Text(strings[if (isRegister) "goToLogin" else "goToRegister"])
                    }
                }
            }

            if (!isRegister) {
                Spacer(Modifier.height(24.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LandingPoint(strings["landingPointOne"])
                    LandingPoint(strings["landingPointTwo"])
                    LandingPoint(strings["landingPointThree"])
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = strings["developedBy"],
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (state.registered) {
        AlertDialog(
            // Confirmação do cadastro: só sai com a ação explícita "Ir para o login".
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = FinancesTheme.colors.success,
                )
            },
            title = { Text(strings["registerSuccessTitle"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(state.registerMessage ?: strings["registerSuccessText"])
                    Text(
                        text = strings["registerSuccessGuidance"],
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = vm::dismissRegistered) { Text(strings["goToLogin"]) }
            },
        )
    }

    state.accessNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = vm::dismissAccessNotice,
            icon = {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = FinancesTheme.colors.success,
                )
            },
            title = { Text(strings["accessEmailSentTitle"]) },
            text = { Text(notice.resolve(strings)) },
            confirmButton = {
                TextButton(onClick = vm::dismissAccessNotice) { Text(strings["close"]) }
            },
        )
    }

    state.googleLinkPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = vm::dismissGoogleLinkPrompt,
            title = { Text(strings["googleLinkModalTitle"]) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        prompt.email?.takeIf { it.isNotBlank() }?.let { email ->
                            strings.format("googleLinkModalPrompt", "email" to email)
                        } ?: strings["googleLinkModalPromptFallback"],
                    )
                    AppPasswordField(
                        value = prompt.password,
                        onValueChange = vm::setGoogleLinkPassword,
                        label = strings["passwordLabel"],
                        isError = prompt.error != null,
                        supportingText = prompt.error?.resolve(strings),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = vm::confirmGoogleLink,
                    enabled = !prompt.submitting,
                ) {
                    Text(
                        if (prompt.submitting) strings["loggingIn"] else strings["googleLinkConfirm"],
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = vm::dismissGoogleLinkPrompt,
                    enabled = !prompt.submitting,
                ) {
                    Text(strings["cancel"])
                }
            },
        )
    }
}

@Composable
private fun GoogleGlyph() {
    Box(
        modifier = Modifier
            .size(20.dp)
            .background(MaterialTheme.colorScheme.onSurface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "G",
            color = MaterialTheme.colorScheme.surface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun BrandMark(dark: Boolean = false) {
    val colors = FinancesTheme.colors
    val badgeColor = if (dark) colors.sidebarAccent else MaterialTheme.colorScheme.primary
    val badgeContent = if (dark) colors.sidebarOnAccent else MaterialTheme.colorScheme.onPrimary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(badgeColor, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.AccountBalanceWallet,
                contentDescription = null,
                tint = badgeContent,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = LocalStrings.current["appName"],
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (dark) Color.White else MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun LandingPoint(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = FinancesTheme.colors.primarySoft,
            modifier = Modifier.size(22.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
