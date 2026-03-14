package com.ecommerce.order;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@Slf4j
public class OrderProcessingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderProcessingApplication.class, args);
        log.info("=================================================");
        log.info("  E-Commerce Order Processing System started!");
        log.info("  Swagger UI  : http://localhost:8080/swagger-ui.html");
        log.info("  H2 Console  : http://localhost:8080/h2-console");
        log.info("  API Base URL: http://localhost:8080/api/v1/orders/getall");
        log.info("=================================================");
    }
}
