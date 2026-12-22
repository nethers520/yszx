package com.yunshu.zhixue.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yunshu.zhixue.common.constant.CacheKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 登录会话与后台权限点缓存（Redis）。
 *
 * <p>会话键：yszx:session:{realm}:{userId}:{jti}，TTL 与 Token 剩余有效期一致。
 * 禁用账号 / 重置密码 / 修改密码 / 退出登录时删除对应键，使 Token 立即失效。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SessionManager {

    /** 后台权限点缓存 TTL（角色 / 权限变更后由业务侧主动失效） */
    private static final Duration ADMIN_PERMISSIONS_TTL = Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // ---------------- 会话 ----------------

    public void saveSession(Realm realm, Long userId, String jti, Duration ttl) {
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(CacheKeys.session(realm.getCode(), userId, jti), "1", ttl);
    }

    public boolean isSessionActive(Realm realm, Long userId, String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(CacheKeys.session(realm.getCode(), userId, jti)));
    }

    /** 撤销单个会话（退出登录）。 */
    public void revokeSession(Realm realm, Long userId, String jti) {
        redisTemplate.delete(CacheKeys.session(realm.getCode(), userId, jti));
    }

    /**
     * 撤销某账号的全部会话（禁用账号、重置密码、修改密码等场景）。
     * 使用 SCAN 遍历，避免 KEYS 阻塞 Redis。
     */
    public void revokeAllSessions(Realm realm, Long userId) {
        String pattern = CacheKeys.sessionPattern(realm.getCode(), userId);
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            cursor.forEachRemaining(keys::add);
        }
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
        log.info("已撤销账号全部会话: realm={}, userId={}, count={}", realm.getCode(), userId, keys.size());
    }

    // ---------------- 后台权限点缓存 ----------------

    public Optional<Set<String>> getAdminPermissions(Long adminUserId) {
        String json = redisTemplate.opsForValue().get(CacheKeys.adminPermissions(adminUserId));
        if (json == null) {
            return Optional.empty();
        }
        try {
            List<String> list = objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
            return Optional.of(new LinkedHashSet<>(list));
        } catch (JsonProcessingException ex) {
            log.warn("权限点缓存解析失败，将重新加载: adminUserId={}", adminUserId, ex);
            return Optional.empty();
        }
    }

    public void cacheAdminPermissions(Long adminUserId, Set<String> permissions) {
        try {
            String json = objectMapper.writeValueAsString(permissions);
            redisTemplate.opsForValue().set(CacheKeys.adminPermissions(adminUserId), json, ADMIN_PERMISSIONS_TTL);
        } catch (JsonProcessingException ex) {
            log.warn("权限点缓存写入失败: adminUserId={}", adminUserId, ex);
        }
    }

    /** 角色 / 权限变更后失效受影响用户的权限缓存。 */
    public void evictAdminPermissions(Long adminUserId) {
        redisTemplate.delete(CacheKeys.adminPermissions(adminUserId));
    }
}
