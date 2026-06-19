package com.wallet.wallet.model

import java.time.Instant

data class Transaction(
    val id: TransactionId,
    val walletId: WalletId,
    val type: TransactionType,
    val amount: Money,
    val balanceAfter: Money,
    val occurredAt: Instant,
    val externalReference: ExternalReference? = null,
)
