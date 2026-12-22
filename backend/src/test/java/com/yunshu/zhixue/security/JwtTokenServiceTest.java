package com.yunshu.zhixue.security;

import com.yunshu.zhixue.config.properties.JwtProperties;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenServiceTest {

    private static final String SECRET = "unit-test-secret-key-must-be-at-least-32-bytes-long";

    private JwtTokenService newService(long expireMinutes) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setExpireMinutes(expireMinutes);
        JwtTokenService service = new JwtTokenService(properties);
        service.init();
        return service;
    }

    @Test
    void issueAndParse_studentToken() {
        JwtTokenService service = newService(60);
        JwtTokenService.IssuedToken issued = service.issue(Realm.STUDENT, 1001L);
        assertNotNull(issued.token());
        assertNotNull(issued.jti());

        JwtTokenService.ParsedToken parsed = service.parse(issued.token());
        assertEquals(1001L, parsed.userId());
        assertEquals(Realm.STUDENT, parsed.realm());
        assertEquals(issued.jti(), parsed.jti());
        assertEquals(issued.expiresAt(), parsed.expiresAt());
    }

    @Test
    void issueAndParse_adminToken() {
        JwtTokenService service = newService(60);
        JwtTokenService.IssuedToken issued = service.issue(Realm.ADMIN, 1L);
        JwtTokenService.ParsedToken parsed = service.parse(issued.token());
        assertEquals(1L, parsed.userId());
        assertEquals(Realm.ADMIN, parsed.realm());
    }

    @Test
    void eachIssue_hasUniqueJti() {
        JwtTokenService service = newService(60);
        String jti1 = service.issue(Realm.STUDENT, 1L).jti();
        String jti2 = service.issue(Realm.STUDENT, 1L).jti();
        assertNotEquals(jti1, jti2);
    }

    @Test
    void parseExpiredToken_throwsExpiredJwtException() {
        JwtTokenService service = newService(-1);
        String token = service.issue(Realm.STUDENT, 1L).token();
        assertThrows(ExpiredJwtException.class, () -> service.parse(token));
    }

    @Test
    void parseTamperedToken_throwsJwtException() {
        JwtTokenService service = newService(60);
        String token = service.issue(Realm.STUDENT, 1L).token();
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("a") ? "bb" : "aa");
        assertThrows(JwtException.class, () -> service.parse(tampered));
    }

    @Test
    void parseTokenSignedWithOtherSecret_throwsJwtException() {
        JwtTokenService issuer = newService(60);
        String token = issuer.issue(Realm.STUDENT, 1L).token();

        JwtProperties other = new JwtProperties();
        other.setSecret("another-secret-key-that-is-different-and-long-enough-123456");
        JwtTokenService verifier = new JwtTokenService(other);
        verifier.init();
        assertThrows(JwtException.class, () -> verifier.parse(token));
    }

    @Test
    void initWithShortSecret_failsFast() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret("too-short");
        JwtTokenService service = new JwtTokenService(properties);
        IllegalStateException ex = assertThrows(IllegalStateException.class, service::init);
        assertTrue(ex.getMessage().contains("JWT_SECRET"));
    }
}
