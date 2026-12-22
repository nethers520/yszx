package com.yunshu.zhixue.security;

import com.yunshu.zhixue.config.properties.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与解析（HS256）。
 *
 * <p>Token 载荷：sub=账号 ID，realm=student|admin，jti=会话标识（与 Redis 会话键对应），iat，exp，iss。
 * 仅校验签名与有效期，会话是否被撤销由 {@link SessionManager} 通过 Redis 判断。</p>
 */
@Component
@RequiredArgsConstructor
public class JwtTokenService {

    private static final String CLAIM_REALM = "realm";
    private static final int MIN_SECRET_BYTES = 32;

    private final JwtProperties jwtProperties;
    private SecretKey secretKey;

    @PostConstruct
    void init() {
        String secret = jwtProperties.getSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("app.jwt.secret 未配置或长度不足（HS256 至少需要 32 字节），请通过环境变量 JWT_SECRET 注入");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 签发 Token。
     *
     * @param realm  认证域
     * @param userId 账号 ID
     */
    public IssuedToken issue(Realm realm, Long userId) {
        String jti = UUID.randomUUID().toString();
        // JWT 时间声明为秒级精度，签发时截断到秒，保证返回值与解析结果一致
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Duration ttl = Duration.ofMinutes(jwtProperties.getExpireMinutes());
        Instant expiresAt = now.plus(ttl);
        String token = Jwts.builder()
                .issuer(jwtProperties.getIssuer())
                .subject(String.valueOf(userId))
                .claim(CLAIM_REALM, realm.getCode())
                .id(jti)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey)
                .compact();
        return new IssuedToken(token, jti, expiresAt, ttl);
    }

    /**
     * 解析并校验 Token（签名、有效期、签发者）。
     *
     * @throws JwtException Token 无效 / 过期 / 载荷不合法
     */
    public ParsedToken parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .requireIssuer(jwtProperties.getIssuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        Realm realm = Realm.fromCode(claims.get(CLAIM_REALM, String.class));
        if (realm == null) {
            throw new JwtException("Token 中的 realm 不合法");
        }
        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException ex) {
            throw new JwtException("Token 中的 subject 不合法");
        }
        if (claims.getId() == null || claims.getExpiration() == null) {
            throw new JwtException("Token 缺少 jti 或 exp");
        }
        return new ParsedToken(userId, realm, claims.getId(), claims.getExpiration().toInstant());
    }

    /** 签发结果 */
    public record IssuedToken(String token, String jti, Instant expiresAt, Duration ttl) {
    }

    /** 解析结果 */
    public record ParsedToken(Long userId, Realm realm, String jti, Instant expiresAt) {
    }
}
