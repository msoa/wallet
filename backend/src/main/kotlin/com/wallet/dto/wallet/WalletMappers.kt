package com.wallet.dto.wallet

import com.wallet.feature.wallet.BalanceView
import com.wallet.feature.wallet.StatementView
import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.Wallet

fun Wallet.toResponse(): WalletResponse =
    WalletResponse(
        walletId = id.value,
        accountId = accountId.value,
        balance = balance.amount,
        currency = balance.currency.currencyCode,
        version = version,
    )

fun BalanceView.toResponse(): BalanceResponse =
    BalanceResponse(
        walletId = walletId,
        balance = balance.amount,
        currency = balance.currency.currencyCode,
        version = version,
    )

fun StatementView.toResponse(): StatementResponse =
    StatementResponse(
        walletId = walletId,
        transactions = transactions.map { it.toResponse() },
    )

fun Transaction.toResponse(): TransactionResponse =
    TransactionResponse(
        transactionId = id.value,
        type = type,
        amount = amount.amount,
        currency = amount.currency.currencyCode,
        balanceAfter = balanceAfter.amount,
        occurredAt = occurredAt,
    )
