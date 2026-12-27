package com.ehs.finances.core.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Resposta padrão da API: tudo chega embrulhado em `DefaultResponse`. */
@Serializable
data class Envelope<T>(
    val message: String? = null,
    val data: T? = null,
    val links: Map<String, String>? = null,
)

typealias EmptyEnvelope = Envelope<JsonElement?>

/** Página devolvida pelos endpoints paginados. */
@Serializable
data class PageDto<T>(
    val items: List<T> = emptyList(),
    val total: Long = 0,
    val page: Int = 0,
    val size: Int = 0,
)

/** Corpo do 402 `PLAN_LIMIT_EXCEEDED` devolvido pelos gates de assinatura do `finances`. */
data class PlanLimitInfo(
    val code: String = "PLAN_LIMIT_EXCEEDED",
    val feature: String? = null,
    val limit: Int? = null,
    val current: Int? = null,
    val message: String? = null,
)

class ApiException(
    override val message: String,
    val status: Int? = null,
    val planLimit: PlanLimitInfo? = null,
    val errorCode: String? = null,
) : Exception(message) {
    val isPlanLimit: Boolean get() = planLimit != null
}

fun <T> Envelope<T>.unwrap(): T = data ?: throw ApiException(message ?: "Resposta inesperada da API")
