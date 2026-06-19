package com.wallet.dto.wallet

import com.wallet.wallet.model.TransactionType
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class WalletResponse(
    val walletId: UUID,
    val accountId: UUID,
    val balance: BigDecimal,
    val currency: String,
    val version: Long,
)

data class BalanceResponse(
    val walletId: UUID,
    val balance: BigDecimal,
    val currency: String,
    val version: Long,
)

data class TransactionResponse(
    val transactionId: UUID,
    val type: TransactionType,
    val amount: BigDecimal,
    val currency: String,
    val balanceAfter: BigDecimal,
    val occurredAt: Instant,
)

data class StatementResponse(
    val walletId: UUID,
    val transactions: List<TransactionResponse>,
)

data class ApiErrorResponse(
    val code: Int,
    val message: String,
    val errors: List<String> = emptyList(),
)
