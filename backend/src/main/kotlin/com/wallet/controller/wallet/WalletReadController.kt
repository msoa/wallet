package com.wallet.controller.wallet

import com.wallet.common.extension.infoWithContext
import com.wallet.common.extension.logFailure
import com.wallet.common.extension.logger
import com.wallet.dto.wallet.ApiErrorResponse
import com.wallet.dto.wallet.toResponse
import com.wallet.feature.wallet.BalanceView
import com.wallet.feature.wallet.GetBalanceUseCase
import com.wallet.feature.wallet.GetStatementUseCase
import com.wallet.feature.wallet.StatementView
import com.wallet.feature.wallet.WalletQueryResult
import org.springframework.context.annotation.Profile
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Profile("read")
@RequestMapping("/api/v1/wallets")
class WalletReadController(
    private val getBalanceUseCase: GetBalanceUseCase,
    private val getStatementUseCase: GetStatementUseCase,
) {
    private val logger = logger()

    @GetMapping("/{walletId}/balance")
    suspend fun getBalance(
        @PathVariable walletId: UUID,
    ): ResponseEntity<Any> {
        logger.infoWithContext("[WALLET] balance query walletId=$walletId")
        return when (val result = getBalanceUseCase.execute(walletId)) {
            is WalletQueryResult.Success<*> ->
                ResponseEntity.ok((result.data as BalanceView).toResponse())
            is WalletQueryResult.ClientFailure -> {
                logger.logFailure("[WALLET] client failure", result.failure)
                ResponseEntity
                    .status(result.failure.statusCode)
                    .body(ApiErrorResponse(result.failure.statusCode, result.failure.message ?: "Client error"))
            }
            is WalletQueryResult.Error -> {
                logger.logFailure("[WALLET] server failure", result.failure)
                ResponseEntity
                    .status(result.failure.statusCode)
                    .body(ApiErrorResponse(result.failure.statusCode, "Internal server error"))
            }
        }
    }

    @GetMapping("/{walletId}/statement")
    suspend fun getStatement(
        @PathVariable walletId: UUID,
    ): ResponseEntity<Any> {
        logger.infoWithContext("[WALLET] statement query walletId=$walletId")
        return when (val result = getStatementUseCase.execute(walletId)) {
            is WalletQueryResult.Success<*> ->
                ResponseEntity.ok((result.data as StatementView).toResponse())
            is WalletQueryResult.ClientFailure -> {
                logger.logFailure("[WALLET] client failure", result.failure)
                ResponseEntity
                    .status(result.failure.statusCode)
                    .body(ApiErrorResponse(result.failure.statusCode, result.failure.message ?: "Client error"))
            }
            is WalletQueryResult.Error -> {
                logger.logFailure("[WALLET] server failure", result.failure)
                ResponseEntity
                    .status(result.failure.statusCode)
                    .body(ApiErrorResponse(result.failure.statusCode, "Internal server error"))
            }
        }
    }
}
