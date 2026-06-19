package com.wallet.feature.wallet

import com.wallet.common.exception.ClientFailureException
import com.wallet.common.extension.errorWithContext
import com.wallet.common.extension.logger
import com.wallet.wallet.model.Money
import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.WalletId
import com.wallet.wallet.port.TransactionRepository
import com.wallet.wallet.port.WalletRepository
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class GetBalanceUseCase(
    private val walletRepository: WalletRepository,
) {
    private val logger = logger()

    suspend fun execute(walletId: UUID): WalletQueryResult =
        runCatching {
            val wallet =
                walletRepository.findById(WalletId(walletId))
                    ?: throw ClientFailureException.notFound("Wallet")
            BalanceView(
                walletId = wallet.id.value,
                balance = wallet.balance,
                version = wallet.version,
            )
        }.fold(
            onSuccess = { WalletQueryResult.Success(it) },
            onFailure = { ex ->
                logger.errorWithContext("[WALLET] get balance failed", ex)
                ex.toWalletQueryResult()
            },
        )
}

@Service
class GetStatementUseCase(
    private val walletRepository: WalletRepository,
    private val transactionRepository: TransactionRepository,
) {
    private val logger = logger()

    suspend fun execute(walletId: UUID): WalletQueryResult =
        runCatching {
            val id = WalletId(walletId)
            walletRepository.findById(id) ?: throw ClientFailureException.notFound("Wallet")
            val transactions = transactionRepository.findByWalletId(id)
            StatementView(walletId = walletId, transactions = transactions)
        }.fold(
            onSuccess = { WalletQueryResult.Success(it) },
            onFailure = { ex ->
                logger.errorWithContext("[WALLET] get statement failed", ex)
                ex.toWalletQueryResult()
            },
        )
}

data class BalanceView(
    val walletId: UUID,
    val balance: Money,
    val version: Long,
)

data class StatementView(
    val walletId: UUID,
    val transactions: List<Transaction>,
)
