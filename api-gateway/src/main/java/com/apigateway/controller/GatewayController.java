package com.apigateway.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/gateway")
@RequiredArgsConstructor
public class GatewayController {

    private final ReactiveRedisTemplate<String, String> redisTemplate;

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "API Gateway",
                "version", "1.0.0"
        ));
    }

    @GetMapping("/rate-limit/status/{clientId}")
    public Mono<ResponseEntity<Map<String, Object>>> getRateLimitStatus(
            @PathVariable String clientId) {
        String key = "rate_limit:" + clientId + ":*";
        return redisTemplate.keys(key)
                .collectList()
                .map(keys -> ResponseEntity.ok(Map.of(
                        "clientId", clientId,
                        "activeWindows", keys.size(),
                        "keys", keys
                )));
    }

    @DeleteMapping("/rate-limit/reset/{clientId}")
    public Mono<ResponseEntity<Map<String, String>>> resetRateLimit(
            @PathVariable String clientId) {
        String pattern = "rate_limit:" + clientId + ":*";
        return redisTemplate.keys(pattern)
                .flatMap(redisTemplate::delete)
                .collectList()
                .map(deleted -> ResponseEntity.ok(Map.of(
                        "status", "reset",
                        "clientId", clientId,
                        "message", "Rate limit counters cleared"
                )));
    }
}
