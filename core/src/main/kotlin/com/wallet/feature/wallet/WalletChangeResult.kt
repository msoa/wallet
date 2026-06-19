package com.wallet.feature.wallet

import com.wallet.common.exception.ClientFailureException
import com.wallet.common.exception.ServerFailureException
import com.wallet.common.exception.WalletFailureException
import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.Wallet

sealed interface WalletChangeResult {
    data class Success(
        val wallet: Wallet,
        val transaction: Transaction? = null,
    ) : WalletChangeResult

    data class ClientFailure(
        val failure: ClientFailureException,
    ) : WalletChangeResult

    data class Error(
        val failure: ServerFailureException,
    ) : WalletChangeResult
}

sealed interface WalletQueryResult {
    data class Success<T>(
        val data: T,
    ) : WalletQueryResult

    data class ClientFailure(
        val failure: ClientFailureException,
    ) : WalletQueryResult

    data class Error(
        val failure: ServerFailureException,
    ) : WalletQueryResult
}

fun Throwable.toWalletChangeResult(): WalletChangeResult =
    when (this) {
        is ClientFailureException -> WalletChangeResult.ClientFailure(this)
        is WalletFailureException -> WalletChangeResult.Error(
            ServerFailureException(message ?: "Unexpected failure", statusCode = statusCode, cause = this),
        )
        else -> WalletChangeResult.Error(ServerFailureException(message ?: "Unexpected failure", cause = this))
    }

fun Throwable.toWalletQueryResult(): WalletQueryResult =
    when (this) {
        is ClientFailureException -> WalletQueryResult.ClientFailure(this)
        is WalletFailureException -> WalletQueryResult.Error(
            ServerFailureException(message ?: "Unexpected failure", statusCode = statusCode, cause = this),
        )
        else -> WalletQueryResult.Error(ServerFailureException(message ?: "Unexpected failure", cause = this))
    }
