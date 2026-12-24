package com.ehs.finances.data.repository

import com.ehs.finances.core.network.apiCall
import com.ehs.finances.data.mappers.toModel
import com.ehs.finances.data.model.SubscriptionMe
import com.ehs.finances.data.remote.PaymentsApi

/** Status da assinatura do usuário logado; o app apenas lê, contratação/portal ficam no site. */
class PaymentsRepository(private val api: PaymentsApi) {
    suspend fun subscriptionMe(): SubscriptionMe = apiCall { api.subscriptionMe().toModel() }
}
