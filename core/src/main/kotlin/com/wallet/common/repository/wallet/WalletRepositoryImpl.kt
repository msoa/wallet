package com.wallet.common.repository.wallet

import com.wallet.common.exception.OptimisticLockConflictException
import com.wallet.common.extension.infoWithContext
import com.wallet.common.extension.logger
import com.wallet.wallet.model.AccountId
import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.Wallet
import com.wallet.wallet.model.WalletId
import com.wallet.wallet.port.WalletRepository
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.stereotype.Repository
import org.springframework.transaction.reactive.TransactionalOperator
import org.springframework.transaction.reactive.executeAndAwait

@Repository
class WalletRepositoryImpl(
    private val walletEntityRepository: WalletEntityRepository,
    private val transactionEntityRepository: TransactionEntityRepository,
    private val transactionalOperator: TransactionalOperator,
) : WalletRepository {
    private val logger = logger()

    override suspend fun findById(id: WalletId): Wallet? {
        val entity = walletEntityRepository.findById(id.value) ?: return null
        val transactions = transactionEntityRepository.findByWalletIdOrderByOccurredAtAsc(id.value)
        return WalletMapper.toDomain(entity, transactions)
    }

    override suspend fun findByAccountId(accountId: AccountId): Wallet? {
        val entity = walletEntityRepository.findByAccountId(accountId.value) ?: return null
        val transactions = transactionEntityRepository.findByWalletIdOrderByOccurredAtAsc(entity.id)
        return WalletMapper.toDomain(entity, transactions)
    }

    override suspend fun save(wallet: Wallet): Wallet =
        transactionalOperator.executeAndAwait {
            logger.infoWithContext("[WALLET-DB] save wallet id=${wallet.id.value} version=${wallet.version}")
            val existing = walletEntityRepository.findById(wallet.id.value)
            val entity = WalletMapper.toWalletEntity(wallet)

            try {
                if (existing == null) {
                    walletEntityRepository.save(entity)
                    wallet.transactions.forEach { appendTransaction(it) }
                } else {
                    val expectedVersion = wallet.version - 1
                    walletEntityRepository.save(
                        entity.copy(
                            balanceAmount = wallet.balance.amount,
                            version = expectedVersion,
                        ),
                    )
                    appendNewTransactions(wallet)
                }
            } catch (ex: OptimisticLockingFailureException) {
                throw OptimisticLockConflictException(ex)
            }

            findById(wallet.id) ?: wallet
        }

    private suspend fun appendNewTransactions(wallet: Wallet) {
        val existingIds =
            transactionEntityRepository
                .findByWalletIdOrderByOccurredAtAsc(wallet.id.value)
                .map { it.id }
                .toSet()
        wallet.transactions
            .filter { it.id.value !in existingIds }
            .forEach { appendTransaction(it) }
    }

    private suspend fun appendTransaction(transaction: Transaction) {
        transactionEntityRepository.insert(WalletMapper.toTransactionEntity(transaction))
    }
}
