package com.wallet.wallet.validation

import com.wallet.wallet.dto.CreateWalletRequest
import com.wallet.wallet.dto.CreditWalletRequest
import com.wallet.wallet.dto.DebitWalletRequest
import jakarta.validation.ConstraintViolation
import jakarta.validation.Validation
import jakarta.validation.Validator
import org.springframework.stereotype.Component

interface RequestValidator<T> {
    fun validate(request: T): ValidationResult
}

sealed interface ValidationResult {
    data object Pass : ValidationResult

    data class Fail(val errors: List<String>) : ValidationResult
}

@Component
class CreateWalletRequestValidator : RequestValidator<CreateWalletRequest> {
    override fun validate(request: CreateWalletRequest): ValidationResult = validateWithJakarta(request)
}

@Component
class CreditWalletRequestValidator : RequestValidator<CreditWalletRequest> {
    override fun validate(request: CreditWalletRequest): ValidationResult = validateWithJakarta(request)
}

@Component
class DebitWalletRequestValidator : RequestValidator<DebitWalletRequest> {
    override fun validate(request: DebitWalletRequest): ValidationResult = validateWithJakarta(request)
}

private fun <T> validateWithJakarta(request: T): ValidationResult {
    val validator: Validator = Validation.buildDefaultValidatorFactory().validator
    val violations: Set<ConstraintViolation<T>> = validator.validate(request)
    if (violations.isEmpty()) return ValidationResult.Pass
    return ValidationResult.Fail(violations.map { "${it.propertyPath}: ${it.message}" })
}
