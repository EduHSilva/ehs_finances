package com.ehs.finances.feature.auth

import com.ehs.finances.core.network.ApiException
import com.ehs.finances.core.session.AuthSession
import com.ehs.finances.core.session.AuthUser
import com.ehs.finances.core.ui.UiMessage
import com.ehs.finances.data.repository.AuthGateway
import com.ehs.finances.data.repository.LoginOutcome
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var gateway: FakeGateway
    private lateinit var vm: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        gateway = FakeGateway()
        vm = AuthViewModel(gateway)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `login accepts CPF and sends it in email field`() = runTest(dispatcher) {
        vm.setEmail("529.982.247-25")
        vm.setPassword("12345678")

        vm.submit()
        advanceUntilIdle()

        assertEquals("529.982.247-25", gateway.lastLoginEmail)
        assertEquals("12345678", gateway.lastLoginPassword)
        assertNull(vm.state.value.identifierError)
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun `login accepts email identifier`() = runTest(dispatcher) {
        vm.setEmail("pessoa@exemplo.com")
        vm.setPassword("12345678")

        vm.submit()
        advanceUntilIdle()

        assertEquals("pessoa@exemplo.com", gateway.lastLoginEmail)
    }

    @Test
    fun `login validation shows field errors and clears them on input`() = runTest(dispatcher) {
        vm.setEmail("invalido")
        vm.setPassword("123")

        vm.submit()
        advanceUntilIdle()

        assertEquals(0, gateway.loginCalls)
        assertEquals(UiMessage.Res("loginIdentifierInvalid"), vm.state.value.identifierError)
        assertEquals(UiMessage.Res("passwordTooShort"), vm.state.value.passwordError)

        vm.setEmail("pessoa@exemplo.com")
        vm.setPassword("12345678")
        assertNull(vm.state.value.identifierError)
        assertNull(vm.state.value.passwordError)

        vm.submit()
        advanceUntilIdle()
        assertEquals(1, gateway.loginCalls)
    }

    @Test
    fun `login 202 shows access email notice`() = runTest(dispatcher) {
        gateway.loginHandler = { _, _ ->
            LoginOutcome.AccessEmailSent("Se os dados informados estiverem corretos, você receberá as instruções por e-mail.")
        }
        vm.setEmail("pessoa@exemplo.com")
        vm.setPassword("12345678")

        vm.submit()
        advanceUntilIdle()

        assertEquals(
            UiMessage.Text("Se os dados informados estiverem corretos, você receberá as instruções por e-mail."),
            vm.state.value.accessNotice,
        )
        vm.dismissAccessNotice()
        assertNull(vm.state.value.accessNotice)
    }

    @Test
    fun `login 202 without message uses localized notice`() = runTest(dispatcher) {
        gateway.loginHandler = { _, _ -> LoginOutcome.AccessEmailSent(null) }
        vm.setEmail("pessoa@exemplo.com")
        vm.setPassword("12345678")

        vm.submit()
        advanceUntilIdle()

        assertEquals(UiMessage.Res("accessEmailSent"), vm.state.value.accessNotice)
    }

    @Test
    fun `register validates all fields with minimum 8 char password`() = runTest(dispatcher) {
        vm.toggleMode()
        vm.setUsername("A")
        vm.setEmail("invalido")
        vm.setCpf("111.111.111-11")
        vm.setPassword("1234567")

        vm.submit()
        advanceUntilIdle()

        assertEquals(0, gateway.registerCalls)
        assertEquals(UiMessage.Res("emailInvalid"), vm.state.value.emailError)
        assertEquals(UiMessage.Res("usernameTooShort"), vm.state.value.usernameError)
        assertEquals(UiMessage.Res("cpfInvalid"), vm.state.value.cpfError)
        assertEquals(UiMessage.Res("passwordTooShort"), vm.state.value.passwordError)
    }

    @Test
    fun `register 202 keeps backend message and explicit login action`() = runTest(dispatcher) {
        gateway.registerHandler = { _, _, _, _, _ ->
            "Se os dados informados estiverem corretos, você receberá as instruções por e-mail."
        }
        fillValidRegister(vm)

        vm.submit()
        advanceUntilIdle()

        assertTrue(vm.state.value.registered)
        assertEquals(
            "Se os dados informados estiverem corretos, você receberá as instruções por e-mail.",
            vm.state.value.registerMessage,
        )
        assertEquals("52998224725", gateway.lastRegisterCpf)

        vm.dismissRegistered()
        assertEquals(AuthMode.LOGIN, vm.state.value.mode)
        assertFalse(vm.state.value.registered)
        assertEquals("", vm.state.value.password)
        assertNull(vm.state.value.registerMessage)
    }

    @Test
    fun `register 409 CPF conflict highlights field and exposes login guidance`() = runTest(dispatcher) {
        gateway.registerHandler = { _, _, _, _, _ ->
            throw ApiException("CPF já cadastrado.", status = 409)
        }
        fillValidRegister(vm)

        vm.submit()
        advanceUntilIdle()

        assertEquals(AuthMode.REGISTER, vm.state.value.mode)
        assertTrue(vm.state.value.cpfConflict)
        assertEquals(UiMessage.Text("CPF já cadastrado."), vm.state.value.error)
        assertEquals(UiMessage.Text("CPF já cadastrado."), vm.state.value.cpfError)

        vm.setCpf("111.444.777-35")
        assertNull(vm.state.value.cpfError)
        assertFalse(vm.state.value.cpfConflict)
        assertNull(vm.state.value.error)
    }

    @Test
    fun `register 409 CPF conflict without backend message uses localized fallback`() = runTest(dispatcher) {
        gateway.registerHandler = { _, _, _, _, _ ->
            throw ApiException("", status = 409)
        }
        fillValidRegister(vm)

        vm.submit()
        advanceUntilIdle()

        assertEquals(UiMessage.Res("cpfConflict"), vm.state.value.error)
        assertEquals(UiMessage.Res("cpfConflict"), vm.state.value.cpfError)
        assertTrue(vm.state.value.cpfConflict)

        vm.goToLogin()
        assertEquals(AuthMode.LOGIN, vm.state.value.mode)
        assertNull(vm.state.value.error)
        assertNull(vm.state.value.cpfError)
        assertFalse(vm.state.value.cpfConflict)
    }

    @Test
    fun `google login 409 GOOGLE_LINK_REQUIRED opens prompt then confirm links with token and password`() = runTest(dispatcher) {
        val token = idToken("""{"email":"maria@exemplo.com","name":"Maria"}""")
        gateway.googleLoginHandler = { _ ->
            throw ApiException(
                "Já existe uma conta com este e-mail. Confirme sua senha para vincular o Google e entrar.",
                status = 409,
                errorCode = "GOOGLE_LINK_REQUIRED",
            )
        }
        gateway.googleLinkLoginHandler = { _, _ -> LoginOutcome.Authenticated(session()) }

        vm.handleGoogleLoginToken(token)
        advanceUntilIdle()

        val prompt = vm.state.value.googleLinkPrompt
        assertNotNull(prompt)
        assertEquals("maria@exemplo.com", prompt?.email)
        assertNull(vm.state.value.error)
        assertFalse(vm.state.value.googleLoading)

        vm.confirmGoogleLink()
        advanceUntilIdle()
        assertEquals(UiMessage.Res("passwordRequired"), vm.state.value.googleLinkPrompt?.error)

        vm.setGoogleLinkPassword("senha-segura")
        assertNull(vm.state.value.googleLinkPrompt?.error)
        vm.confirmGoogleLink()
        advanceUntilIdle()

        assertEquals(token, gateway.lastGoogleLinkToken)
        assertEquals("senha-segura", gateway.lastGoogleLinkPassword)
        assertNull(vm.state.value.googleLinkPrompt)
        assertEquals(1, gateway.googleLinkLoginCalls)
        assertEquals(1, gateway.googleLinkConfirmCalls)
    }

    @Test
    fun `google link confirm 400 keeps prompt with backend inline message`() = runTest(dispatcher) {
        val token = idToken("""{"email":"maria@exemplo.com"}""")
        gateway.googleLoginHandler = { _ ->
            throw ApiException("Confirme sua senha.", status = 409, errorCode = "GOOGLE_LINK_REQUIRED")
        }
        gateway.googleLinkLoginHandler = { _, _ ->
            throw ApiException("E-mail ou senha inválidos.", status = 400)
        }

        vm.handleGoogleLoginToken(token)
        advanceUntilIdle()
        vm.setGoogleLinkPassword("errada")
        vm.confirmGoogleLink()
        advanceUntilIdle()

        val prompt = vm.state.value.googleLinkPrompt
        assertNotNull(prompt)
        assertEquals("errada", prompt?.password)
        assertEquals(UiMessage.Text("E-mail ou senha inválidos."), prompt?.error)
        assertFalse(prompt?.submitting ?: true)
    }

    @Test
    fun `google link confirm 400 generic fallback maps to localized wrong password`() = runTest(dispatcher) {
        val token = idToken("""{"email":"maria@exemplo.com"}""")
        gateway.googleLoginHandler = { _ ->
            throw ApiException("", status = 409, errorCode = "GOOGLE_LINK_REQUIRED")
        }
        gateway.googleLinkLoginHandler = { _, _ ->
            throw ApiException("Não foi possível entrar. Verifique suas credenciais.", status = 400)
        }

        vm.handleGoogleLoginToken(token)
        advanceUntilIdle()
        vm.setGoogleLinkPassword("errada")
        vm.confirmGoogleLink()
        advanceUntilIdle()

        assertEquals(UiMessage.Res("googleLinkWrongPassword"), vm.state.value.googleLinkPrompt?.error)
    }

    @Test
    fun `google link confirm 409 keeps prompt with conflict message`() = runTest(dispatcher) {
        val token = idToken("""{"email":"maria@exemplo.com"}""")
        gateway.googleLoginHandler = { _ ->
            throw ApiException("", status = 409, errorCode = "GOOGLE_LINK_REQUIRED")
        }
        gateway.googleLinkLoginHandler = { _, _ ->
            throw ApiException("Esta conta Google já está vinculada a outro usuário.", status = 409)
        }

        vm.handleGoogleLoginToken(token)
        advanceUntilIdle()
        vm.setGoogleLinkPassword("senha-segura")
        vm.confirmGoogleLink()
        advanceUntilIdle()

        val prompt = vm.state.value.googleLinkPrompt
        assertNotNull(prompt)
        assertEquals(UiMessage.Text("Esta conta Google já está vinculada a outro usuário."), prompt?.error)
    }

    @Test
    fun `google login 401 shows unlinked account message`() = runTest(dispatcher) {
        gateway.googleLoginHandler = { _ ->
            throw ApiException("Não foi possível entrar. Verifique suas credenciais.", status = 401)
        }

        vm.handleGoogleLoginToken(idToken("""{"email":"maria@exemplo.com"}"""))
        advanceUntilIdle()

        assertEquals(UiMessage.Res("googleNotLinked"), vm.state.value.error)
        assertNull(vm.state.value.googleLinkPrompt)
    }

    @Test
    fun `google login 202 shows access email notice`() = runTest(dispatcher) {
        gateway.googleLoginHandler = { _ -> LoginOutcome.AccessEmailSent("Instruções enviadas.") }

        vm.handleGoogleLoginToken(idToken("""{"email":"maria@exemplo.com"}"""))
        advanceUntilIdle()

        assertEquals(UiMessage.Text("Instruções enviadas."), vm.state.value.accessNotice)
    }

    @Test
    fun `register google prefills email and name locks email and clearing restores editing`() = runTest(dispatcher) {
        vm.toggleMode()
        val token = idToken("""{"email":"maria@exemplo.com","name":"Maria Silva"}""")

        vm.handleGoogleRegisterToken(token)
        advanceUntilIdle()

        assertEquals("maria@exemplo.com", vm.state.value.email)
        assertEquals("Maria Silva", vm.state.value.username)
        assertEquals("maria@exemplo.com", vm.state.value.googleLinkEmail)
        assertEquals(token, vm.state.value.googleLinkToken)

        // E-mail fica bloqueado enquanto o Google está selecionado.
        vm.setEmail("outro@exemplo.com")
        assertEquals("maria@exemplo.com", vm.state.value.email)

        // Nome de usuário continua editável.
        vm.setUsername("Maria Custom")
        assertEquals("Maria Custom", vm.state.value.username)

        // Remover o Google mantém os valores e libera a edição do e-mail.
        vm.clearGoogleLink()
        assertNull(vm.state.value.googleLinkToken)
        assertNull(vm.state.value.googleLinkEmail)
        assertEquals("maria@exemplo.com", vm.state.value.email)
        assertEquals("Maria Custom", vm.state.value.username)

        vm.setEmail("outro@exemplo.com")
        assertEquals("outro@exemplo.com", vm.state.value.email)

        // Depois de editar manualmente, um novo Google não sobrescreve o username.
        vm.handleGoogleRegisterToken(idToken("""{"email":"outra@exemplo.com","name":"Outra Pessoa"}"""))
        advanceUntilIdle()
        assertEquals("outra@exemplo.com", vm.state.value.email)
        assertEquals("Maria Custom", vm.state.value.username)
    }

    @Test
    fun `register google selected sends token and prefilled data`() = runTest(dispatcher) {
        vm.toggleMode()
        val token = idToken("""{"email":"maria@exemplo.com","name":"Maria Silva"}""")
        vm.handleGoogleRegisterToken(token)
        advanceUntilIdle()
        gateway.registerHandler = { _, _, _, _, _ -> "Cadastro recebido." }

        vm.setCpf("529.982.247-25")
        vm.setPassword("12345678")
        vm.submit()
        advanceUntilIdle()

        assertEquals(token, gateway.lastRegisterTokenGmail)
        assertEquals("maria@exemplo.com", gateway.lastRegisterEmail)
        assertEquals("Maria Silva", gateway.lastRegisterUsername)
        assertTrue(vm.state.value.registered)
        assertEquals("Cadastro recebido.", vm.state.value.registerMessage)
    }

    private fun fillValidRegister(vm: AuthViewModel) {
        vm.toggleMode()
        vm.setUsername("Maria")
        vm.setEmail("maria@exemplo.com")
        vm.setCpf("529.982.247-25")
        vm.setPassword("12345678")
    }

    private fun idToken(payload: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"none"}""".toByteArray())
        val body = encoder.encodeToString(payload.toByteArray())
        return "$header.$body.signature"
    }

    private fun session(): AuthSession = AuthSession(
        token = "token",
        user = AuthUser(id = "1", name = "Maria", email = "maria@exemplo.com"),
    )

    private class FakeGateway : AuthGateway {
        var loginHandler: suspend (String, String) -> LoginOutcome = { _, _ ->
            LoginOutcome.Authenticated(
                AuthSession(token = "token", user = AuthUser(id = "1", email = "pessoa@exemplo.com")),
            )
        }
        var googleLoginHandler: suspend (String) -> LoginOutcome = { _ ->
            LoginOutcome.Authenticated(
                AuthSession(token = "token", user = AuthUser(id = "1", email = "maria@exemplo.com")),
            )
        }
        var googleLinkLoginHandler: suspend (String, String) -> LoginOutcome = { _, _ ->
            LoginOutcome.Authenticated(
                AuthSession(token = "token", user = AuthUser(id = "1", email = "maria@exemplo.com")),
            )
        }
        var registerHandler: suspend (String, String, String, String, String?) -> String? = { _, _, _, _, _ -> null }

        var loginCalls = 0
        var lastLoginEmail: String? = null
        var lastLoginPassword: String? = null
        var googleLinkLoginCalls = 0
        var googleLinkConfirmCalls = 0
        var lastGoogleLinkToken: String? = null
        var lastGoogleLinkPassword: String? = null
        var registerCalls = 0
        var lastRegisterEmail: String? = null
        var lastRegisterUsername: String? = null
        var lastRegisterPassword: String? = null
        var lastRegisterCpf: String? = null
        var lastRegisterTokenGmail: String? = null

        override suspend fun login(email: String, password: String): LoginOutcome {
            loginCalls++
            lastLoginEmail = email
            lastLoginPassword = password
            return loginHandler(email, password)
        }

        override suspend fun loginWithGoogle(idToken: String): LoginOutcome {
            googleLinkLoginCalls++
            lastGoogleLinkToken = idToken
            return googleLoginHandler(idToken)
        }

        override suspend fun loginWithGoogleAndPassword(idToken: String, password: String): LoginOutcome {
            googleLinkConfirmCalls++
            lastGoogleLinkToken = idToken
            lastGoogleLinkPassword = password
            return googleLinkLoginHandler(idToken, password)
        }

        override suspend fun register(
            email: String,
            username: String,
            password: String,
            cpf: String,
            tokenGmail: String?,
        ): String? {
            registerCalls++
            lastRegisterEmail = email
            lastRegisterUsername = username
            lastRegisterPassword = password
            lastRegisterCpf = cpf
            lastRegisterTokenGmail = tokenGmail
            return registerHandler(email, username, password, cpf, tokenGmail)
        }
    }
}
