package com.ehs.finances.feature.auth

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.finances.core.network.ApiException
import com.ehs.finances.core.ui.UiMessage
import com.ehs.finances.data.repository.AuthGateway
import com.ehs.finances.data.repository.LoginOutcome
import com.ehs.finances.domain.AuthValidation
import com.ehs.finances.domain.Cpf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AuthMode { LOGIN, REGISTER }

data class GoogleLinkPromptState(
    val email: String? = null,
    val password: String = "",
    val error: UiMessage? = null,
    val submitting: Boolean = false,
)

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val username: String = "",
    val cpf: String = "",
    val googleLinkToken: String? = null,
    val googleLinkEmail: String? = null,
    val loading: Boolean = false,
    val googleLoading: Boolean = false,
    val error: UiMessage? = null,
    val identifierError: UiMessage? = null,
    val emailError: UiMessage? = null,
    val usernameError: UiMessage? = null,
    val cpfError: UiMessage? = null,
    val passwordError: UiMessage? = null,
    val cpfConflict: Boolean = false,
    val registered: Boolean = false,
    val registerMessage: String? = null,
    val accessNotice: UiMessage? = null,
    val googleLinkPrompt: GoogleLinkPromptState? = null,
)

class AuthViewModel(private val repository: AuthGateway) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private var pendingGoogleLinkToken: String? = null
    private var usernameEditedByUser: Boolean = false

    fun setEmail(value: String) {
        val current = _state.value
        // No cadastro com Google selecionado o e-mail fica bloqueado até remover o vínculo.
        if (current.mode == AuthMode.REGISTER && current.googleLinkToken != null) return
        _state.value = current.copy(
            email = value,
            error = null,
            identifierError = null,
            emailError = null,
            cpfConflict = false,
            cpfError = if (current.cpfConflict) null else current.cpfError,
        )
    }

    fun setPassword(value: String) {
        val current = _state.value
        _state.value = current.copy(
            password = value,
            error = null,
            passwordError = null,
            cpfConflict = false,
            cpfError = if (current.cpfConflict) null else current.cpfError,
        )
    }

    fun setUsername(value: String) {
        usernameEditedByUser = true
        val current = _state.value
        _state.value = current.copy(
            username = value,
            error = null,
            usernameError = null,
            cpfConflict = false,
            cpfError = if (current.cpfConflict) null else current.cpfError,
        )
    }

    fun setCpf(value: String) {
        val current = _state.value
        _state.value = current.copy(
            cpf = Cpf.format(value),
            error = null,
            cpfError = null,
            cpfConflict = false,
        )
    }

    fun toggleMode() {
        val next = if (_state.value.mode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN
        clearPendingGoogleLinkPrompt()
        _state.value = _state.value.copy(
            mode = next,
            error = null,
            identifierError = null,
            emailError = null,
            usernameError = null,
            cpfError = null,
            passwordError = null,
            cpfConflict = false,
            registered = false,
            registerMessage = null,
            accessNotice = null,
            googleLinkToken = null,
            googleLinkEmail = null,
        )
    }

    fun dismissRegistered() {
        goToLogin()
    }

    /** Ação explícita "Ir para o login" (confirmação de cadastro ou conflito de CPF). */
    fun goToLogin() {
        clearPendingGoogleLinkPrompt()
        _state.value = _state.value.copy(
            mode = AuthMode.LOGIN,
            error = null,
            identifierError = null,
            emailError = null,
            usernameError = null,
            cpfError = null,
            passwordError = null,
            cpfConflict = false,
            registered = false,
            registerMessage = null,
            accessNotice = null,
            googleLinkToken = null,
            googleLinkEmail = null,
            password = "",
        )
    }

    fun dismissAccessNotice() {
        _state.value = _state.value.copy(accessNotice = null)
    }

    fun submit() {
        val current = _state.value
        if (current.loading || current.googleLoading) return

        if (current.mode == AuthMode.LOGIN) {
            val identifier = current.email.trim()
            val identifierError = AuthValidation.loginIdentifierError(identifier)
            val passwordError = AuthValidation.passwordError(current.password)
            if (identifierError != null || passwordError != null) {
                _state.value = current.copy(
                    error = null,
                    identifierError = identifierError?.let { UiMessage.Res(it) },
                    emailError = null,
                    usernameError = null,
                    cpfError = null,
                    passwordError = passwordError?.let { UiMessage.Res(it) },
                    cpfConflict = false,
                )
                return
            }
            submitLogin(identifier, current.password)
        } else {
            val emailError = AuthValidation.emailError(current.email)
            val usernameError = AuthValidation.usernameError(current.username)
            val cpfError = AuthValidation.cpfError(current.cpf)
            val passwordError = AuthValidation.passwordError(current.password)
            if (emailError != null || usernameError != null || cpfError != null || passwordError != null) {
                _state.value = current.copy(
                    error = null,
                    identifierError = null,
                    emailError = emailError?.let { UiMessage.Res(it) },
                    usernameError = usernameError?.let { UiMessage.Res(it) },
                    cpfError = cpfError?.let { UiMessage.Res(it) },
                    passwordError = passwordError?.let { UiMessage.Res(it) },
                    cpfConflict = false,
                )
                return
            }
            submitRegister(current)
        }
    }

    private fun submitLogin(identifier: String, password: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                when (val outcome = repository.login(email = identifier, password = password)) {
                    is LoginOutcome.Authenticated -> {
                        pendingGoogleLinkToken = null
                        _state.value = _state.value.copy(googleLinkPrompt = null)
                    }
                    is LoginOutcome.AccessEmailSent -> {
                        _state.value = _state.value.copy(accessNotice = outcome.message.asAccessNotice())
                    }
                }
            } catch (e: ApiException) {
                _state.value = _state.value.copy(error = apiFailure(e, "loginFailed"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("loginFailed"))
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    private fun submitRegister(current: AuthUiState) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, cpfConflict = false)
            try {
                val message = repository.register(
                    email = current.email.trim(),
                    username = current.username.trim(),
                    password = current.password,
                    cpf = Cpf.normalize(current.cpf),
                    tokenGmail = current.googleLinkToken,
                )
                _state.value = _state.value.copy(
                    registered = true,
                    registerMessage = message?.trim()?.takeIf { it.isNotEmpty() },
                    googleLinkToken = null,
                    googleLinkEmail = null,
                    error = null,
                    cpfError = null,
                    cpfConflict = false,
                )
            } catch (e: ApiException) {
                handleRegisterError(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("registerFailed"))
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    private fun handleRegisterError(e: ApiException) {
        val backendMessage = e.message.trim()
            .takeIf { it.isNotEmpty() && it != GENERIC_CONFLICT_FALLBACK }
        if (e.status == 409 && !isGoogleConflict(e)) {
            val fieldMessage = backendMessage?.let { UiMessage.Text(it) }
                ?: UiMessage.Res("cpfConflict")
            _state.value = _state.value.copy(
                error = fieldMessage,
                cpfError = fieldMessage,
                cpfConflict = true,
            )
            return
        }
        val fallbackKey = when {
            e.status == 409 -> "googleLinkConflict"
            e.status == 400 -> "registerInvalid"
            else -> "registerFailed"
        }
        _state.value = _state.value.copy(
            error = backendMessage?.let { UiMessage.Text(it) } ?: UiMessage.Res(fallbackKey),
            cpfConflict = false,
        )
    }

    fun signInWithGoogle(context: Context) {
        if (_state.value.googleLoading || _state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                googleLoading = true,
                error = null,
                identifierError = null,
                passwordError = null,
            )
            try {
                val token = GoogleSignIn.idToken(context)
                if (token.isNullOrBlank()) {
                    _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
                } else {
                    performGoogleLogin(token)
                }
            } catch (e: GetCredentialCancellationException) {
                // Usuário fechou o seletor de contas: não é erro.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
            } finally {
                _state.value = _state.value.copy(googleLoading = false)
            }
        }
    }

    /** Ponto testável do login Google (sem Context): recebe o ID token já obtido. */
    fun handleGoogleLoginToken(token: String) {
        if (_state.value.googleLoading || _state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                googleLoading = true,
                error = null,
                identifierError = null,
                passwordError = null,
            )
            try {
                performGoogleLogin(token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("googleLoginFailed"))
            } finally {
                _state.value = _state.value.copy(googleLoading = false)
            }
        }
    }

    private suspend fun performGoogleLogin(token: String) {
        try {
            when (val outcome = repository.loginWithGoogle(token)) {
                is LoginOutcome.Authenticated -> {
                    pendingGoogleLinkToken = null
                    _state.value = _state.value.copy(googleLinkPrompt = null)
                }
                is LoginOutcome.AccessEmailSent -> {
                    pendingGoogleLinkToken = null
                    _state.value = _state.value.copy(
                        googleLinkPrompt = null,
                        accessNotice = outcome.message.asAccessNotice(),
                    )
                }
            }
        } catch (e: ApiException) {
            if (isGoogleLinkRequired(e)) {
                pendingGoogleLinkToken = token
                _state.value = _state.value.copy(
                    error = null,
                    googleLinkPrompt = GoogleLinkPromptState(
                        email = GoogleSignIn.profileFromIdToken(token)?.email,
                    ),
                )
            } else {
                _state.value = _state.value.copy(error = googleLoginError(e))
            }
        }
    }

    fun setGoogleLinkPassword(value: String) {
        val prompt = _state.value.googleLinkPrompt ?: return
        if (prompt.submitting) return
        _state.value = _state.value.copy(
            googleLinkPrompt = prompt.copy(password = value, error = null),
        )
    }

    fun dismissGoogleLinkPrompt() {
        if (_state.value.googleLinkPrompt?.submitting == true) return
        clearPendingGoogleLinkPrompt()
        _state.value = _state.value.copy(googleLinkPrompt = null)
    }

    fun confirmGoogleLink() {
        val prompt = _state.value.googleLinkPrompt ?: return
        if (prompt.submitting) return
        val token = pendingGoogleLinkToken ?: return
        if (prompt.password.isEmpty()) {
            _state.value = _state.value.copy(
                googleLinkPrompt = prompt.copy(error = UiMessage.Res("passwordRequired")),
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                googleLinkPrompt = prompt.copy(submitting = true, error = null),
            )
            try {
                when (val outcome = repository.loginWithGoogleAndPassword(token, prompt.password)) {
                    is LoginOutcome.Authenticated -> {
                        pendingGoogleLinkToken = null
                        _state.value = _state.value.copy(googleLinkPrompt = null)
                    }
                    is LoginOutcome.AccessEmailSent -> {
                        pendingGoogleLinkToken = null
                        _state.value = _state.value.copy(
                            googleLinkPrompt = null,
                            accessNotice = outcome.message.asAccessNotice(),
                        )
                    }
                }
            } catch (e: ApiException) {
                val currentPrompt = _state.value.googleLinkPrompt
                if (currentPrompt != null) {
                    _state.value = _state.value.copy(
                        googleLinkPrompt = currentPrompt.copy(
                            submitting = false,
                            error = googleLinkConfirmError(e),
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val currentPrompt = _state.value.googleLinkPrompt
                if (currentPrompt != null) {
                    _state.value = _state.value.copy(
                        googleLinkPrompt = currentPrompt.copy(
                            submitting = false,
                            error = UiMessage.Res("googleLinkError"),
                        ),
                    )
                }
            } finally {
                val currentPrompt = _state.value.googleLinkPrompt
                if (currentPrompt?.submitting == true) {
                    _state.value = _state.value.copy(
                        googleLinkPrompt = currentPrompt.copy(submitting = false),
                    )
                }
            }
        }
    }

    /** Obtém o ID token do Google para vincular já no cadastro (opcional). */
    fun linkGoogleForRegister(context: Context) {
        if (_state.value.googleLoading || _state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                googleLoading = true,
                error = null,
                emailError = null,
                cpfConflict = false,
            )
            try {
                val token = GoogleSignIn.idToken(context)
                if (token.isNullOrBlank()) {
                    _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
                } else {
                    applyGoogleRegisterToken(token)
                }
            } catch (e: GetCredentialCancellationException) {
                // Usuário fechou o seletor de contas: não é erro.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
            } finally {
                _state.value = _state.value.copy(googleLoading = false)
            }
        }
    }

    /** Ponto testável da seleção Google no cadastro: pré-preenche e-mail e nome de usuário. */
    fun handleGoogleRegisterToken(token: String) {
        if (_state.value.googleLoading || _state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                googleLoading = true,
                error = null,
                emailError = null,
                cpfConflict = false,
            )
            try {
                if (token.isBlank()) {
                    _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
                } else {
                    applyGoogleRegisterToken(token)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = UiMessage.Res("googleUnavailable"))
            } finally {
                _state.value = _state.value.copy(googleLoading = false)
            }
        }
    }

    private fun applyGoogleRegisterToken(token: String) {
        val profile = GoogleSignIn.profileFromIdToken(token)
        val googleEmail = profile?.email?.trim().orEmpty()
        if (googleEmail.isEmpty()) {
            _state.value = _state.value.copy(error = UiMessage.Res("googleEmailUnknown"))
            return
        }
        val current = _state.value
        val googleName = profile?.name?.trim().orEmpty()
        val nextUsername = if (
            googleName.isNotEmpty() && (!usernameEditedByUser || current.username.isBlank())
        ) {
            googleName
        } else {
            current.username
        }
        _state.value = current.copy(
            googleLinkToken = token,
            googleLinkEmail = googleEmail,
            email = googleEmail,
            username = nextUsername,
            error = null,
            emailError = null,
            usernameError = null,
            cpfConflict = false,
            cpfError = if (current.cpfConflict) null else current.cpfError,
        )
    }

    fun clearGoogleLink() {
        _state.value = _state.value.copy(
            googleLinkToken = null,
            googleLinkEmail = null,
            error = null,
            emailError = null,
        )
    }

    private fun clearPendingGoogleLinkPrompt() {
        pendingGoogleLinkToken = null
        _state.value = _state.value.copy(googleLinkPrompt = null)
    }

    private fun apiFailure(e: ApiException, fallbackKey: String): UiMessage {
        val message = e.message.trim()
        return if (message.isNotEmpty()) UiMessage.Text(message) else UiMessage.Res(fallbackKey)
    }

    private fun googleLoginError(e: ApiException): UiMessage {
        val message = e.message.trim()
        return when {
            e.status == 401 && isGenericLoginFallback(message) -> UiMessage.Res("googleNotLinked")
            message.isNotEmpty() -> UiMessage.Text(message)
            e.status == 401 -> UiMessage.Res("googleNotLinked")
            else -> UiMessage.Res("googleLoginFailed")
        }
    }

    private fun googleLinkConfirmError(e: ApiException): UiMessage {
        val message = e.message.trim()
        return when (e.status) {
            400 -> if (message.isEmpty() || isGenericLoginFallback(message)) {
                UiMessage.Res("googleLinkWrongPassword")
            } else {
                UiMessage.Text(message)
            }
            401 -> if (message.isNotEmpty() && !isGenericLoginFallback(message)) {
                UiMessage.Text(message)
            } else {
                UiMessage.Res("googleNotLinked")
            }
            409 -> if (message.isEmpty() || message == GENERIC_CONFLICT_FALLBACK) {
                UiMessage.Res("googleLinkConflict")
            } else {
                UiMessage.Text(message)
            }
            else -> if (message.isNotEmpty()) {
                UiMessage.Text(message)
            } else {
                UiMessage.Res("googleLinkError")
            }
        }
    }

    private fun isGoogleLinkRequired(e: ApiException): Boolean =
        e.status == 409 && (
            e.errorCode?.equals("GOOGLE_LINK_REQUIRED", ignoreCase = true) == true ||
                e.message.contains("vincular o Google", ignoreCase = true) ||
                e.message.contains("link Google", ignoreCase = true) ||
                e.message.contains("link the Google", ignoreCase = true)
            )

    private fun isGoogleConflict(e: ApiException): Boolean =
        e.errorCode?.contains("GOOGLE", ignoreCase = true) == true ||
            e.message.contains("google", ignoreCase = true)

    private fun isGenericLoginFallback(message: String): Boolean {
        val normalized = message.trim()
        return normalized.isEmpty() ||
            normalized.contains("Verifique suas credenciais", ignoreCase = true) ||
            normalized.contains("Sessão expirada", ignoreCase = true) ||
            normalized.contains("Check your credentials", ignoreCase = true) ||
            normalized.contains("Session expired", ignoreCase = true)
    }

    private fun String?.asAccessNotice(): UiMessage =
        this?.trim()?.takeIf { it.isNotEmpty() }?.let { UiMessage.Text(it) }
            ?: UiMessage.Res("accessEmailSent")

    private companion object {
        const val GENERIC_CONFLICT_FALLBACK = "Já existe um registro com os dados informados."
    }
}
