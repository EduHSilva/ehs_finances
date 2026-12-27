package com.ehs.finances.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidationTest {
    @Test
    fun `login identifier accepts valid email or CPF with mask`() {
        assertTrue(AuthValidation.isValidLoginIdentifier("pessoa@exemplo.com"))
        assertTrue(AuthValidation.isValidLoginIdentifier("  pessoa@exemplo.com  "))
        assertTrue(AuthValidation.isValidLoginIdentifier("529.982.247-25"))
        assertTrue(AuthValidation.isValidLoginIdentifier("52998224725"))
        assertFalse(AuthValidation.isValidLoginIdentifier(""))
        assertFalse(AuthValidation.isValidLoginIdentifier("pessoa@"))
        assertFalse(AuthValidation.isValidLoginIdentifier("123.456.789-00"))
        assertFalse(AuthValidation.isValidLoginIdentifier("texto"))
    }

    @Test
    fun `login identifier errors distinguish required and invalid`() {
        assertEquals("loginIdentifierRequired", AuthValidation.loginIdentifierError(""))
        assertEquals("loginIdentifierRequired", AuthValidation.loginIdentifierError("   "))
        assertEquals("loginIdentifierInvalid", AuthValidation.loginIdentifierError("invalido"))
        assertNull(AuthValidation.loginIdentifierError("52998224725"))
        assertNull(AuthValidation.loginIdentifierError("pessoa@exemplo.com"))
    }

    @Test
    fun `register fields report localized keys`() {
        assertEquals("emailRequired", AuthValidation.emailError(""))
        assertEquals("emailInvalid", AuthValidation.emailError("invalido"))
        assertNull(AuthValidation.emailError("pessoa@exemplo.com"))
        assertEquals("usernameRequired", AuthValidation.usernameError(""))
        assertEquals("usernameTooShort", AuthValidation.usernameError("A"))
        assertNull(AuthValidation.usernameError("Ana"))
        assertEquals("cpfRequired", AuthValidation.cpfError(""))
        assertEquals("cpfInvalid", AuthValidation.cpfError("111.111.111-11"))
        assertNull(AuthValidation.cpfError("529.982.247-25"))
    }

    @Test
    fun `password requires at least eight characters`() {
        assertEquals("passwordRequired", AuthValidation.passwordError(""))
        assertEquals("passwordTooShort", AuthValidation.passwordError("1234567"))
        assertEquals("passwordTooShort", AuthValidation.passwordError("123456"))
        assertNull(AuthValidation.passwordError("12345678"))
    }
}
