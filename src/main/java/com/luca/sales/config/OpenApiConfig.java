package com.luca.sales.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI Configuration for Sales Order API
 * Configures Swagger/OpenAPI documentation for the REST endpoints
 * This provides API documentation similar to SAP Gateway Service Documentation
 */
@Configuration
public class OpenApiConfig {

    /**
     * Configures the main OpenAPI documentation
     * 
     * @return OpenAPI configuration with project metadata
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .components(new Components())
                .info(new Info()
                        .title("SAP RAP Sales Order Proxy API")
                        .description("RESTful ABAP Programming (RAP) equivalent implementation in Java Spring Boot. " +
                                "This API demonstrates SAP S/4HANA Cloud concepts including CDS Views, " +
                                "Behavior Definitions, and Clean Core principles using modern Java stack.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Luca Sales Order Team")
                                .email("luca@example.com")
                                .url("https://github.com/luca/sales-order-rap-proxy"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8080")
                                .description("Local Development Server"),
                        new Server()
                                .url("https://api.sales-order.example.com")
                                .description("Production Server")
                ))
                .tags(List.of(
                        createTag("Sales Orders", "Sales Order management operations"),
                        createTag("Validations", "Business validation operations"),
                        createTag("Actions", "Business action operations"),
                        createTag("Business Operations", "Credit and business operations"),
                        createTag("Health Check", "Application health and monitoring")
                ));
    }

    /**
     * Configures API documentation for Sales Order endpoints
     * 
     * @return GroupedOpenApi for sales order operations
     */
    @Bean
    public GroupedOpenApi salesOrderApi() {
        return GroupedOpenApi.builder()
                .group("sales-orders")
                .pathsToMatch("/api/v1/sales-orders/**")
                .build();
    }

    /**
     * Configures API documentation for Health Check endpoints
     * 
     * @return GroupedOpenApi for health check operations
     */
    @Bean
    public GroupedOpenApi healthCheckApi() {
        return GroupedOpenApi.builder()
                .group("health-check")
                .pathsToMatch("/api/v1/sales-orders/actuator/**")
                .build();
    }

    /**
     * Helper method to create API tags
     * 
     * @param name tag name
     * @param description tag description
     * @return Tag object
     */
    private Tag createTag(String name, String description) {
        Tag tag = new Tag();
        tag.setName(name);
        tag.setDescription(description);
        return tag;
    }
}
