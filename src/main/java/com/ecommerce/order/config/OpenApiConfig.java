package com.ecommerce.order.config;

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
    public OpenAPI orderProcessingOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-Commerce Order Processing API")
                        .version("v1.0.0")
                        .description("""
                                Backend API for processing e-commerce orders.
                                
                                **Order Status Lifecycle:**
                                
                                PENDING → PROCESSING → SHIPPED → DELIVERED
                                PENDING → CANCELLED  (only from PENDING)
                          
                                **Scheduler:** PENDING orders are automatically promoted
                                to PROCESSING every 5 minutes via a background job.
                                """)
                        .contact(new Contact()
                                .name("Order Processing Team")
                                .email("orders@ecommerce.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development")
                ));
    }
}
