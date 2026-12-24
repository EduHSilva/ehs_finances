package com.ehs.finances.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.platform.LocalContext
import com.ehs.finances.core.i18n.LocalStrings
import com.ehs.finances.core.i18n.Strings
import com.ehs.finances.core.network.ApiException
import com.ehs.finances.core.site.SiteUrl

/** Mensagem de feedback: chave traduzível ou texto pronto (erros da API). */
sealed interface UiMessage {
    data class Res(val key: String, val args: Map<String, Any> = emptyMap()) : UiMessage

    data class Text(val value: String) : UiMessage

    /** 402 `PLAN_LIMIT_EXCEEDED`: abre diálogo de upgrade com link para o site. */
    data class PlanLimit(val message: String) : UiMessage
}

fun UiMessage.resolve(strings: Strings): String = when (this) {
    is UiMessage.Text -> value
    is UiMessage.PlanLimit -> message
    is UiMessage.Res -> args.entries.fold(strings[key]) { text, (name, value) ->
        text.replace("{$name}", value.toString())
    }
}

/** Erros 402 de limite de plano viram diálogo de upgrade; os demais mantêm o texto da API. */
fun ApiException.toUiMessage(): UiMessage =
    if (isPlanLimit) UiMessage.PlanLimit(message) else UiMessage.Text(message)

val LocalSnackbarHost = staticCompositionLocalOf<SnackbarHostState> {
    error("SnackbarHostState não fornecido")
}

/** Mostra a mensagem pendente do ViewModel no Snackbar global (ou diálogo de upgrade) e a consome. */
@Composable
fun MessageEffect(
    message: UiMessage?,
    onConsumed: () -> Unit,
) {
    val strings = LocalStrings.current
    val snackbar = LocalSnackbarHost.current
    val context = LocalContext.current
    var planLimit by remember { mutableStateOf<UiMessage.PlanLimit?>(null) }

    LaunchedEffect(message, context) {
        when (message) {
            null -> Unit
            is UiMessage.PlanLimit -> {
                planLimit = message
                onConsumed()
            }
            else -> {
                snackbar.showSnackbar(message.resolve(strings))
                onConsumed()
            }
        }
    }

    planLimit?.let { pending ->
        AlertDialog(
            onDismissRequest = { planLimit = null },
            title = { Text(strings["planLimitTitle"]) },
            text = { Text("${pending.message}\n\n${strings["planLimitDialogHint"]}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        SiteUrl.open(context)
                        planLimit = null
                    },
                ) { Text(strings["subscriptionOpenSite"]) }
            },
            dismissButton = {
                TextButton(onClick = { planLimit = null }) { Text(strings["close"]) }
            },
        )
    }
}
