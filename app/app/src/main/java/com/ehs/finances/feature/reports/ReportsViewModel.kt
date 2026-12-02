package com.ehs.finances.feature.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ehs.finances.core.network.ApiException
import com.ehs.finances.data.model.CashflowProjection
import com.ehs.finances.data.model.DashboardReport
import com.ehs.finances.data.model.DashboardSummary
import com.ehs.finances.data.repository.FinanceState
import com.ehs.finances.data.repository.FinancesRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ReportsUiState(
    val months: Int = 6,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val error: String? = null,
    val report: DashboardReport? = null,
    val summary: DashboardSummary? = null,
    val projection: CashflowProjection? = null,
)

class ReportsViewModel(
    private val financeState: FinanceState,
    private val repository: FinancesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private val months = MutableStateFlow(6)
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            combine(financeState.activeAccount, months, reload) { account, count, _ ->
                account to count
            }.collectLatest { (account, count) ->
                load(account?.id, count)
            }
        }
    }

    fun setMonths(value: Int) {
        if (value !in PERIOD_OPTIONS) return
        _state.value = _state.value.copy(months = value)
        months.value = value
    }

    fun refresh() {
        _state.value = _state.value.copy(refreshing = true)
        reload.value++
    }

    private suspend fun load(accountId: String?, count: Int) {
        if (accountId == null) {
            _state.value = _state.value.copy(
                months = count,
                loading = false,
                refreshing = false,
                error = null,
                report = null,
                summary = null,
                projection = null,
            )
            return
        }

        _state.value = _state.value.copy(
            loading = !_state.value.refreshing,
            error = null,
            months = count,
        )
        try {
            coroutineScope {
                val reportDeferred = async { repository.reports(accountId, count) }
                val summaryDeferred = async { runCatching { repository.summary(accountId, monthKey()) }.getOrNull() }
                val projectionDeferred = async { runCatching { repository.projection(accountId, monthKey()) }.getOrNull() }

                val report = reportDeferred.await()
                _state.value = _state.value.copy(
                    loading = false,
                    refreshing = false,
                    report = report,
                    summary = summaryDeferred.await(),
                    projection = projectionDeferred.await(),
                )
            }
        } catch (e: ApiException) {
            _state.value = _state.value.copy(loading = false, refreshing = false, error = e.message)
        } catch (e: Exception) {
            _state.value = _state.value.copy(
                loading = false,
                refreshing = false,
                error = e.message ?: "Não foi possível carregar os relatórios.",
            )
        }
    }

    companion object {
        val PERIOD_OPTIONS = listOf(3, 6, 12)

        private fun monthKey(): String {
            val now = java.time.YearMonth.now()
            return now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"))
        }
    }
}
