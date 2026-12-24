package com.ehs.finances.core.site

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ehs.finances.BuildConfig

/**
 * URL do site do Finanças para links externos (assinatura é contratada/gerenciada pela web).
 * Configurável por `ehs.finances.siteBaseUrl` / `EHS_FINANCES_SITE_BASE_URL`; por padrão
 * aponta para `/app/finances/` no mesmo host da API.
 */
object SiteUrl {
    fun base(): String {
        val configured = BuildConfig.SITE_BASE_URL.trim()
        val raw = if (configured.isNotBlank()) {
            configured
        } else {
            "${BuildConfig.API_BASE_URL.trim().ifBlank { "http://10.0.2.2/" }.trimEnd('/')}/app/finances/"
        }
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    fun subscription(): String = "${base()}settings/plan"

    fun open(context: Context, url: String = subscription()): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
