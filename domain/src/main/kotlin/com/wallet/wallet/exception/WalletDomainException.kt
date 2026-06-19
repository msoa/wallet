package com.wallet.wallet.exception

open class WalletDomainException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
