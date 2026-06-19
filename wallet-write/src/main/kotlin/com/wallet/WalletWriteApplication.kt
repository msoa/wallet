package com.wallet

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["com.wallet"])
class WalletWriteApplication

fun main(args: Array<String>) {
    runApplication<WalletWriteApplication>(*args)
}
