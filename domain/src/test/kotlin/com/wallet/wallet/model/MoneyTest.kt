package com.wallet.wallet.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import java.math.BigDecimal
import java.util.Currency

class MoneyTest :
    DescribeSpec({

        val brl = Currency.getInstance("BRL")

        describe("Money") {
            context("when amount is valid") {
                it("should create money with zero amount") {
                    val money = Money.zero(brl)

                    money.amount shouldBe BigDecimal.ZERO
                    money.currency shouldBe brl
                }

                it("should add amounts with same currency") {
                    val left = Money(BigDecimal("10.00"), brl)
                    val right = Money(BigDecimal("5.50"), brl)

                    (left + right).amount shouldBe BigDecimal("15.50")
                }

                it("should subtract amounts with same currency") {
                    val left = Money(BigDecimal("10.00"), brl)
                    val right = Money(BigDecimal("3.25"), brl)

                    (left - right).amount shouldBe BigDecimal("6.75")
                }
            }

            context("when amount is negative") {
                it("should reject negative amount at construction") {
                    shouldThrow<IllegalArgumentException> {
                        Money(BigDecimal("-1.00"), brl)
                    }
                }
            }

            context("when currencies differ") {
                it("should reject addition across currencies") {
                    val brlMoney = Money(BigDecimal("10.00"), brl)
                    val usdMoney = Money(BigDecimal("10.00"), Currency.getInstance("USD"))

                    shouldThrow<IllegalArgumentException> {
                        brlMoney + usdMoney
                    }
                }
            }
        }
    })
