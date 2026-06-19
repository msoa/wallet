package com.wallet.wallet.model

@JvmInline
value class ExternalReference(
    val value: String,
) {
    init {
        require(value.isNotBlank()) { "External reference must not be blank" }
    }
}
