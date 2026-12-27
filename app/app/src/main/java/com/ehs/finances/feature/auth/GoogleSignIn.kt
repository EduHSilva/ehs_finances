package com.ehs.finances.feature.auth

import android.content.Context
import com.ehs.finances.BuildConfig
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import java.util.Base64

data class GoogleProfile(
    val email: String? = null,
    val name: String? = null,
)

/** Login Google via Credential Manager. O botão só aparece quando o client ID está configurado. */
object GoogleSignIn {
    val isConfigured: Boolean get() = BuildConfig.GOOGLE_CLIENT_ID.isNotBlank()

    suspend fun idToken(context: Context): String? {
        if (!isConfigured) return null
        val manager = CredentialManager.create(context)
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(BuildConfig.GOOGLE_CLIENT_ID)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val response = manager.getCredential(context = context, request = request)
        val credential = response.credential
        if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return GoogleIdTokenCredential.createFrom(credential.data).idToken
        }
        return null
    }

    /** Lê e-mail e nome do payload do ID token para pré-preencher o cadastro e validar o vínculo. */
    fun profileFromIdToken(token: String): GoogleProfile? = runCatching {
        val payload = token.split('.').getOrNull(1) ?: return null
        val decoded = String(Base64.getUrlDecoder().decode(payload), Charsets.UTF_8)
        val json = Json.parseToJsonElement(decoded).jsonObject
        val email = json.string("email")
        val explicitName = json.string("name")
        val givenName = json.string("given_name")
        val familyName = json.string("family_name")
        val combinedName = listOfNotNull(givenName, familyName)
            .joinToString(" ")
            .trim()
            .takeIf { it.isNotEmpty() }
        val name = explicitName
            ?: combinedName
            ?: email?.substringBefore('@')?.takeIf { it.isNotBlank() }
        GoogleProfile(email = email, name = name)
    }.getOrNull()

    /** Lê o e-mail do payload do ID token apenas para exibição na interface. */
    fun emailFromIdToken(token: String): String? = profileFromIdToken(token)?.email

    private fun JsonObject.string(name: String): String? {
        val primitive = this[name] as? JsonPrimitive ?: return null
        if (primitive is JsonNull) return null
        return primitive.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }
}
