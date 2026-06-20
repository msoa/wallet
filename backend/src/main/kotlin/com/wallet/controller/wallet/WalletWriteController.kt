package com.wallet.controller.wallet

import com.wallet.common.extension.infoWithContext
import com.wallet.common.extension.logFailure
import com.wallet.common.extension.logger
import com.wallet.dto.wallet.ApiErrorResponse
import com.wallet.dto.wallet.toResponse
import com.wallet.feature.wallet.CreateWalletCommand
import com.wallet.feature.wallet.CreateWalletUseCase
import com.wallet.feature.wallet.CreditWalletCommand
import com.wallet.feature.wallet.CreditWalletUseCase
import com.wallet.feature.wallet.DebitWalletCommand
import com.wallet.feature.wallet.DebitWalletUseCase
import com.wallet.feature.wallet.WalletChangeResult
import com.wallet.wallet.dto.CreateWalletRequest
import com.wallet.wallet.dto.CreditWalletRequest
import com.wallet.wallet.dto.DebitWalletRequest
import com.wallet.wallet.validation.CreateWalletRequestValidator
import com.wallet.wallet.validation.CreditWalletRequestValidator
import com.wallet.wallet.validation.DebitWalletRequestValidator
import com.wallet.wallet.validation.ValidationResult
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@Profile("write")
@RequestMapping("/api/v1/wallets")
class WalletWriteController(
    private val createWalletUseCase: CreateWalletUseCase,
    private val creditWalletUseCase: CreditWalletUseCase,
    private val debitWalletUseCase: DebitWalletUseCase,
    private val createValidator: CreateWalletRequestValidator,
    private val creditValidator: CreditWalletRequestValidator,
    private val debitValidator: DebitWalletRequestValidator,
) {
    private val logger = logger()

    @PostMapping
    suspend fun createWallet(
        @RequestBody request: CreateWalletRequest,
    ): ResponseEntity<Any> {
        validate(createValidator.validate(request))?.let { return it }
        logger.infoWithContext("[WALLET] create wallet request received")
        return when (val result = createWalletUseCase.execute(CreateWalletCommand(request.accountId, request.currency))) {
            is WalletChangeResult.Success ->
                ResponseEntity.status(HttpStatus.CREATED).body(result.wallet.toResponse())
            is WalletChangeResult.ClientFailure -> clientFailure(result)
            is WalletChangeResult.Error -> serverFailure(result)
        }
    }

    @PostMapping("/{walletId}/credit")
    suspend fun credit(
        @PathVariable walletId: UUID,
        @RequestBody request: CreditWalletRequest,
    ): ResponseEntity<Any> {
        validate(creditValidator.validate(request))?.let { return it }
        logger.infoWithContext("[WALLET] credit request walletId=$walletId")
        return mutate(
            creditWalletUseCase.execute(
                CreditWalletCommand(
                    walletId = walletId,
                    amount = request.amount,
                    currency = request.currency,
                    externalReference = request.externalReference,
                ),
            ),
        )
    }

    @PostMapping("/{walletId}/debit")
    suspend fun debit(
        @PathVariable walletId: UUID,
        @RequestBody request: DebitWalletRequest,
    ): ResponseEntity<Any> {
        validate(debitValidator.validate(request))?.let { return it }
        logger.infoWithContext("[WALLET] debit request walletId=$walletId")
        return mutate(
            debitWalletUseCase.execute(
                DebitWalletCommand(
                    walletId = walletId,
                    amount = request.amount,
                    currency = request.currency,
                    externalReference = request.externalReference,
                ),
            ),
        )
    }

    private fun mutate(result: WalletChangeResult): ResponseEntity<Any> =
        when (result) {
            is WalletChangeResult.Success ->
                ResponseEntity.ok(
                    mapOf(
                        "wallet" to result.wallet.toResponse(),
                        "transaction" to result.transaction?.let { tx -> tx.toResponse() },
                    ),
                )
            is WalletChangeResult.ClientFailure -> clientFailure(result)
            is WalletChangeResult.Error -> serverFailure(result)
        }

    private fun validate(result: ValidationResult): ResponseEntity<Any>? =
        when (result) {
            ValidationResult.Pass -> null
            is ValidationResult.Fail ->
                ResponseEntity.badRequest().body(
                    ApiErrorResponse(code = 400, message = "Validation failed", errors = result.errors),
                )
        }

    private fun clientFailure(result: WalletChangeResult.ClientFailure): ResponseEntity<Any> {
        logger.logFailure("[WALLET] client failure", result.failure)
        return ResponseEntity
            .status(result.failure.statusCode)
            .body(ApiErrorResponse(result.failure.statusCode, result.failure.message ?: "Client error"))
    }

    private fun serverFailure(result: WalletChangeResult.Error): ResponseEntity<Any> {
        logger.logFailure("[WALLET] server failure", result.failure)
        return ResponseEntity
            .status(result.failure.statusCode)
            .body(ApiErrorResponse(result.failure.statusCode, "Internal server error"))
    }
}
