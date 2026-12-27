package com.ehs.finances.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import retrofit2.HttpException
import java.io.IOException

/** Executa uma chamada e traduz falhas HTTP para [ApiException] com a `message` do backend. */
suspend fun <T> apiCall(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        throw e
    } catch (e: HttpException) {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val path = runCatching { e.response()?.raw()?.request?.url?.encodedPath }.getOrNull().orEmpty()
        throw parseApiException(e.code(), raw, path)
    } catch (e: IOException) {
        throw ApiException("Não foi possível conectar ao servidor.", null)
    }

private val errorJson = Json { ignoreUnknownKeys = true; isLenient = true }

private const val PLAN_LIMIT_CODE = "PLAN_LIMIT_EXCEEDED"
private const val DEFAULT_PLAN_LIMIT_MESSAGE =
    "Este recurso está disponível apenas no plano pago. Assine pelo site para liberar."

/**
 * Converte status + corpo JSON em [ApiException]. Mantém as mensagens já usadas para
 * 400/401/403/404/409/500 e reconhece o 402 `PLAN_LIMIT_EXCEEDED` dos gates de plano.
 */
internal fun parseApiException(code: Int, rawBody: String?, path: String = ""): ApiException {
    val body = rawBody
        ?.takeIf { it.isNotBlank() }
        ?.let { runCatching { errorJson.parseToJsonElement(it).jsonObject }.getOrNull() }
    val bodyMessage = body?.text("message")
    val responseCode = body?.text("code") ?: body?.obj("data")?.text("code")
    val planLimit = if (code == 402 && (responseCode == null || responseCode == PLAN_LIMIT_CODE)) {
        PlanLimitInfo(
            code = responseCode ?: PLAN_LIMIT_CODE,
            feature = body?.text("feature"),
            limit = body?.int("limit"),
            current = body?.int("current"),
            message = bodyMessage,
        )
    } else {
        null
    }
    val message = bodyMessage
        ?: body?.obj("data")?.text("message")
        ?: planLimit?.let { DEFAULT_PLAN_LIMIT_MESSAGE }
        ?: fallbackMessage(code, path)
    return ApiException(message, code, planLimit, responseCode)
}

private fun JsonObject.obj(name: String): JsonObject? = this[name] as? JsonObject

private fun JsonObject.text(name: String): String? {
    val primitive = this[name] as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return primitive.content.takeIf { it.isNotBlank() }
}

private fun JsonObject.int(name: String): Int? {
    val primitive = this[name] as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return primitive.content.toIntOrNull()
}

private fun fallbackMessage(code: Int, path: String): String {
    val isLogin = path.contains("/auth/login")
    val isRegister = path.contains("/auth/register")
    val isGoogleLink = path.contains("/auth/google/link")
    if (isGoogleLink) {
        return when (code) {
            400 -> "O e-mail da conta Google é diferente do e-mail da sua conta."
            409 -> "Não foi possível vincular esta conta Google. Verifique se ela não está vinculada a outro usuário."
            401, 403 -> "Sessão expirada. Entre novamente."
            else -> "A API respondeu com erro $code."
        }
    }
    if (isLogin || isRegister) {
        return when (code) {
            400 -> if (isRegister) "Não foi possível cadastrar. Verifique os dados informados."
            else "Não foi possível entrar. Verifique suas credenciais."
            401 -> if (isLogin) "Não foi possível entrar. Verifique suas credenciais."
            else "Não autorizado."
            409 -> if (isRegister) "CPF já cadastrado." else "Já existe um registro com os dados informados."
            404 -> "Registro não encontrado."
            else -> "A API respondeu com erro $code."
        }
    }
    return when (code) {
        401, 403 -> "Sessão expirada. Entre novamente."
        404 -> "Registro não encontrado."
        else -> "A API respondeu com erro $code."
    }
}
