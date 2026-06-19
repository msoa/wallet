package com.wallet.wallet.port

import com.wallet.wallet.model.Transaction
import com.wallet.wallet.model.WalletId

interface TransactionRepository {
    suspend fun findByWalletId(walletId: WalletId): List<Transaction>

    suspend fun append(transaction: Transaction)
}
