package com.ehs.finances.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorTest {
    @Test
    fun `parses 402 plan limit with backend details`() {
        val raw = """
            {
              "code": "PLAN_LIMIT_EXCEEDED",
              "feature": "accountsPf",
              "limit": 1,
              "current": 1,
              "message": "Seu plano permite apenas 1 conta pessoal."
            }
        """.trimIndent()

        val error = parseApiException(402, raw, "/finances/accounts")

        assertTrue(error.isPlanLimit)
        assertEquals(402, error.status)
        assertEquals("Seu plano permite apenas 1 conta pessoal.", error.message)
        val info = error.planLimit!!
        assertEquals("PLAN_LIMIT_EXCEEDED", info.code)
        assertEquals("accountsPf", info.feature)
        assertEquals(1, info.limit)
        assertEquals(1, info.current)
    }

    @Test
    fun `parses 402 without current for boolean feature`() {
        val raw = """
            {"code":"PLAN_LIMIT_EXCEEDED","feature":"memberInvites","limit":0,"current":null,"message":"Convites disponíveis no plano pago."}
        """.trimIndent()

        val error = parseApiException(402, raw)

        assertTrue(error.isPlanLimit)
        assertEquals("memberInvites", error.planLimit?.feature)
        assertEquals(0, error.planLimit?.limit)
        assertNull(error.planLimit?.current)
        assertEquals("Convites disponíveis no plano pago.", error.message)
    }

    @Test
    fun `402 without message uses friendly default`() {
        val error = parseApiException(402, null)

        assertTrue(error.isPlanLimit)
        assertTrue(error.message.contains("plano pago"))
    }

    @Test
    fun `keeps backend message on 400 and 409 without plan limit`() {
        val badRequest = parseApiException(400, """{"message":"Dados inválidos"}""")
        assertFalse(badRequest.isPlanLimit)
        assertEquals(400, badRequest.status)
        assertEquals("Dados inválidos", badRequest.message)

        val conflict = parseApiException(409, """{"message":"Já existe"}""")
        assertFalse(conflict.isPlanLimit)
        assertEquals(409, conflict.status)
        assertEquals("Já existe", conflict.message)
    }

    @Test
    fun `keeps fallback messages for 401 403 404 500`() {
        val unauthorized = parseApiException(401, null, "/finances/accounts")
        assertFalse(unauthorized.isPlanLimit)
        assertEquals("Sessão expirada. Entre novamente.", unauthorized.message)

        val forbidden = parseApiException(403, null, "/finances/accounts/1/members")
        assertEquals(403, forbidden.status)
        assertEquals("Sessão expirada. Entre novamente.", forbidden.message)

        val notFound = parseApiException(404, null)
        assertEquals("Registro não encontrado.", notFound.message)

        val server = parseApiException(500, null)
        assertEquals("A API respondeu com erro 500.", server.message)

        val login = parseApiException(401, null, "/auth/login")
        assertEquals("Não foi possível entrar. Verifique suas credenciais.", login.message)

        val registerConflict = parseApiException(409, null, "/auth/register")
        assertEquals("CPF já cadastrado.", registerConflict.message)
    }

    @Test
    fun `malformed body falls back without crashing`() {
        val error = parseApiException(400, "not-json")

        assertFalse(error.isPlanLimit)
        assertEquals("A API respondeu com erro 400.", error.message)
    }

    @Test
    fun `parses nested data code and message for google link required`() {
        val raw = """
            {
              "message": "Já existe uma conta com este e-mail. Confirme sua senha para vincular o Google e entrar.",
              "data": {"code": "GOOGLE_LINK_REQUIRED"}
            }
        """.trimIndent()

        val error = parseApiException(409, raw, "/auth/login")

        assertEquals(409, error.status)
        assertEquals("GOOGLE_LINK_REQUIRED", error.errorCode)
        assertEquals(
            "Já existe uma conta com este e-mail. Confirme sua senha para vincular o Google e entrar.",
            error.message,
        )
    }

    @Test
    fun `google link fallbacks are path specific`() {
        val mismatch = parseApiException(400, null, "/auth/google/link")
        assertNull(mismatch.errorCode)
        assertEquals("O e-mail da conta Google é diferente do e-mail da sua conta.", mismatch.message)

        val conflict = parseApiException(409, null, "/auth/google/link")
        assertTrue(conflict.message.contains("vincular esta conta Google"))
    }
}
