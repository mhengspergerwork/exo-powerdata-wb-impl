package org.szi.powerfc.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Power Forecast API")
                        .version("1.0.0")
                        .description("API for managing power forecast data ingestion and retrieval")
                        .contact(new Contact()
                                .name("Market Data Team")
                                .email("support@szi.org")));
    }
}