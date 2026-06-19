package com.wallet.common.repository.wallet

import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.WalletId
import com.wallet.wallet.port.TransactionRepository
import org.springframework.stereotype.Repository

@Repository
class TransactionRepositoryImpl(
    private val transactionEntityRepository: TransactionEntityRepository,
) : TransactionRepository {
    override suspend fun findByWalletId(walletId: WalletId): List<Transaction> =
        transactionEntityRepository
            .findByWalletIdOrderByOccurredAtAsc(walletId.value)
            .map(WalletMapper::toTransactionDomain)

    override suspend fun append(transaction: Transaction) {
        transactionEntityRepository.insert(WalletMapper.toTransactionEntity(transaction))
    }
}
