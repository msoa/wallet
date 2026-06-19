package com.wallet.wallet.model

import com.wallet.wallet.event.WalletCreated
import com.wallet.wallet.event.WalletCredited
import com.wallet.wallet.event.WalletDebited
import com.wallet.wallet.exception.InsufficientBalanceException
import com.wallet.wallet.exception.InvalidTransactionAmountException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID

class WalletTest :
    DescribeSpec({

        val brl = Currency.getInstance("BRL")
        val fixedInstant = Instant.parse("2026-06-18T12:00:00Z")

        fun createWallet(): WalletCreationResult =
            Wallet.create(
                id = WalletId(UUID.fromString("00000000-0000-0000-0000-000000000001")),
                accountId = AccountId(UUID.fromString("00000000-0000-0000-0000-000000000002")),
                currency = brl,
                occurredAt = fixedInstant,
            )

        fun money(amount: String): Money = Money(BigDecimal(amount), brl)

        describe("Wallet creation") {
            it("should create wallet with zero balance") {
                val result = createWallet()

                result.wallet.balance.amount shouldBe BigDecimal.ZERO
                result.wallet.balance.currency shouldBe brl
                result.wallet.version shouldBe 0
                result.wallet.transactions shouldHaveSize 0
                result.event.shouldBeInstanceOf<WalletCreated>()
                result.event.walletId shouldBe result.wallet.id
                result.event.accountId shouldBe result.wallet.accountId
                result.event.initialBalance shouldBe result.wallet.balance
            }
        }

        describe("Wallet credit") {
            context("when amount is positive") {
                it("should increment balance and generate transaction") {
                    val creation = createWallet()
                    val transactionId = TransactionId(UUID.fromString("00000000-0000-0000-0000-000000000003"))
                    val creditAmount = money("150.00")

                    val result =
                        creation.wallet.credit(
                            transactionId = transactionId,
                            amount = creditAmount,
                            occurredAt = fixedInstant,
                        )

                    result.wallet.balance.amount shouldBe BigDecimal("150.00")
                    result.wallet.version shouldBe creation.wallet.version + 1
                    result.wallet.transactions shouldHaveSize 1
                    result.transaction.id shouldBe transactionId
                    result.transaction.type shouldBe TransactionType.CREDIT
                    result.transaction.amount shouldBe creditAmount
                    result.transaction.balanceAfter shouldBe result.wallet.balance
                    result.event.shouldBeInstanceOf<WalletCredited>()
                    creation.wallet.balance.amount shouldBe BigDecimal.ZERO
                    creation.wallet.transactions shouldHaveSize 0
                }
            }

            context("when amount is zero or non-positive") {
                it("should throw InvalidTransactionAmountException for zero amount") {
                    val wallet = createWallet().wallet

                    shouldThrow<InvalidTransactionAmountException> {
                        wallet.credit(
                            transactionId = TransactionId(UUID.randomUUID()),
                            amount = money("0.00"),
                            occurredAt = fixedInstant,
                        )
                    }
                }

                it("should reject negative amount before credit is applied") {
                    val wallet = createWallet().wallet

                    shouldThrow<IllegalArgumentException> {
                        wallet.credit(
                            transactionId = TransactionId(UUID.randomUUID()),
                            amount = Money(BigDecimal("-10.00"), brl),
                            occurredAt = fixedInstant,
                        )
                    }
                }
            }
        }

        describe("Wallet debit") {
            context("when balance is sufficient") {
                it("should decrement balance and generate transaction") {
                    val wallet =
                        createWallet()
                            .wallet
                            .credit(
                                transactionId = TransactionId(UUID.fromString("00000000-0000-0000-0000-000000000010")),
                                amount = money("200.00"),
                                occurredAt = fixedInstant,
                            ).wallet
                    val transactionId = TransactionId(UUID.fromString("00000000-0000-0000-0000-000000000011"))
                    val debitAmount = money("75.00")

                    val result =
                        wallet.debit(
                            transactionId = transactionId,
                            amount = debitAmount,
                            occurredAt = fixedInstant,
                        )

                    result.wallet.balance.amount shouldBe BigDecimal("125.00")
                    result.wallet.version shouldBe wallet.version + 1
                    result.wallet.transactions shouldHaveSize 2
                    result.transaction.id shouldBe transactionId
                    result.transaction.type shouldBe TransactionType.DEBIT
                    result.transaction.amount shouldBe debitAmount
                    result.transaction.balanceAfter shouldBe result.wallet.balance
                    result.event.shouldBeInstanceOf<WalletDebited>()
                    wallet.balance.amount shouldBe BigDecimal("200.00")
                }
            }

            context("when amount exceeds available balance") {
                it("should throw InsufficientBalanceException") {
                    val wallet =
                        createWallet()
                            .wallet
                            .credit(
                                transactionId = TransactionId(UUID.randomUUID()),
                                amount = money("50.00"),
                                occurredAt = fixedInstant,
                            ).wallet

                    shouldThrow<InsufficientBalanceException> {
                        wallet.debit(
                            transactionId = TransactionId(UUID.randomUUID()),
                            amount = money("50.01"),
                            occurredAt = fixedInstant,
                        )
                    }
                }
            }

            context("when amount is zero or non-positive") {
                it("should throw InvalidTransactionAmountException for zero amount") {
                    val wallet =
                        createWallet()
                            .wallet
                            .credit(
                                transactionId = TransactionId(UUID.randomUUID()),
                                amount = money("100.00"),
                                occurredAt = fixedInstant,
                            ).wallet

                    shouldThrow<InvalidTransactionAmountException> {
                        wallet.debit(
                            transactionId = TransactionId(UUID.randomUUID()),
                            amount = money("0.00"),
                            occurredAt = fixedInstant,
                        )
                    }
                }

                it("should reject negative amount before debit is applied") {
                    val wallet =
                        createWallet()
                            .wallet
                            .credit(
                                transactionId = TransactionId(UUID.randomUUID()),
                                amount = money("100.00"),
                                occurredAt = fixedInstant,
                            ).wallet

                    shouldThrow<IllegalArgumentException> {
                        wallet.debit(
                            transactionId = TransactionId(UUID.randomUUID()),
                            amount = Money(BigDecimal("-5.00"), brl),
                            occurredAt = fixedInstant,
                        )
                    }
                }
            }
        }
    })
