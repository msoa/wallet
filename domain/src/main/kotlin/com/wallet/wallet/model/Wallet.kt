package com.wallet.wallet.model

import com.wallet.wallet.event.WalletCreated
import com.wallet.wallet.event.WalletCredited
import com.wallet.wallet.event.WalletDebited
import com.wallet.wallet.event.WalletDomainEvent
import com.wallet.wallet.exception.InsufficientBalanceException
import com.wallet.wallet.exception.InvalidTransactionAmountException
import java.time.Instant
import java.util.Currency

data class WalletCreationResult(
    val wallet: Wallet,
    val event: WalletCreated,
)

data class WalletMutationResult(
    val wallet: Wallet,
    val transaction: Transaction,
    val event: WalletDomainEvent,
)

data class Wallet(
    val id: WalletId,
    val accountId: AccountId,
    val balance: Money,
    val transactions: List<Transaction> = emptyList(),
    val version: Long = 0,
    val createdAt: Instant,
) {
    fun credit(
        transactionId: TransactionId,
        amount: Money,
        occurredAt: Instant,
        externalReference: ExternalReference? = null,
    ): WalletMutationResult {
        validateOperationAmount(amount)
        val newBalance = balance + amount

        return applyMutation(
            transactionId = transactionId,
            type = TransactionType.CREDIT,
            amount = amount,
            newBalance = newBalance,
            occurredAt = occurredAt,
            externalReference = externalReference,
            event =
                WalletCredited(
                    walletId = id,
                    transactionId = transactionId,
                    amount = amount,
                    balanceAfter = newBalance,
                    occurredAt = occurredAt,
                ),
        )
    }

    fun debit(
        transactionId: TransactionId,
        amount: Money,
        occurredAt: Instant,
        externalReference: ExternalReference? = null,
    ): WalletMutationResult {
        validateOperationAmount(amount)
        requireSufficientBalance(amount)

        val newBalance = balance - amount

        return applyMutation(
            transactionId = transactionId,
            type = TransactionType.DEBIT,
            amount = amount,
            newBalance = newBalance,
            occurredAt = occurredAt,
            externalReference = externalReference,
            event =
                WalletDebited(
                    walletId = id,
                    transactionId = transactionId,
                    amount = amount,
                    balanceAfter = newBalance,
                    occurredAt = occurredAt,
                ),
        )
    }

    private fun validateOperationAmount(amount: Money) {
        if (!amount.isPositive()) {
            throw InvalidTransactionAmountException()
        }
        require(balance.hasSameCurrencyAs(amount)) {
            "Currency mismatch: wallet is ${balance.currency}, operation is ${amount.currency}"
        }
    }

    private fun requireSufficientBalance(amount: Money) {
        if (!balance.isGreaterThanOrEqualTo(amount)) {
            throw InsufficientBalanceException()
        }
    }

    private fun applyMutation(
        transactionId: TransactionId,
        type: TransactionType,
        amount: Money,
        newBalance: Money,
        occurredAt: Instant,
        externalReference: ExternalReference?,
        event: WalletDomainEvent,
    ): WalletMutationResult {
        val transaction =
            Transaction(
                id = transactionId,
                walletId = id,
                type = type,
                amount = amount,
                balanceAfter = newBalance,
                occurredAt = occurredAt,
                externalReference = externalReference,
            )

        val updatedWallet =
            copy(
                balance = newBalance,
                transactions = transactions + transaction,
                version = version + 1,
            )

        return WalletMutationResult(updatedWallet, transaction, event)
    }

    companion object {
        fun create(
            id: WalletId,
            accountId: AccountId,
            currency: Currency,
            occurredAt: Instant,
        ): WalletCreationResult {
            val initialBalance = Money.zero(currency)
            val wallet =
                Wallet(
                    id = id,
                    accountId = accountId,
                    balance = initialBalance,
                    transactions = emptyList(),
                    version = 0,
                    createdAt = occurredAt,
                )
            val event =
                WalletCreated(
                    walletId = id,
                    accountId = accountId,
                    initialBalance = initialBalance,
                    occurredAt = occurredAt,
                )
            return WalletCreationResult(wallet, event)
        }
    }
}
