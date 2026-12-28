package com.ehs.finances.domain

/** CPF pt-BR: normalização, máscara e validação dos dígitos verificadores. */
object Cpf {
    fun digits(value: String): String = value.filter { it.isDigit() }

    /** Apenas os dígitos, limitados ao tamanho de um CPF. */
    fun normalize(value: String): String = digits(value).take(11)

    fun format(value: String): String {
        val d = normalize(value)
        return buildString {
            for (i in d.indices) {
                if (i == 3 || i == 6) append('.')
                if (i == 9) append('-')
                append(d[i])
            }
        }
    }

    /** Mascara para exibição fora do admin: xxx.xxx.000-00. */
    fun mask(value: String): String {
        val d = normalize(value)
        if (d.length != 11) return "—"
        return "xxx.xxx.${d.substring(6, 9)}-${d.substring(9, 11)}"
    }

    fun isValid(value: String): Boolean {
        val d = digits(value)
        if (d.length != 11 || d.all { it == d[0] }) return false
        val first = checkDigit(d, 9)
        val second = checkDigit(d, 10)
        return d[9].digitToInt() == first && d[10].digitToInt() == second
    }

    private fun checkDigit(digits: String, length: Int): Int {
        var sum = 0
        for (i in 0 until length) {
            sum += digits[i].digitToInt() * (length + 1 - i)
        }
        val rest = sum % 11
        return if (rest < 2) 0 else 11 - rest
    }
}
