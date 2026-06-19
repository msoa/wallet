package com.wallet.feature.wallet

import com.wallet.common.exception.ClientFailureException
import com.wallet.common.exception.OptimisticLockConflictException
import com.wallet.common.exception.ServerFailureException
import com.wallet.common.extension.errorWithContext
import com.wallet.common.extension.warnWithContext
import com.wallet.wallet.exception.WalletDomainException
import org.slf4j.LoggerFactory

object OptimisticRetryExecutor {
    private const val MAX_RETRIES = 3
    private val logger = LoggerFactory.getLogger(OptimisticRetryExecutor::class.java)

    suspend fun execute(block: suspend () -> WalletChangeResult): WalletChangeResult {
        repeat(MAX_RETRIES) { attempt ->
            val outcome =
                runCatching { block() }.fold(
                    onSuccess = { ResultOutcome.Success(it) },
                    onFailure = { ex -> mapFailure(ex, attempt) },
                )
            when (outcome) {
                is ResultOutcome.Success -> return outcome.result
                ResultOutcome.Retry -> Unit
            }
        }
        return WalletChangeResult.Error(ServerFailureException("Max optimistic lock retries exceeded"))
    }

    private fun mapFailure(
        ex: Throwable,
        attempt: Int,
    ): ResultOutcome =
        when (ex) {
            is OptimisticLockConflictException -> {
                if (attempt < MAX_RETRIES - 1) {
                    logger.warnWithContext("[WALLET] optimistic lock conflict — retry ${attempt + 1}")
                    ResultOutcome.Retry
                } else {
                    ResultOutcome.Success(
                        WalletChangeResult.ClientFailure(ClientFailureException.conflict(ex.message ?: "Conflict")),
                    )
                }
            }
            is WalletDomainException ->
                ResultOutcome.Success(
                    WalletChangeResult.ClientFailure(ClientFailureException.unprocessable(ex.message ?: "Domain rule violated")),
                )
            is ClientFailureException ->
                ResultOutcome.Success(WalletChangeResult.ClientFailure(ex))
            else -> {
                logger.errorWithContext("[WALLET] mutation failed", ex)
                ResultOutcome.Success(ex.toWalletChangeResult())
            }
        }

    private sealed interface ResultOutcome {
        data class Success(val result: WalletChangeResult) : ResultOutcome

        data object Retry : ResultOutcome
    }
}
