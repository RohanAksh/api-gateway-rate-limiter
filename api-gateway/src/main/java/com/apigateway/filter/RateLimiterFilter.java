package com.apigateway.filter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimiterFilter implements GatewayFilter {

    private final ReactiveRedisTemplate<String, String> redisTemplate;

    // Default limits
    private static final int DEFAULT_REQUESTS_PER_MINUTE = 100;
    private static final int AUTH_REQUESTS_PER_MINUTE = 10;
    private static final int PAYMENT_REQUESTS_PER_MINUTE = 50;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientId = exchange.getRequest().getHeaders().getFirst("X-Client-Id");
        String path = exchange.getRequest().getPath().toString();

        // Use IP address as fallback for unauthenticated requests
        if (clientId == null) {
            clientId = getClientIp(exchange);
        }

        int limit = getLimit(path);
        String rateLimitKey = "rate_limit:" + clientId + ":" + getWindowKey();

        return checkRateLimit(exchange, chain, rateLimitKey, clientId, limit);
    }

    private Mono<Void> checkRateLimit(ServerWebExchange exchange, GatewayFilterChain chain,
                                       String key, String clientId, int limit) {
        long now = Instant.now().toEpochMilli();
        long windowStart = now - Duration.ofMinutes(1).toMillis();

        return redisTemplate.opsForZSet()
                // Remove entries outside the sliding window
                .removeRangeByScore(key, 0, windowStart)
                .then(redisTemplate.opsForZSet().size(key))
                .flatMap(count -> {
                    if (count >= limit) {
                        log.warn("Rate limit exceeded for client: {}, count: {}/{}", clientId, count, limit);
                        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
                        exchange.getResponse().getHeaders().add("X-RateLimit-Limit", String.valueOf(limit));
                        exchange.getResponse().getHeaders().add("X-RateLimit-Remaining", "0");
                        exchange.getResponse().getHeaders().add("X-RateLimit-RetryAfter", "60");
                        return exchange.getResponse().setComplete();
                    }

                    // Add current request to the window
                    return redisTemplate.opsForZSet()
                            .add(key, String.valueOf(now), now)
                            .then(redisTemplate.expire(key, Duration.ofMinutes(2)))
                            .then(Mono.defer(() -> {
                                long remaining = Math.max(0, limit - count - 1);
                                exchange.getResponse().getHeaders()
                                        .add("X-RateLimit-Limit", String.valueOf(limit));
                                exchange.getResponse().getHeaders()
                                        .add("X-RateLimit-Remaining", String.valueOf(remaining));
                                log.debug("Rate limit OK for client: {}, remaining: {}/{}", clientId, remaining, limit);
                                return chain.filter(exchange);
                            }));
                });
    }

    private int getLimit(String path) {
        if (path.contains("/auth/")) return AUTH_REQUESTS_PER_MINUTE;
        if (path.contains("/payments/")) return PAYMENT_REQUESTS_PER_MINUTE;
        return DEFAULT_REQUESTS_PER_MINUTE;
    }

    private String getWindowKey() {
        // 1-minute window bucket
        return String.valueOf(Instant.now().getEpochSecond() / 60);
    }

    private String getClientIp(ServerWebExchange exchange) {
        String ip = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (ip == null) {
            ip = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
        }
        return ip;
    }
}
