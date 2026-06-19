package com.wallet.wallet.exception

import com.wallet.wallet.model.AccountId

class WalletAlreadyExistsException(
    accountId: AccountId,
) : WalletDomainException("Wallet already exists for account ${accountId.value}")
