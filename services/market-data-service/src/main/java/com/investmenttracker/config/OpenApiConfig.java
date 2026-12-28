package com.investmenttracker.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI marketDataServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info().title("Investment Tracker - Market-data-service")
                        .description("Provides actual prices from external market data providers with automatic provider fallback")
                        .version("1.0.0"));
    }
}

