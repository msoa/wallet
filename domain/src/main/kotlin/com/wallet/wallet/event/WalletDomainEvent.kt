package com.wallet.wallet.event

import com.wallet.wallet.model.AccountId
import com.wallet.wallet.model.Money
import com.wallet.wallet.model.TransactionId
import com.wallet.wallet.model.WalletId
import java.time.Instant

sealed interface WalletDomainEvent {
    val occurredAt: Instant
}

data class WalletCreated(
    val walletId: WalletId,
    val accountId: AccountId,
    val initialBalance: Money,
    override val occurredAt: Instant,
) : WalletDomainEvent

data class WalletCredited(
    val walletId: WalletId,
    val transactionId: TransactionId,
    val amount: Money,
    val balanceAfter: Money,
    override val occurredAt: Instant,
) : WalletDomainEvent

data class WalletDebited(
    val walletId: WalletId,
    val transactionId: TransactionId,
    val amount: Money,
    val balanceAfter: Money,
    override val occurredAt: Instant,
) : WalletDomainEvent
