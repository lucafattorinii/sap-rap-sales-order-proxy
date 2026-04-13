package com.luca.sales.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Security Configuration for Sales Order API
 * Configures Spring Security for the REST endpoints
 * Provides basic security while maintaining API accessibility
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * Configures security filter chain for the application
     * 
     * @param http HttpSecurity configuration
     * @return SecurityFilterChain with configured security rules
     * @throws Exception if configuration fails
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(authz -> authz
                // Permit all API endpoints for demo purposes
                // In production, this should be properly secured
                .requestMatchers("/api/v1/sales-orders/**").permitAll()
                // Permit actuator endpoints for monitoring
                .requestMatchers("/api/v1/sales-orders/actuator/**").permitAll()
                // Permit OpenAPI documentation endpoints
                .requestMatchers("/v3/api-docs/**").permitAll()
                .requestMatchers("/swagger-ui/**").permitAll()
                .requestMatchers("/swagger-ui.html").permitAll()
                // Permit H2 console for development
                .requestMatchers("/h2-console/**").permitAll()
                // Require authentication for all other requests
                .anyRequest().authenticated()
            )
            // Configure frame options to allow H2 console
            .headers(headers -> headers.frameOptions().sameOrigin());

        return http.build();
    }
}
