package com.luca.sales;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Main Application Class - SAP RAP Sales Order Proxy
 * 
 * This Spring Boot application demonstrates a RESTful ABAP Programming (RAP) equivalent
 * implemented in Java, showcasing understanding of SAP S/4HANA Cloud concepts.
 * 
 * Architecture follows SAP RAP patterns:
 * - CDS Views -> Projections Layer
 * - Behavior Definitions -> Service Interface Layer  
 * - Behavior Pool -> Service Implementation Layer
 * - Service Binding -> REST API Layer
 * 
 * Clean Core principles are maintained throughout the implementation.
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableTransactionManagement
public class SalesOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(SalesOrderApplication.class, args);
    }
}
