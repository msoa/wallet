package com.wallet.common.repository.wallet

import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface WalletEntityRepository : CoroutineCrudRepository<WalletEntity, UUID> {
    suspend fun findByAccountId(accountId: UUID): WalletEntity?
}

@Repository
interface TransactionEntityRepository : CoroutineCrudRepository<TransactionEntity, UUID> {
    suspend fun findByWalletIdOrderByOccurredAtAsc(walletId: UUID): List<TransactionEntity>

    @org.springframework.data.r2dbc.repository.Modifying
    @org.springframework.data.r2dbc.repository.Query(
        """
        INSERT INTO transactions (id, wallet_id, type, amount, currency, balance_after, occurred_at, external_reference)
        VALUES (:#{#entity.id}, :#{#entity.walletId}, :#{#entity.type}, :#{#entity.amount},
                :#{#entity.currency}, :#{#entity.balanceAfter}, :#{#entity.occurredAt}, :#{#entity.externalReference})
        """,
    )
    suspend fun insert(entity: TransactionEntity)
}
