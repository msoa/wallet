package com.wallet

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication(scanBasePackages = ["com.wallet"])
class WalletReadApplication

fun main(args: Array<String>) {
    runApplication<WalletReadApplication>(*args)
}
