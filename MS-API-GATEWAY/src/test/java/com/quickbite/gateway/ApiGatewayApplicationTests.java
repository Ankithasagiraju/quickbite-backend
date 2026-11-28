package com.quickbite.gateway;

import com.quickbite.gateway.util.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ApiGatewayApplicationTests {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void contextLoadsAndValidatesJwt() {
        String secret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        String token = Jwts.builder()
                .subject("test@quickbite.com")
                .claim("userId", 1L)
                .claim("role", "CUSTOMER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(key)
                .compact();

        assertTrue(jwtUtil.isTokenValid(token));
        assertEquals("CUSTOMER", jwtUtil.extractAllClaims(token).get("role"));
        assertFalse(jwtUtil.isTokenValid("invalid.token.here"));
    }
}
