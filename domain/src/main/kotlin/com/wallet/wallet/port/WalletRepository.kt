package com.wallet.wallet.port

import com.wallet.wallet.model.AccountId
import com.wallet.wallet.model.Wallet
import com.wallet.wallet.model.WalletId

interface WalletRepository {
    suspend fun findById(id: WalletId): Wallet?

    suspend fun findByAccountId(accountId: AccountId): Wallet?

    suspend fun save(wallet: Wallet): Wallet
}
