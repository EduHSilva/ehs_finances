package com.ehs.finances.domain

/** Regras de validação do login/cadastro compartilhadas pelo ViewModel e pelos testes. */
object AuthValidation {
    const val MIN_PASSWORD_LENGTH = 8
    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun isValidEmail(value: String): Boolean = EMAIL_REGEX.matches(value.trim())

    /** O login aceita e-mail válido ou CPF válido (com ou sem máscara). */
    fun isValidLoginIdentifier(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        return if (trimmed.contains('@')) isValidEmail(trimmed) else Cpf.isValid(trimmed)
    }

    /** Retorna a chave de texto do erro, ou null quando o identificador é válido. */
    fun loginIdentifierError(value: String): String? = when {
        value.isBlank() -> "loginIdentifierRequired"
        !isValidLoginIdentifier(value) -> "loginIdentifierInvalid"
        else -> null
    }

    fun emailError(value: String): String? = when {
        value.isBlank() -> "emailRequired"
        !isValidEmail(value) -> "emailInvalid"
        else -> null
    }

    fun usernameError(value: String): String? = when {
        value.isBlank() -> "usernameRequired"
        value.trim().length < 2 -> "usernameTooShort"
        else -> null
    }

    fun cpfError(value: String): String? = when {
        value.isBlank() -> "cpfRequired"
        !Cpf.isValid(value) -> "cpfInvalid"
        else -> null
    }

    fun passwordError(value: String): String? = when {
        value.isEmpty() -> "passwordRequired"
        value.length < MIN_PASSWORD_LENGTH -> "passwordTooShort"
        else -> null
    }
}
