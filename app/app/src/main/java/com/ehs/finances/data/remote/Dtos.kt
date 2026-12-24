package com.ehs.finances.data.remote

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------------
// Auth (/users)
// ---------------------------------------------------------------------------

@Serializable
data class LoginRequest(
    val email: String? = null,
    val password: String? = null,
    val tokenGmail: String? = null,
    // O users exige `app` no login; sem ele a API responde 403.
    // Sem default de propósito: o Json usa encodeDefaults=false e o campo sumiria do corpo.
    val app: String,
)

@Serializable
data class LoginDto(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val lastLogin: String? = null,
    val token: String? = null,
    val roles: List<String> = emptyList(),
    val apps: List<String> = emptyList(),
    val cpf: String? = null,
    val googleLinked: Boolean = false,
    val googleEmail: String? = null,
)

@Serializable
data class RegisterRequest(
    val email: String,
    val username: String,
    val password: String,
    val cpf: String,
    val role: String,
    val tokenGmail: String? = null,
)

@Serializable
data class GoogleLinkRequest(val tokenGmail: String)

@Serializable
data class UserDto(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val createdDate: String? = null,
    val status: String? = null,
    val roles: List<String> = emptyList(),
    val companyName: String? = null,
)

@Serializable
data class UpdateUserRequest(val username: String)

// ---------------------------------------------------------------------------
// Contas e preferências (/finances)
// ---------------------------------------------------------------------------

@Serializable
data class FinanceAccountDto(
    val id: String = "",
    val name: String = "",
    val type: String = "PF",
    val openingBalance: Double = 0.0,
    val balance: Double = 0.0,
    val currency: String = "BRL",
    val role: String? = null,
)

@Serializable
data class AccountMemberDto(
    val id: String = "",
    val accountId: String = "",
    val email: String = "",
    val name: String? = null,
    val userId: String? = null,
    val status: String = "PENDING",
    val expiresAt: String? = null,
    val acceptedAt: String? = null,
    val createdAt: String? = null,
    val token: String? = null,
)

@Serializable
data class AccountMembersDto(
    val accountId: String = "",
    val accountName: String = "",
    val ownerId: String = "",
    val ownerName: String? = null,
    val ownerEmail: String? = null,
    val members: List<AccountMemberDto> = emptyList(),
)

@Serializable
data class IncomingAccountInviteDto(
    val id: String = "",
    val accountId: String = "",
    val accountName: String = "",
    val ownerId: String = "",
    val ownerName: String? = null,
    val ownerEmail: String? = null,
    val email: String = "",
    val expiresAt: String? = null,
)

@Serializable
data class InviteAccountMemberRequest(val email: String)

@Serializable
data class CreateFinanceAccountRequest(
    val name: String,
    val type: String,
    val openingBalance: Double,
)

@Serializable
data class FinancePreferencesDto(
    val showBusinessAccount: Boolean = true,
    val currency: String = "BRL",
)

@Serializable
data class UpdateFinancePreferencesRequest(
    val showBusinessAccount: Boolean,
    val currency: String,
)

// ---------------------------------------------------------------------------
// Categorias
// ---------------------------------------------------------------------------

@Serializable
data class CategoryDto(
    val id: String = "",
    val title: String = "",
    val color: String = "#0F766E",
    val goal: Int = 0,
    val classification: String = "ESSENTIAL",
    val income: Boolean = false,
    val defaultKey: String? = null,
)

@Serializable
data class AddCategoryRequest(
    val title: String,
    val color: String,
    val goal: Int,
    val classification: String,
    val income: Boolean,
)

@Serializable
data class UpdateCategoryRequest(
    val title: String,
    val goal: Int,
    val color: String,
    val classification: String,
    val income: Boolean,
)

// ---------------------------------------------------------------------------
// Transações
// ---------------------------------------------------------------------------

@Serializable
data class TransactionDto(
    val id: String = "",
    val income: Boolean = false,
    val value: Double = 0.0,
    val category: String = "",
    val categoryID: String? = null,
    val categoryKey: String? = null,
    val classification: String? = null,
    val recurrence: String? = null,
    val executionDate: String? = null,
    val title: String = "",
    val status: String = "OK",
    val accountId: String? = null,
    // Campos novos do contrato (todos opcionais para tolerar versões antigas da API).
    val entryType: String? = null,
    val creditCardId: String? = null,
    val creditCardName: String? = null,
    val transferId: String? = null,
    val counterpartAccountId: String? = null,
    val invoiceDueDate: String? = null,
)

@Serializable
data class AddTransactionRequest(
    val income: Boolean,
    val value: Double,
    val categoryID: String? = null,
    val title: String,
    val recurrencyID: String? = null,
    val executionDate: String,
    val accountId: String? = null,
    val status: String? = null,
    val creditCardId: String? = null,
)

@Serializable
data class UpdateTransactionRequest(
    val value: Double,
    val title: String,
    val executionDate: String? = null,
    val categoryID: String? = null,
    val income: Boolean? = null,
    val status: String? = null,
    val creditCardId: String? = null,
    val clearCreditCard: Boolean? = null,
)

@Serializable
data class ConfirmValueRequest(val value: Double)

// ---------------------------------------------------------------------------
// Recorrências
// ---------------------------------------------------------------------------

@Serializable
data class RecurrenceDto(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val categoryID: String? = null,
    val categoryKey: String? = null,
    val day: Int = 1,
    val type: String = "MONTH",
    val value: Double = 0.0,
    val income: Boolean = false,
    val installments: Int? = null,
    val payed: Int? = null,
    val status: String = "ACTIVE",
    val accountId: String? = null,
    val creditCardId: String? = null,
    val creditCardName: String? = null,
)

@Serializable
data class AddRecurrenceRequest(
    val day: Int,
    val income: Boolean,
    val categoryID: String,
    val type: String,
    val installments: Int? = null,
    val payed: Int? = null,
    val value: Double,
    val title: String,
    val accountId: String? = null,
    val status: String? = null,
    val creditCardId: String? = null,
)

@Serializable
data class UpdateRecurrenceRequest(
    val day: Int,
    val title: String,
    val installments: Int? = null,
    val payed: Int? = null,
    val value: Double,
    val categoryID: String? = null,
    val income: Boolean? = null,
    val status: String? = null,
    val creditCardId: String? = null,
    val clearCreditCard: Boolean? = null,
)

// ---------------------------------------------------------------------------
// Metas mensais
// ---------------------------------------------------------------------------

@Serializable
data class MonthlyGoalDto(
    val id: String = "",
    val accountId: String = "",
    val title: String = "",
    val mode: String = "FIXED",
    val amount: Double = 0.0,
    val initialBalance: Double? = null,
    val objective: Double? = null,
    val periodMonth: String = "",
    val active: Boolean = true,
    val paused: Boolean = false,
    val reserve: Boolean = false,
)

@Serializable
data class MonthlyGoalRequest(
    val title: String,
    val accountId: String,
    val mode: String,
    val amount: Double,
    val initialBalance: Double? = null,
    val objective: Double? = null,
    val periodMonth: String,
    val active: Boolean,
    // Sem default de propósito: com encodeDefaults=false o campo sumiria do corpo e o
    // Jackson 3 do backend rejeita `null` em primitive booleano (400 "Invalid request").
    val paused: Boolean,
    val reserve: Boolean,
)

@Serializable
data class GoalContributionRequest(
    val amount: Double,
    val date: String,
    val transactionId: String? = null,
    val adjustment: Boolean,
)

@Serializable
data class MonthlyGoalSummaryDto(
    val goalId: String = "",
    val accountId: String = "",
    val title: String = "",
    val periodMonth: String = "",
    val incomeBase: Double = 0.0,
    val expected: Double = 0.0,
    val realized: Double = 0.0,
    val difference: Double = 0.0,
    val progress: Double = 0.0,
    val initialBalance: Double? = null,
    val objective: Double? = null,
    val saved: Double? = null,
    val objectiveProgress: Double? = null,
)

// ---------------------------------------------------------------------------
// Painéis, projeção e investimentos
// ---------------------------------------------------------------------------

@Serializable
data class InvestmentSummaryDto(
    val accountId: String = "",
    val totalContributions: Double = 0.0,
    val totalWithdrawals: Double = 0.0,
    val balance: Double = 0.0,
    val currency: String = "BRL",
)

@Serializable
data class DashboardSummaryDto(
    val accountId: String = "",
    val horizonDays: Int = 90,
    val calculatedAt: String? = null,
    val cash: DashboardCashDto = DashboardCashDto(),
    val investments: DashboardInvestmentsDto = DashboardInvestmentsDto(),
    val netWorth: DashboardNetWorthDto = DashboardNetWorthDto(),
    val cards: DashboardCardsDto? = null,
    val livingCost: LivingCostDto = LivingCostDto(),
    val topCategories: List<CategoryShareDto> = emptyList(),
)

@Serializable
data class DashboardCardsDto(
    val openInvoicesTotal: Double = 0.0,
    val cards: List<DashboardCardTotalDto> = emptyList(),
)

@Serializable
data class DashboardCardTotalDto(
    val cardId: String = "",
    val name: String = "",
    val total: Double = 0.0,
)

@Serializable
data class DashboardCashDto(
    val currentBalance: Double = 0.0,
    val monthIncome: Double = 0.0,
    val monthExpenses: Double = 0.0,
    val monthNet: Double = 0.0,
    val projectedClosingBalance: Double = 0.0,
)

@Serializable
data class DashboardInvestmentsDto(
    val total: Double = 0.0,
    val monthContributions: Double = 0.0,
    val monthWithdrawals: Double = 0.0,
    val monthNet: Double = 0.0,
    val projectedClosingBalance: Double = 0.0,
)

@Serializable
data class DashboardNetWorthDto(
    val current: Double = 0.0,
    val projected: Double = 0.0,
)

@Serializable
data class LivingCostDto(
    val monthlyAverage: Double? = null,
    val months: Int = 6,
    val total: Double = 0.0,
    val reserve: ReserveDto? = null,
)

@Serializable
data class ReserveDto(
    val goalId: String? = null,
    val title: String? = null,
    val total: Double = 0.0,
    val months: Double? = null,
)

@Serializable
data class CategoryShareDto(
    val categoryId: String? = null,
    val title: String? = null,
    val color: String? = null,
    val amount: Double = 0.0,
    val share: Double = 0.0,
)

@Serializable
data class DashboardPendingDto(
    val accountId: String = "",
    val horizonDays: Int = 30,
    val items: List<PendingItemDto> = emptyList(),
)

@Serializable
data class PendingItemDto(
    val id: String = "",
    val kind: String = "TRANSACTION",
    val title: String = "",
    val amount: Double = 0.0,
    val income: Boolean = false,
    val date: String? = null,
    val status: String = "",
    val cardId: String? = null,
    val cardName: String? = null,
    val invoiceMonth: String? = null,
)

@Serializable
data class CashflowProjectionDto(
    val accountId: String = "",
    val horizonDays: Int = 90,
    val calculatedAt: String? = null,
    val currentBalance: Double = 0.0,
    val closingBalance: Double = 0.0,
    val confidence: String = "LOW",
    val assumptions: List<String> = emptyList(),
    val series: List<ProjectionPointDto> = emptyList(),
    val items: List<ProjectionItemDto> = emptyList(),
)

@Serializable
data class ProjectionPointDto(
    val date: String? = null,
    val balance: Double = 0.0,
    val knownIncome: Double = 0.0,
    val knownExpenses: Double = 0.0,
    val estimatedIncome: Double = 0.0,
    val estimatedExpenses: Double = 0.0,
)

@Serializable
data class ProjectionItemDto(
    val date: String? = null,
    val title: String = "",
    val amount: Double = 0.0,
    val income: Boolean = false,
    val kind: String = "",
    val recurrenceId: String? = null,
    val installmentNumber: Int? = null,
    val installments: Int? = null,
    val payed: Int? = null,
)

@Serializable
data class DashboardReportDto(
    val accountId: String = "",
    val months: Int = 6,
    val calculatedAt: String? = null,
    val fromMonth: String? = null,
    val toMonth: String? = null,
    val totals: DashboardReportTotalsDto = DashboardReportTotalsDto(),
    val monthly: List<DashboardReportMonthDto> = emptyList(),
    val categories: List<ReportCategoryDto> = emptyList(),
)

@Serializable
data class DashboardReportTotalsDto(
    val income: Double = 0.0,
    val expenses: Double = 0.0,
    val net: Double = 0.0,
    val savingsRate: Double = 0.0,
    val essential: Double = 0.0,
    val recreation: Double = 0.0,
    val investments: Double = 0.0,
)

@Serializable
data class DashboardReportMonthDto(
    val month: String = "",
    val income: Double = 0.0,
    val expenses: Double = 0.0,
    val net: Double = 0.0,
    val essential: Double = 0.0,
    val recreation: Double = 0.0,
    val investments: Double = 0.0,
)

@Serializable
data class ReportCategoryDto(
    val categoryId: String? = null,
    val title: String? = null,
    val color: String? = null,
    val classification: String? = null,
    val amount: Double = 0.0,
    val share: Double = 0.0,
)

// ---------------------------------------------------------------------------
// Cartões de crédito e faturas
// ---------------------------------------------------------------------------

@Serializable
data class CreditCardDto(
    val id: String = "",
    val accountId: String = "",
    val name: String = "",
    val cardLimit: Double? = null,
    val closingDay: Int = 1,
    val dueDay: Int = 1,
    val status: String = "ACTIVE",
    val openInvoiceTotal: Double = 0.0,
)

@Serializable
data class CreateCreditCardRequest(
    val accountId: String,
    val name: String,
    val cardLimit: Double? = null,
    val closingDay: Int,
    val dueDay: Int,
)

@Serializable
data class UpdateCreditCardRequest(
    val name: String,
    val cardLimit: Double? = null,
    val closingDay: Int,
    val dueDay: Int,
)

@Serializable
data class CreditCardInvoiceDto(
    val cardId: String = "",
    val invoiceMonth: String = "",
    val closingDate: String? = null,
    val dueDate: String? = null,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val remaining: Double = 0.0,
    val status: String = "OPEN",
    val payments: List<CreditCardInvoicePaymentDto> = emptyList(),
)

@Serializable
data class CreditCardInvoicePaymentDto(
    val id: String = "",
    val invoiceMonth: String? = null,
    val value: Double = 0.0,
    val date: String? = null,
    val transactionId: String? = null,
)

@Serializable
data class InvoicePaymentRequest(
    val value: Double,
    val date: String,
)

// ---------------------------------------------------------------------------
// Transferências entre contas
// ---------------------------------------------------------------------------

@Serializable
data class TransferRequest(
    val fromAccountId: String,
    val toAccountId: String,
    val value: Double,
    val date: String,
    val title: String? = null,
)

@Serializable
data class TransferUpdateRequest(
    val value: Double,
    val date: String,
    val title: String? = null,
)

@Serializable
data class TransferResponseDto(
    val transferId: String = "",
    val fromAccountId: String = "",
    val toAccountId: String = "",
    val value: Double = 0.0,
    val date: String? = null,
    val title: String? = null,
    val status: String = "OK",
    val outTransactionId: String? = null,
    val inTransactionId: String? = null,
)

// ---------------------------------------------------------------------------
// Importação de extrato
// ---------------------------------------------------------------------------

@Serializable
data class StatementImportLineRequest(
    val description: String,
    val amount: Double,
    val income: Boolean,
    val date: String,
    val categoryId: String? = null,
    val sourceTransactionId: String? = null,
)

@Serializable
data class StatementImportRequest(
    val accountId: String,
    val source: String,
    val lines: List<StatementImportLineRequest>,
)

@Serializable
data class StatementImportPreviewDto(
    val lines: List<StatementImportPreviewLineDto> = emptyList(),
    val importable: Int = 0,
    val duplicates: Int = 0,
)

@Serializable
data class StatementImportPreviewLineDto(
    val row: Int = 0,
    val key: String = "",
    val description: String = "",
    val amount: Double = 0.0,
    val income: Boolean = false,
    val date: String? = null,
    val duplicate: Boolean = false,
)

@Serializable
data class StatementImportResultDto(
    val imported: Int = 0,
    val duplicates: Int = 0,
)

@Serializable
data class ReviewImportedTransactionRequest(
    val approved: Boolean,
    val categoryId: String? = null,
)

@Serializable
data class TransactionImportAuditDto(
    val id: String = "",
    val transactionId: String = "",
    val event: String = "",
    val createdAt: String? = null,
)

// ---------------------------------------------------------------------------
// Assinaturas (/payments)
// ---------------------------------------------------------------------------

@Serializable
data class SubscriptionPlanPriceDto(
    val priceCents: Long = 0,
    val currency: String = "BRL",
)

@Serializable
data class SubscriptionPlanDto(
    val code: String = "",
    val name: String = "",
    val description: String = "",
    val trialDays: Int = 0,
    val entitledApps: List<String> = emptyList(),
    val prices: Map<String, SubscriptionPlanPriceDto> = emptyMap(),
)

@Serializable
data class SubscriptionSummaryDto(
    val planCode: String = "",
    val planName: String = "",
    val cycle: String? = null,
    val status: String = "PENDING",
    val currentPeriodStart: String? = null,
    val currentPeriodEnd: String? = null,
    val graceUntil: String? = null,
    val cancelAtPeriodEnd: Boolean = false,
    val trialEnd: String? = null,
)

@Serializable
data class AppEntitlementDto(
    val plan: String = "FREE",
    val features: Map<String, Boolean?> = emptyMap(),
    val limits: Map<String, Int?> = emptyMap(),
)

@Serializable
data class SubscriptionMeDto(
    val userId: String = "",
    val admin: Boolean = false,
    val subscription: SubscriptionSummaryDto? = null,
    val apps: Map<String, AppEntitlementDto> = emptyMap(),
)
