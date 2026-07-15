package com.rizki.aibackend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI aiBackendOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Generative AI Backend with Spring Boot")
                        .version("0.0.1")
                        .description("Reusable REST backend for Gemini-powered conversations with persistence."))
                .servers(List.of(new Server()
                        .url("http://localhost:8080")
                        .description("Local development server")));
    }
}
