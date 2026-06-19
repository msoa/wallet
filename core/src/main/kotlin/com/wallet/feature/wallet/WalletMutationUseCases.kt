package com.wallet.feature.wallet

import com.wallet.common.exception.ClientFailureException
import com.wallet.common.extension.errorWithContext
import com.wallet.common.extension.logger
import com.wallet.wallet.exception.WalletAlreadyExistsException
import com.wallet.wallet.exception.WalletDomainException
import com.wallet.wallet.model.AccountId
import com.wallet.wallet.model.ExternalReference
import com.wallet.wallet.model.TransactionId
import com.wallet.wallet.model.Wallet
import com.wallet.wallet.model.WalletId
import com.wallet.wallet.port.WalletRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.Instant
import java.util.Currency
import java.util.UUID

@Service
class CreateWalletUseCase(
    private val walletRepository: WalletRepository,
) {
    private val logger = logger()

    suspend fun execute(command: CreateWalletCommand): WalletChangeResult =
        runCatching {
            val accountId = AccountId(command.accountId)
            if (walletRepository.findByAccountId(accountId) != null) {
                throw WalletAlreadyExistsException(accountId)
            }
            val result =
                Wallet.create(
                    id = WalletId(UUID.randomUUID()),
                    accountId = accountId,
                    currency = Currency.getInstance(command.currency),
                    occurredAt = Instant.now(),
                )
            walletRepository.save(result.wallet)
        }.fold(
            onSuccess = { WalletChangeResult.Success(it) },
            onFailure = { mapFailure(it) },
        )

    private fun mapFailure(ex: Throwable): WalletChangeResult =
        when (ex) {
            is WalletAlreadyExistsException ->
                WalletChangeResult.ClientFailure(ClientFailureException.conflict(ex.message ?: "Wallet already exists"))
            is WalletDomainException ->
                WalletChangeResult.ClientFailure(ClientFailureException.unprocessable(ex.message ?: "Domain rule violated"))
            else -> {
                logger.errorWithContext("[WALLET] create wallet failed", ex)
                ex.toWalletChangeResult()
            }
        }
}

@Service
class CreditWalletUseCase(
    private val walletRepository: WalletRepository,
) {
    suspend fun execute(command: CreditWalletCommand): WalletChangeResult =
        OptimisticRetryExecutor.execute {
            val wallet =
                walletRepository.findById(WalletId(command.walletId))
                    ?: throw ClientFailureException.notFound("Wallet")
            val mutation =
                wallet.credit(
                    transactionId = TransactionId(UUID.randomUUID()),
                    amount = command.toMoney(),
                    occurredAt = Instant.now(),
                    externalReference = command.externalReference?.let { ExternalReference(it) },
                )
            val saved = walletRepository.save(mutation.wallet)
            WalletChangeResult.Success(saved, mutation.transaction)
        }
}

@Service
class DebitWalletUseCase(
    private val walletRepository: WalletRepository,
) {
    suspend fun execute(command: DebitWalletCommand): WalletChangeResult =
        OptimisticRetryExecutor.execute {
            val wallet =
                walletRepository.findById(WalletId(command.walletId))
                    ?: throw ClientFailureException.notFound("Wallet")
            val mutation =
                wallet.debit(
                    transactionId = TransactionId(UUID.randomUUID()),
                    amount = command.toMoney(),
                    occurredAt = Instant.now(),
                    externalReference = command.externalReference?.let { ExternalReference(it) },
                )
            val saved = walletRepository.save(mutation.wallet)
            WalletChangeResult.Success(saved, mutation.transaction)
        }
}

data class CreateWalletCommand(
    val accountId: UUID,
    val currency: String,
)

data class CreditWalletCommand(
    val walletId: UUID,
    val amount: BigDecimal,
    val currency: String,
    val externalReference: String? = null,
) {
    fun toMoney() = com.wallet.wallet.model.Money(amount, Currency.getInstance(currency))
}

data class DebitWalletCommand(
    val walletId: UUID,
    val amount: BigDecimal,
    val currency: String,
    val externalReference: String? = null,
) {
    fun toMoney() = com.wallet.wallet.model.Money(amount, Currency.getInstance(currency))
}
