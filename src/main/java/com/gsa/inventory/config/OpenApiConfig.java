package com.gsa.inventory.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI seatLockApi() {

        return new OpenAPI()

                .info(new Info()
                        .title("Seat Lock Inventory Service API")
                        .version("v1.0.0")
                        .description("""
                                This service manages temporary seat reservations 
                                for movie show bookings using Redis.
                                
                                Features:
                                • Atomic multi-seat locking
                                • TTL based automatic expiry
                                • Ownership-safe release
                                • Reservation validation before payment
                                
                                Designed for high concurrency booking systems.
                                """)
                        .contact(new Contact()
                                .name("Platform Engineering Team")
                                .email("platform-support@gsa.com")
                                .url("https://gsa.com"))
                        .license(new License()
                                .name("Internal Platform License")
                                .url("https://gsa.com/license"))
                )

                .servers(List.of(
                        new Server()
                                .url("http://localhost:8084")
                                .description("Local Development"),

                        new Server()
                                .url("https://api-dev.gsa.com/inventory-lock")
                                .description("Development Environment"),

                        new Server()
                                .url("https://api.gsa.com/inventory-lock")
                                .description("Production Environment")
                ))

                .externalDocs(new ExternalDocumentation()
                        .description("Seat Lock Service Architecture Docs")
                        .url("https://gsa.com/docs/inventory-lock"));
    }
}
