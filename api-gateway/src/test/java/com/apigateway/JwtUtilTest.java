package com.apigateway;

import com.apigateway.config.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "jwt.secret=bXlTdXBlclNlY3JldEtleUZvckpXVFRva2VuR2VuZXJhdGlvbjEyMw==",
        "jwt.expiration=86400000"
})
class JwtUtilTest {

    @Autowired
    private JwtUtil jwtUtil;

    private String validToken;

    @BeforeEach
    void setUp() {
        validToken = jwtUtil.generateToken("client-001", "ADMIN");
    }

    @Test
    void testGenerateAndValidateToken() {
        assertNotNull(validToken);
        assertTrue(jwtUtil.validateToken(validToken));
    }

    @Test
    void testExtractClientId() {
        String clientId = jwtUtil.extractClientId(validToken);
        assertEquals("client-001", clientId);
    }

    @Test
    void testExtractRole() {
        String role = jwtUtil.extractRole(validToken);
        assertEquals("ADMIN", role);
    }

    @Test
    void testInvalidTokenReturnsFalse() {
        assertFalse(jwtUtil.validateToken("invalid.token.here"));
    }

    @Test
    void testTamperedTokenReturnsFalse() {
        String tampered = validToken.substring(0, validToken.length() - 5) + "XXXXX";
        assertFalse(jwtUtil.validateToken(tampered));
    }

    @Test
    void testDifferentClientsGetDifferentTokens() {
        String token1 = jwtUtil.generateToken("client-001", "USER");
        String token2 = jwtUtil.generateToken("client-002", "USER");
        assertNotEquals(token1, token2);
    }
}
