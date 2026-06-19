package com.wallet.common.repository.wallet

import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Table("wallets")
data class WalletEntity(
    @Id val id: UUID,
    @Column("account_id") val accountId: UUID,
    @Column("balance_amount") val balanceAmount: BigDecimal,
    val currency: String,
    @Version val version: Long = 0,
    @Column("created_at") val createdAt: Instant,
)

@Table("transactions")
data class TransactionEntity(
    @Id val id: UUID,
    @Column("wallet_id") val walletId: UUID,
    val type: String,
    @Column("amount") val amount: BigDecimal,
    val currency: String,
    @Column("balance_after") val balanceAfter: BigDecimal,
    @Column("occurred_at") val occurredAt: Instant,
    @Column("external_reference") val externalReference: String? = null,
)
