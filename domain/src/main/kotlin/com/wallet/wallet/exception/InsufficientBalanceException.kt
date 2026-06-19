package com.wallet.wallet.exception

class InsufficientBalanceException(
    message: String = "Insufficient balance for debit operation",
) : WalletDomainException(message)
