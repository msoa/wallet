package com.wallet.common.repository.wallet

import com.wallet.wallet.model.AccountId
import com.wallet.wallet.model.ExternalReference
import com.wallet.wallet.model.Money
import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.TransactionId
import com.wallet.wallet.model.TransactionType
import com.wallet.wallet.model.Wallet
import com.wallet.wallet.model.WalletId
import java.util.Currency

object WalletMapper {
    fun toDomain(
        entity: WalletEntity,
        transactions: List<TransactionEntity>,
    ): Wallet =
        Wallet(
            id = WalletId(entity.id),
            accountId = AccountId(entity.accountId),
            balance = Money(entity.balanceAmount, Currency.getInstance(entity.currency)),
            transactions = transactions.map(::toTransactionDomain),
            version = entity.version,
            createdAt = entity.createdAt,
        )

    fun toWalletEntity(wallet: Wallet): WalletEntity =
        WalletEntity(
            id = wallet.id.value,
            accountId = wallet.accountId.value,
            balanceAmount = wallet.balance.amount,
            currency = wallet.balance.currency.currencyCode,
            version = wallet.version,
            createdAt = wallet.createdAt,
        )

    fun toTransactionEntity(transaction: Transaction): TransactionEntity =
        TransactionEntity(
            id = transaction.id.value,
            walletId = transaction.walletId.value,
            type = transaction.type.name,
            amount = transaction.amount.amount,
            currency = transaction.amount.currency.currencyCode,
            balanceAfter = transaction.balanceAfter.amount,
            occurredAt = transaction.occurredAt,
            externalReference = transaction.externalReference?.value,
        )

    fun toTransactionDomain(entity: TransactionEntity): Transaction =
        Transaction(
            id = TransactionId(entity.id),
            walletId = WalletId(entity.walletId),
            type = TransactionType.valueOf(entity.type),
            amount = Money(entity.amount, Currency.getInstance(entity.currency)),
            balanceAfter = Money(entity.balanceAfter, Currency.getInstance(entity.currency)),
            occurredAt = entity.occurredAt,
            externalReference = entity.externalReference?.let { ExternalReference(it) },
        )
}
