package com.wallet.config

import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    @Bean
    fun walletOpenApi(): OpenAPI =
        OpenAPI().info(
            Info()
                .title("Wallet Service API")
                .description("Digital wallet — credit, debit and balance queries")
                .version("1.0.0"),
        )
}
