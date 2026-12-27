package com.ehs.finances.feature.profile

import android.content.Context
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.finances.core.network.ApiException
import com.ehs.finances.core.ui.UiMessage
import com.ehs.finances.core.ui.toUiMessage
import com.ehs.finances.data.model.AccountMember
import com.ehs.finances.data.model.AccountMembers
import com.ehs.finances.data.model.FinancialAccountInput
import com.ehs.finances.data.model.IncomingAccountInvite
import com.ehs.finances.data.model.SubscriptionMe
import com.ehs.finances.data.repository.AuthRepository
import com.ehs.finances.data.repository.FinanceState
import com.ehs.finances.data.repository.FinancesRepository
import com.ehs.finances.data.repository.PaymentsRepository
import com.ehs.finances.feature.auth.GoogleSignIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileUiState(
    val username: String = "",
    val email: String = "",
    val cpf: String? = null,
    val googleLinked: Boolean = false,
    val googleEmail: String? = null,
    val googleBusy: Boolean = false,
    val saving: Boolean = false,
    val loading: Boolean = false,
    val creatingAccount: Boolean = false,
    val accountsError: String? = null,
    val members: AccountMembers? = null,
    val membersLoading: Boolean = false,
    val membersError: String? = null,
    val memberActionRunning: Boolean = false,
    val incomingInvites: List<IncomingAccountInvite> = emptyList(),
    val invitesLoading: Boolean = false,
    val subscription: SubscriptionMe? = null,
    val subscriptionLoading: Boolean = false,
    val subscriptionLoaded: Boolean = false,
    val subscriptionError: Boolean = false,
    val error: UiMessage? = null,
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val financeState: FinanceState,
    private val financesRepository: FinancesRepository,
    private val paymentsRepository: PaymentsRepository,
) : ViewModel() {
    private val session = authRepository.currentSession.value
    private var membersAccountId: String? = null

    private val _state = MutableStateFlow(
        ProfileUiState(
            username = session?.user?.name.orEmpty(),
            email = session?.user?.email.orEmpty(),
            cpf = session?.user?.cpf,
            googleLinked = session?.user?.googleLinked ?: false,
            googleEmail = session?.user?.googleEmail,
        ),
    )
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    private val _message = MutableStateFlow<UiMessage?>(null)
    val message: StateFlow<UiMessage?> = _message.asStateFlow()

    fun setUsername(value: String) {
        _state.value = _state.value.copy(username = value, error = null)
    }

    fun consumeMessage() {
        _message.value = null
    }

    /** Recarrega perfil, contas e preferências (equivalente ao onMounted da tela de configurações). */
    fun load() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, accountsError = null)
            try {
                runCatching { authRepository.refreshUser() }
                    .onSuccess { syncUser() }
                financeState.load(force = true)
                financeState.error.value?.let { error ->
                    _state.value = _state.value.copy(accountsError = error)
                }
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
            loadInvites()
            loadSubscription()
        }
    }

    /** Busca o status da assinatura sem bloquear o perfil; falha vira estado amigável com retry. */
    fun loadSubscription() {
        if (_state.value.subscriptionLoading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(subscriptionLoading = true, subscriptionError = false)
            try {
                val me = paymentsRepository.subscriptionMe()
                _state.value = _state.value.copy(
                    subscription = me,
                    subscriptionLoaded = true,
                    subscriptionError = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(subscriptionError = true)
            } finally {
                _state.value = _state.value.copy(subscriptionLoading = false)
            }
        }
    }

    fun saveUsername() {
        val current = _state.value
        if (current.saving) return
        val username = current.username.trim()
        if (username.length < 2) {
            _state.value = current.copy(error = UiMessage.Res("usernameTooShort"))
            return
        }
        if (username == session?.user?.name) {
            _message.value = UiMessage.Res("profileSaveSuccess")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(saving = true, error = null)
            try {
                authRepository.updateUsername(username)
                syncUser()
                _message.value = UiMessage.Res("profileSaveSuccess")
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("profileSaveFailed")
            } finally {
                _state.value = _state.value.copy(saving = false)
            }
        }
    }

    fun createAccount(name: String, type: String, openingBalance: Double) {
        if (_state.value.creatingAccount) return
        viewModelScope.launch {
            _state.value = _state.value.copy(creatingAccount = true)
            try {
                financeState.createAccount(
                    FinancialAccountInput(
                        name = name.trim(),
                        type = type,
                        openingBalance = openingBalance,
                    ),
                )
                _message.value = UiMessage.Res("accountCreated")
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("accountCreateFailed")
            } finally {
                _state.value = _state.value.copy(creatingAccount = false)
            }
        }
    }

    fun setActiveAccount(accountId: String) {
        financeState.setActiveAccount(accountId)
        loadMembers()
    }

    /** Salva a preferência de exibir a conta PJ, como o checkbox da tela de configurações do web. */
    fun setShowBusinessAccount(value: Boolean) {
        if (financeState.preferences.value.showBusinessAccount == value) return
        viewModelScope.launch {
            try {
                financeState.updatePreferences(
                    financeState.preferences.value.copy(showBusinessAccount = value),
                )
            } catch (e: Exception) {
                _message.value = UiMessage.Res("preferencesSaveFailed")
            }
        }
    }

    fun loadMembers() {
        val accountId = financeState.activeAccountId.value
        if (accountId == null || !isActiveOwner()) {
            membersAccountId = null
            _state.value = _state.value.copy(members = null, membersError = null, membersLoading = false)
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(membersLoading = true, membersError = null)
            try {
                val members = financesRepository.accountMembers(accountId)
                membersAccountId = accountId
                _state.value = _state.value.copy(members = members)
            } catch (e: ApiException) {
                _state.value = _state.value.copy(membersError = e.message)
            } catch (e: Exception) {
                _state.value = _state.value.copy(membersError = e.message)
            } finally {
                _state.value = _state.value.copy(membersLoading = false)
            }
        }
    }

    fun inviteMember(email: String) {
        val accountId = financeState.activeAccountId.value ?: return
        if (!isActiveOwner() || _state.value.memberActionRunning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(memberActionRunning = true)
            try {
                financesRepository.inviteAccountMember(accountId, email)
                _message.value = UiMessage.Res("inviteSent")
                loadMembers()
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("inviteSendFailed")
            } finally {
                _state.value = _state.value.copy(memberActionRunning = false)
            }
        }
    }

    fun resendInvite(member: AccountMember) {
        val accountId = membersAccountId ?: return
        if (!isActiveOwner() || _state.value.memberActionRunning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(memberActionRunning = true)
            try {
                financesRepository.resendAccountInvite(accountId, member.id)
                _message.value = UiMessage.Res("inviteResent")
                loadMembers()
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("inviteSendFailed")
            } finally {
                _state.value = _state.value.copy(memberActionRunning = false)
            }
        }
    }

    fun revokeMember(member: AccountMember) {
        val accountId = membersAccountId ?: return
        if (!isActiveOwner() || _state.value.memberActionRunning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(memberActionRunning = true)
            try {
                financesRepository.revokeAccountMember(accountId, member.id)
                _message.value = UiMessage.Res(
                    if (member.isActive) "memberRemoved" else "inviteCancelled",
                )
                loadMembers()
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("memberRemoveFailed")
            } finally {
                _state.value = _state.value.copy(memberActionRunning = false)
            }
        }
    }

    fun loadInvites() {
        viewModelScope.launch {
            _state.value = _state.value.copy(invitesLoading = true)
            try {
                val invites = financesRepository.accountInvites()
                _state.value = _state.value.copy(incomingInvites = invites)
            } catch (e: Exception) {
                _state.value = _state.value.copy(incomingInvites = emptyList())
            } finally {
                _state.value = _state.value.copy(invitesLoading = false)
            }
        }
    }

    fun acceptInvite(invite: IncomingAccountInvite) {
        if (_state.value.memberActionRunning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(memberActionRunning = true)
            try {
                financesRepository.acceptAccountInvite(invite.id)
                _message.value = UiMessage.Res("inviteAccepted")
                financeState.load(force = true)
                loadMembers()
                loadInvites()
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("inviteAcceptFailed")
            } finally {
                _state.value = _state.value.copy(memberActionRunning = false)
            }
        }
    }

    fun declineInvite(invite: IncomingAccountInvite) {
        if (_state.value.memberActionRunning) return
        viewModelScope.launch {
            _state.value = _state.value.copy(memberActionRunning = true)
            try {
                financesRepository.declineAccountInvite(invite.id)
                _message.value = UiMessage.Res("inviteDeclined")
                loadInvites()
            } catch (e: ApiException) {
                _message.value = e.toUiMessage()
            } catch (e: Exception) {
                _message.value = UiMessage.Res("inviteDeclineFailed")
            } finally {
                _state.value = _state.value.copy(memberActionRunning = false)
            }
        }
    }

    fun logout() {
        financeState.clear()
        authRepository.logout()
    }

    fun linkGoogle(context: Context) {
        if (_state.value.googleBusy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(googleBusy = true)
            try {
                val token = GoogleSignIn.idToken(context)
                if (token.isNullOrBlank()) {
                    _message.value = UiMessage.Res("googleLinkFailed")
                } else {
                    val profile = GoogleSignIn.profileFromIdToken(token)
                    val googleEmail = profile?.email?.trim().orEmpty()
                    val accountEmail = _state.value.email.ifBlank {
                        authRepository.currentSession.value?.user?.email.orEmpty()
                    }.trim()
                    when {
                        googleEmail.isEmpty() -> {
                            _message.value = UiMessage.Res("googleEmailUnknown")
                        }
                        !googleEmail.equals(accountEmail, ignoreCase = true) -> {
                            _message.value = UiMessage.Res(
                                "googleEmailMismatchProfile",
                                mapOf("googleEmail" to googleEmail, "email" to accountEmail),
                            )
                        }
                        else -> {
                            val successMessage = authRepository.linkGoogle(token)
                            syncUser()
                            _message.value = successMessage?.takeIf { it.isNotBlank() }
                                ?.let { UiMessage.Text(it) }
                                ?: UiMessage.Res("googleLinkedSuccess")
                        }
                    }
                }
            } catch (e: GetCredentialCancellationException) {
                // Usuário fechou o seletor de contas: não é erro.
            } catch (e: ApiException) {
                _message.value = when {
                    e.message.isNotBlank() -> UiMessage.Text(e.message)
                    e.status == 400 -> UiMessage.Res("googleEmailMismatch")
                    e.status == 409 -> UiMessage.Res("googleLinkConflict")
                    else -> UiMessage.Res("googleLinkFailed")
                }
            } catch (e: Exception) {
                _message.value = UiMessage.Res("googleLinkFailed")
            } finally {
                _state.value = _state.value.copy(googleBusy = false)
            }
        }
    }

    fun unlinkGoogle() {
        if (_state.value.googleBusy) return
        viewModelScope.launch {
            _state.value = _state.value.copy(googleBusy = true)
            try {
                val successMessage = authRepository.unlinkGoogle()
                syncUser()
                _message.value = successMessage?.takeIf { it.isNotBlank() }
                    ?.let { UiMessage.Text(it) }
                    ?: UiMessage.Res("googleUnlinkedSuccess")
            } catch (e: ApiException) {
                _message.value = if (e.message.isNotBlank()) {
                    UiMessage.Text(e.message)
                } else {
                    UiMessage.Res("googleUnlinkFailed")
                }
            } catch (e: Exception) {
                _message.value = UiMessage.Res("googleUnlinkFailed")
            } finally {
                _state.value = _state.value.copy(googleBusy = false)
            }
        }
    }

    private fun isActiveOwner(): Boolean {
        val activeId = financeState.activeAccountId.value ?: return false
        val account = financeState.accounts.value.firstOrNull { it.id == activeId }
            ?: financeState.activeAccount.value?.takeIf { it.id == activeId }
        return account?.isOwner == true
    }

    private fun syncUser() {
        val user = authRepository.currentSession.value?.user ?: return
        _state.value = _state.value.copy(
            username = user.name,
            email = user.email,
            cpf = user.cpf,
            googleLinked = user.googleLinked,
            googleEmail = user.googleEmail,
        )
    }
}
