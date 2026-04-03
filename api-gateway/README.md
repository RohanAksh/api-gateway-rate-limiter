# 🚀 Cloud-Native API Gateway & Rate Limiter

![Java](https://img.shields.io/badge/Java-17-orange?logo=java)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-brightgreen?logo=springboot)
![Spring Cloud Gateway](https://img.shields.io/badge/Spring%20Cloud-Gateway-blue?logo=spring)
![Redis](https://img.shields.io/badge/Redis-7.0-red?logo=redis)
![Docker](https://img.shields.io/badge/Docker-Compose-blue?logo=docker)
![Prometheus](https://img.shields.io/badge/Prometheus-Grafana-orange?logo=prometheus)

A production-grade **Cloud-Native API Gateway** built with Spring Cloud Gateway, featuring **JWT authentication**, **distributed rate limiting** using Redis sliding window algorithm, **circuit breakers**, and real-time observability via **Prometheus & Grafana**.

---

## 📐 Architecture

```
                        ┌─────────────────────────────────────┐
                        │         API GATEWAY (:8080)          │
                        │                                       │
Client Request  ────▶   │  ┌────────────┐  ┌───────────────┐  │
                        │  │  Logging   │  │  JWT Auth     │  │
                        │  │  Filter    │─▶│  Filter       │  │
                        │  └────────────┘  └───────┬───────┘  │
                        │                          │           │
                        │                  ┌───────▼───────┐  │
                        │                  │  Rate Limiter │  │
                        │                  │  Filter       │  │
                        │                  │  (Redis-based)│  │
                        │                  └───────┬───────┘  │
                        │                          │           │
                        │         ┌────────────────┘           │
                        │         ▼                            │
                        │  ┌─────────────────────────────┐    │
                        │  │      Route Locator           │    │
                        │  │  /users   → user-service     │    │
                        │  │  /payments→ payment-service  │    │
                        │  │  /products→ product-service  │    │
                        │  └──────────────┬──────────────┘    │
                        └─────────────────┼────────────────────┘
                                          │
                    ┌─────────────────────┼──────────────────┐
                    ▼                     ▼                   ▼
             user-service        payment-service       product-service
             (microservice)      (microservice)        (microservice)
```

---

## ✨ Key Features

| Feature | Details |
|---------|---------|
| **JWT Authentication** | Validates Bearer tokens on protected routes |
| **Distributed Rate Limiting** | Redis sliding window — per client, per endpoint |
| **Circuit Breaker** | Fallback responses when downstream services are down |
| **Request Logging** | Full request/response logging with latency tracking |
| **Dynamic Routing** | Route requests to microservices via Spring Cloud Gateway |
| **Prometheus Metrics** | Exposes `/actuator/prometheus` for Grafana dashboards |
| **CORS Support** | Global CORS configuration for all routes |

---

## ⚙️ Rate Limiting Rules

| Endpoint | Limit | Window |
|----------|-------|--------|
| `/api/v1/auth/**` | 10 req/min | Sliding Window |
| `/api/v1/payments/**` | 50 req/min | Sliding Window |
| All other routes | 100 req/min | Sliding Window |

When limit is exceeded, the gateway returns:
```http
HTTP 429 Too Many Requests
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 0
X-RateLimit-RetryAfter: 60
```

---

## 🚀 Getting Started

### Prerequisites
- Java 17+
- Docker & Docker Compose
- Maven 3.8+

### Run Locally

```bash
# 1. Clone the repository
git clone https://github.com/YOUR_USERNAME/api-gateway-rate-limiter.git
cd api-gateway-rate-limiter

# 2. Start Redis with Docker
docker-compose up -d redis

# 3. Run the application
mvn spring-boot:run

# OR run everything including Prometheus + Grafana
docker-compose up --build
```

---

## 🔐 Authentication

### Generate a JWT Token
```http
POST /api/v1/auth/token
Content-Type: application/json

{
  "clientId": "my-client",
  "role": "USER"
}
```

### Use the Token
```http
GET /api/v1/users/profile
Authorization: Bearer <your-token-here>
```

---

## 📡 API Endpoints

### Gateway Management
```http
GET  /api/v1/gateway/health                    # Health check
GET  /api/v1/gateway/rate-limit/status/{id}    # Check rate limit for a client
DELETE /api/v1/gateway/rate-limit/reset/{id}   # Reset rate limit for a client
```

### Fallback Endpoints (auto-triggered on service failure)
```http
GET /fallback/user-service
GET /fallback/payment-service
GET /fallback/product-service
```

---

## 📊 Monitoring

| Service | URL |
|---------|-----|
| API Gateway | http://localhost:8080 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 (admin/admin) |
| Actuator Health | http://localhost:8080/actuator/health |
| Prometheus Metrics | http://localhost:8080/actuator/prometheus |

---

## 🧪 Running Tests

```bash
mvn test
```

Test coverage includes:
- JWT token generation and validation
- Token tampering detection
- Client ID and role extraction
- Invalid/expired token handling

---

## 📁 Project Structure

```
api-gateway-rate-limiter/
├── src/main/java/com/apigateway/
│   ├── ApiGatewayApplication.java
│   ├── config/
│   │   ├── GatewayConfig.java      # Route definitions
│   │   ├── RedisConfig.java        # Reactive Redis setup
│   │   └── JwtUtil.java            # JWT generation & validation
│   ├── filter/
│   │   ├── JwtAuthFilter.java      # JWT authentication filter
│   │   ├── RateLimiterFilter.java  # Redis sliding window rate limiter
│   │   └── LoggingFilter.java      # Request/response logging
│   └── controller/
│       ├── GatewayController.java  # Gateway management APIs
│       └── FallbackController.java # Circuit breaker fallbacks
├── src/test/                       # JUnit tests
├── docker-compose.yml              # Redis + Prometheus + Grafana
├── prometheus.yml                  # Prometheus scrape config
├── Dockerfile
└── pom.xml
```

---

## 🛠️ Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Gateway Framework | Spring Cloud Gateway |
| Rate Limiting | Redis 7 (Sliding Window Algorithm) |
| Authentication | JWT (jjwt 0.11.5) |
| Security | Spring Security |
| Monitoring | Prometheus + Grafana |
| Containerization | Docker + Docker Compose |
| Build | Maven |
| Testing | JUnit 5 |

---

## 👤 Author

**Rohan Akshintla** — Senior Java Full Stack Engineer  
[LinkedIn](https://www.linkedin.com/in/rohan-akshintla-/) | akshintlarohan@gmail.com
