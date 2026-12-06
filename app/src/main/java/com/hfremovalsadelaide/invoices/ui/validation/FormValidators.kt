package com.hfremovalsadelaide.invoices.ui.validation

import java.math.BigDecimal

object FormValidators {
    private val plainMoney = Regex("[0-9]+(?:\\.[0-9]{1,2})?")
    private val formattedMoney = Regex("\\$?(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.[0-9]{1,2})?")

    fun parseStrictMoney(raw: String, allowFormatting: Boolean = true): BigDecimal? {
        val input = raw.trim()
        val pattern = if (allowFormatting) formattedMoney else plainMoney
        if (!pattern.matches(input)) return null
        return input.removePrefix("$").replace(",", "").toBigDecimalOrNull()
    }
}
