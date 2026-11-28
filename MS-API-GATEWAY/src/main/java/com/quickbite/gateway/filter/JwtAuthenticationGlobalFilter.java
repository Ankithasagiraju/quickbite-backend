package com.quickbite.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quickbite.gateway.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JwtAuthenticationGlobalFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        if (HttpMethod.OPTIONS.equals(method) || isPublicEndpoint(path, method)) {
            return chain.filter(exchange);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        Claims claims;
        try {
            claims = jwtUtil.extractAllClaims(token);
        } catch (ExpiredJwtException ex) {
            return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "JWT token has expired");
        } catch (Exception ex) {
            return writeErrorResponse(exchange, HttpStatus.UNAUTHORIZED, "Invalid JWT token");
        }

        String role = String.valueOf(claims.get("role"));
        Object userIdObj = claims.get("userId");
        String userId = userIdObj != null ? String.valueOf(userIdObj) : "";
        String email = claims.getSubject() != null ? claims.getSubject() : "";

        if (!isRoleAuthorized(path, method, role)) {
            return writeErrorResponse(exchange, HttpStatus.FORBIDDEN,
                    "Access denied for role '" + role + "' on " + method + " " + path);
        }

        ServerHttpRequest mutatedRequest = request.mutate()
                .header("X-User-Id", userId)
                .header("X-User-Email", email)
                .header("X-User-Role", role)
                .build();

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    private boolean isPublicEndpoint(String path, HttpMethod method) {
        if (path.startsWith("/actuator") || path.startsWith("/eureka")) {
            return true;
        }
        if (path.equals("/api/auth/register") || path.equals("/api/auth/login") || path.equals("/api/auth/validate")) {
            return true;
        }
        if (HttpMethod.GET.equals(method) && (path.startsWith("/api/restaurants") || path.startsWith("/api/menus"))) {
            // Owner-specific listing still requires auth
            return !path.startsWith("/api/restaurants/owner");
        }
        return false;
    }

    private boolean isRoleAuthorized(String path, HttpMethod method, String role) {
        if ("ADMIN".equals(role)) {
            return true;
        }
        if (path.startsWith("/api/auth/users")) {
            return false;
        }
        if ((path.startsWith("/api/restaurants") || path.startsWith("/api/menus")) && !HttpMethod.GET.equals(method)) {
            return "RESTAURANT".equals(role);
        }
        if (path.equals("/api/payments") && HttpMethod.GET.equals(method)) {
            return false;
        }
        if (path.equals("/api/orders") && HttpMethod.GET.equals(method)) {
            return false;
        }
        if (path.equals("/api/deliveries") && HttpMethod.GET.equals(method)) {
            return false;
        }
        return true;
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            bytes = ("{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
