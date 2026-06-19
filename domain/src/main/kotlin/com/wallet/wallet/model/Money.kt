package com.wallet.wallet.model

import java.math.BigDecimal
import java.util.Currency

data class Money(
    val amount: BigDecimal,
    val currency: Currency,
) {
    init {
        require(amount >= BigDecimal.ZERO) { "Amount must be non-negative" }
    }

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return copy(amount = amount + other.amount)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return copy(amount = amount - other.amount)
    }

    fun isPositive(): Boolean = amount > BigDecimal.ZERO

    fun hasSameCurrencyAs(other: Money): Boolean = currency == other.currency

    fun isGreaterThanOrEqualTo(other: Money): Boolean {
        requireSameCurrency(other)
        return amount >= other.amount
    }

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) { "Currency mismatch: $currency vs ${other.currency}" }
    }

    companion object {
        fun zero(currency: Currency): Money = Money(BigDecimal.ZERO, currency)
    }
}
