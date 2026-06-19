package com.wallet.config

import com.wallet.common.exception.ClientFailureException
import com.wallet.common.exception.WalletFailureException
import com.wallet.common.extension.logFailure
import com.wallet.common.extension.logger
import com.wallet.dto.wallet.ApiErrorResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class WalletWebExceptionHandler {
    private val logger = logger()

    @ExceptionHandler(ClientFailureException::class)
    fun handleClient(ex: ClientFailureException): ResponseEntity<ApiErrorResponse> {
        logger.logFailure("[WALLET] unhandled client failure", ex)
        return ResponseEntity
            .status(ex.statusCode)
            .body(ApiErrorResponse(ex.statusCode, ex.message ?: "Client error"))
    }

    @ExceptionHandler(WalletFailureException::class)
    fun handleWallet(ex: WalletFailureException): ResponseEntity<ApiErrorResponse> {
        logger.logFailure("[WALLET] unhandled wallet failure", ex)
        return ResponseEntity
            .status(ex.statusCode)
            .body(ApiErrorResponse(ex.statusCode, "Internal server error"))
    }
}
