package com.wallet.wallet.exception

class InvalidTransactionAmountException(
    message: String = "Transaction amount must be positive",
) : WalletDomainException(message)
