package com.apigateway.config;

import com.apigateway.filter.JwtAuthFilter;
import com.apigateway.filter.RateLimiterFilter;
import com.apigateway.filter.LoggingFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final RateLimiterFilter rateLimiterFilter;
    private final LoggingFilter loggingFilter;

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()

            // User Service Route
            .route("user-service", r -> r
                .path("/api/v1/users/**")
                .filters(f -> f
                    .filter(loggingFilter)
                    .filter(jwtAuthFilter)
                    .filter(rateLimiterFilter)
                    .addRequestHeader("X-Gateway-Source", "api-gateway")
                    .circuitBreaker(c -> c
                        .setName("user-service-cb")
                        .setFallbackUri("forward:/fallback/user-service")))
                .uri("lb://user-service"))

            // Payment Service Route
            .route("payment-service", r -> r
                .path("/api/v1/payments/**")
                .filters(f -> f
                    .filter(loggingFilter)
                    .filter(jwtAuthFilter)
                    .filter(rateLimiterFilter)
                    .addRequestHeader("X-Gateway-Source", "api-gateway")
                    .circuitBreaker(c -> c
                        .setName("payment-service-cb")
                        .setFallbackUri("forward:/fallback/payment-service")))
                .uri("lb://payment-service"))

            // Product Service Route (public - no JWT required)
            .route("product-service", r -> r
                .path("/api/v1/products/**")
                .filters(f -> f
                    .filter(loggingFilter)
                    .filter(rateLimiterFilter)
                    .addRequestHeader("X-Gateway-Source", "api-gateway"))
                .uri("lb://product-service"))

            // Auth Service Route (public)
            .route("auth-service", r -> r
                .path("/api/v1/auth/**")
                .filters(f -> f
                    .filter(loggingFilter)
                    .filter(rateLimiterFilter))
                .uri("lb://auth-service"))

            .build();
    }
}
