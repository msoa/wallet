package com.wallet.common.exception

open class WalletFailureException(
    message: String,
    val statusCode: Int,
    val internalReason: String = message,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

class ClientFailureException(
    message: String,
    statusCode: Int = 400,
    internalReason: String = message,
    cause: Throwable? = null,
) : WalletFailureException(message, statusCode, internalReason, cause) {
    companion object {
        fun notFound(resource: String): ClientFailureException =
            ClientFailureException("$resource not found", statusCode = 404)

        fun conflict(message: String): ClientFailureException =
            ClientFailureException(message, statusCode = 409)

        fun unprocessable(message: String): ClientFailureException =
            ClientFailureException(message, statusCode = 422)
    }
}

open class ServerFailureException(
    message: String,
    statusCode: Int = 500,
    internalReason: String = message,
    cause: Throwable? = null,
) : WalletFailureException(message, statusCode, internalReason, cause)

class OptimisticLockConflictException(
    cause: Throwable? = null,
) : ServerFailureException(
    message = "Concurrent modification detected — retry the operation",
    statusCode = 409,
    internalReason = "Optimistic lock conflict",
    cause = cause,
)
