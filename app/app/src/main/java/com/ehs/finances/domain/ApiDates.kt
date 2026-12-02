package com.ehs.finances.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Datas da API. O back serializa `java.util.Date` como ISO-8601 (ou epoch millis, dependendo do
 * mapper); [parse] aceita as duas formas. Datas enviadas vão como ISO-8601.
 *
 * O back grava "dia escolhido" como meia-noite ou meio-dia em UTC (aportes, extrato, recorrência),
 * então o dia é sempre lido em UTC — ler no fuso do aparelho fazia 01/11 aparecer como 31/10.
 */
object ApiDates {
    private val dateOnly = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun parse(value: JsonElement?): LocalDate? {
        val primitive = value as? JsonPrimitive ?: return null
        if (primitive.isString) return parse(primitive.content)
        val millis = primitive.content.toLongOrNull() ?: return null
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
    }

    fun parse(value: String?): LocalDate? {
        if (value.isNullOrBlank()) return null
        if (dateOnly.matches(value)) return runCatching { LocalDate.parse(value) }.getOrNull()
        val instant = runCatching { Instant.parse(value) }.getOrNull()
            ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
            ?: runCatching {
                LocalDateTime.parse(value).atZone(ZoneOffset.UTC).toInstant()
            }.getOrNull()
        return instant?.atZone(ZoneOffset.UTC)?.toLocalDate()
    }

    /**
     * Envia o dia escolhido como meio-dia local sem fuso, igual ao web
     * (`yyyy-MM-ddT12:00:00`). O meio-dia evita que o dia mude quando o servidor
     * interpreta o valor em outro fuso.
     */
    fun toApi(value: LocalDate): String = value.atTime(12, 0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

    fun format(value: LocalDate?, locale: Locale): String =
        value?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", locale)) ?: "—"

    fun formatMonth(value: YearMonth, locale: Locale): String {
        val pattern = if (locale.language.equals("pt", ignoreCase = true)) "MMMM 'de' yyyy" else "MMMM yyyy"
        return value.format(DateTimeFormatter.ofPattern(pattern, locale))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }
}
