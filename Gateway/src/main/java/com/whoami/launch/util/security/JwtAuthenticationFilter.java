package com.whoami.launch.util.security;

import java.nio.charset.StandardCharsets;

import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;

import com.whoami.launch.util.JwtUtil;

import io.jsonwebtoken.ExpiredJwtException;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements WebFilter, Ordered {

    private final JwtUtil jwtUtil;

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            WebFilterChain chain
    ) {

        String path = exchange.getRequest()
                .getURI()
                .getPath();

        String method = exchange.getRequest().getMethod() != null 
                ? exchange.getRequest().getMethod().name() 
                : "";

        System.out.println("JWT FILTER METHOD = " + method + ", PATH = " + path);

        // ====================================
        // ALLOW OPTIONS (CORS PREFLIGHT)
        // ====================================
        if ("OPTIONS".equalsIgnoreCase(method)) {
            exchange.getResponse().setStatusCode(HttpStatus.OK);
            return Mono.empty();
        }

        boolean isGet = "GET".equalsIgnoreCase(method);

        // ====================================
        // PUBLIC ROUTES
        // ====================================
        if (
                // --------------------------------
                // WEBSOCKET / CHAT STOMP HANDSHAKE
                // --------------------------------
                path.equals("/ws")
                || path.startsWith("/ws/")
                || path.equals("/ws-sockjs")
                || path.startsWith("/ws-sockjs/")

                // --------------------------------
                // ACTUATOR / KUBERNETES HEALTH
                // --------------------------------
                || path.startsWith("/actuator/")

                // --------------------------------
                // AUTH APIs
                // --------------------------------
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/google")
                || path.equals("/api/auth/verify-otp")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/update-password")
                || path.equals("/api/auth/verify-reset-otp")
                || path.equals("/api/auth/refresh")

                // --------------------------------
                // PUBLIC HEALTH, SHORT LINKS & BUSINESS OPERATIONS
                // --------------------------------
                || path.equals("/public/health")
                || path.startsWith("/s/")
                || path.startsWith("/api/business-operations/")
                || path.startsWith("/api/business-verifications/")

                // --------------------------------
                // ADMIN AUTH
                // --------------------------------
                || path.equals("/admin/auth/register")
                || path.equals("/admin/auth/setup-totp/aksooon098098@gmail.com")
                || path.equals("/admin/auth/verify-totp")
                || path.equals("/admin/auth/login")

                // --------------------------------
                // PUBLIC SHOP & NEARBY GET APIs ONLY
                // --------------------------------
                || (isGet && (
                       path.startsWith("/api/public/")
                    || path.startsWith("/api/nearby/")
                    || path.startsWith("/api/products")
                    || path.startsWith("/api/services")
                    || path.startsWith("/api/reels")
                    || path.startsWith("/api/businesses")
                    || path.startsWith("/api/shops")
                    || path.startsWith("/api/reviews")
                    || path.startsWith("/api/billing/")
                    || path.startsWith("/internal/")
                    || path.startsWith("/s/")
                   ))
        ) {

            System.out.println(
                    "PUBLIC API SKIPPED JWT: [" + method + "] " + path
            );

            return chain.filter(exchange);
        }

        // ====================================
        // GET AUTH HEADER
        // ====================================
        String authHeader = exchange
                .getRequest()
                .getHeaders()
                .getFirst(HttpHeaders.AUTHORIZATION);

        System.out.println(
                "AUTH HEADER = " + authHeader
        );

        // ====================================
        // TOKEN MISSING
        // ====================================
        if (
                authHeader == null
                        || !authHeader.startsWith("Bearer ")
        ) {

            return writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "Authorizations token is missing"
            );
        }

        // ====================================
        // EXTRACT TOKEN
        // ====================================
        String token = authHeader.substring(7);

        try {

            boolean valid =
                    jwtUtil.validateToken(token);

            // ====================================
            // INVALID TOKEN
            // ====================================
            if (!valid) {

                return writeErrorResponse(
                        exchange,
                        HttpStatus.UNAUTHORIZED,
                        "Invalid token"
                );
            }

        } catch (ExpiredJwtException e) {

            return writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "Your session has expired. Please login again"
            );

        } catch (Exception e) {

            e.printStackTrace();

            return writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    "Invalid token"
            );
        }

        // ====================================
        // TOKEN VALID
        // ====================================
        return chain.filter(exchange);
    }

    // ====================================
    // COMMON JSON ERROR RESPONSE
    // ====================================
    private Mono<Void> writeErrorResponse(
            ServerWebExchange exchange,
            HttpStatus status,
            String message
    ) {

        exchange.getResponse()
                .setStatusCode(status);

        exchange.getResponse()
                .getHeaders()
                .setContentType(MediaType.APPLICATION_JSON);

        String body = """
                {
                    "status": %d,
                    "message": "%s"
                }
                """.formatted(
                status.value(),
                message
        );

        byte[] bytes =
                body.getBytes(StandardCharsets.UTF_8);

        return exchange.getResponse()
                .writeWith(
                        Mono.just(
                                exchange.getResponse()
                                        .bufferFactory()
                                        .wrap(bytes)
                        )
                );
    }

    @Override
    public int getOrder() {
        return 0;
    }
}

