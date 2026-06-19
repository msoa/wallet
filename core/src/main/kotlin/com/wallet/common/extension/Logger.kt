package com.wallet.common.extension

import org.slf4j.Logger
import org.slf4j.LoggerFactory

val SENSITIVE_LOG_KEYS =
    setOf(
        "accountId",
        "account_id",
        "externalReference",
        "external_reference",
        "token",
        "authorization",
        "cpf",
        "email",
    )

inline fun <reified T> T.logger(): Logger = LoggerFactory.getLogger(T::class.java)

fun Logger.infoWithContext(message: String) {
    info(sanitize(message))
}

fun Logger.warnWithContext(message: String) {
    warn(sanitize(message))
}

fun Logger.errorWithContext(
    message: String,
    throwable: Throwable? = null,
) {
    if (throwable != null) {
        error(sanitize(message), throwable)
    } else {
        error(sanitize(message))
    }
}

fun Logger.logFailure(
    prefix: String,
    failure: com.wallet.common.exception.WalletFailureException,
) {
    val logMessage = "$prefix ${failure.internalReason}"
    if (failure.statusCode >= 500) {
        errorWithContext(logMessage, failure)
    } else {
        warnWithContext(logMessage)
    }
}

private fun sanitize(message: String): String =
    SENSITIVE_LOG_KEYS.fold(message) { acc, key ->
        acc.replace(Regex("""("$key"\s*:\s*")[^"]*(")"""), "$1***$2")
            .replace(Regex("""($key=)[^\s,}]+"""), "$1***")
    }
