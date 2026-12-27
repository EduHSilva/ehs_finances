package com.ehs.finances.feature.auth

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoogleSignInTest {
    @Test
    fun `decodes email and explicit name from id token`() {
        val token = token("""{"email":"maria@exemplo.com","name":"Maria Silva"}""")

        val profile = GoogleSignIn.profileFromIdToken(token)

        assertEquals("maria@exemplo.com", profile?.email)
        assertEquals("Maria Silva", profile?.name)
    }

    @Test
    fun `name falls back to given and family name`() {
        val token = token("""{"email":"maria@exemplo.com","given_name":"Maria","family_name":"Silva"}""")

        val profile = GoogleSignIn.profileFromIdToken(token)

        assertEquals("Maria Silva", profile?.name)
    }

    @Test
    fun `name falls back to email prefix`() {
        val token = token("""{"email":"maria.silva@exemplo.com"}""")

        val profile = GoogleSignIn.profileFromIdToken(token)

        assertEquals("maria.silva", profile?.name)
    }

    @Test
    fun `malformed token returns null`() {
        assertNull(GoogleSignIn.profileFromIdToken("not-a-jwt"))
        assertNull(GoogleSignIn.profileFromIdToken("a.invalid-base64.c"))
    }

    private fun token(payload: String): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val header = encoder.encodeToString("""{"alg":"none"}""".toByteArray())
        val body = encoder.encodeToString(payload.toByteArray())
        return "$header.$body.signature"
    }
}
