package com.wallet.wallet.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.util.UUID

data class CreateWalletRequest(
    @field:NotNull val accountId: UUID,
    @field:NotBlank val currency: String,
)

data class CreditWalletRequest(
    @field:NotNull @field:Positive val amount: BigDecimal,
    @field:NotBlank val currency: String,
    val externalReference: String? = null,
)

data class DebitWalletRequest(
    @field:NotNull @field:Positive val amount: BigDecimal,
    @field:NotBlank val currency: String,
    val externalReference: String? = null,
)
