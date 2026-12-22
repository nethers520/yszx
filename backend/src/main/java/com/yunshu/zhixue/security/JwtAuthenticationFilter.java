package com.yunshu.zhixue.security;

import com.yunshu.zhixue.security.JwtTokenService.ParsedToken;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * JWT 认证过滤器：
 * <ol>
 *   <li>解析 Authorization: Bearer &lt;token&gt;；</li>
 *   <li>校验签名与有效期（{@link JwtTokenService}）；</li>
 *   <li>校验 Redis 会话存在（支持退出 / 禁用 / 改密后立即失效）；</li>
 *   <li>校验 Token 认证域与请求路径所属接口域一致（学员 Token 不能访问后台接口，反之亦然）；</li>
 *   <li>写入 SecurityContext：学员授予 ROLE_STUDENT；后台授予 ROLE_ADMIN + 权限点编码（authority）。</li>
 * </ol>
 * 校验失败时不写入上下文，由接口鉴权规则决定返回 401（受保护接口）或放行（公开接口）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String STUDENT_API_PREFIX = "/api/student/";
    private static final String ADMIN_API_PREFIX = "/api/admin/";

    private final JwtTokenService jwtTokenService;
    private final SessionManager sessionManager;
    private final ObjectProvider<AdminPermissionProvider> adminPermissionProvider;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            try {
                authenticate(request, token);
            } catch (JwtException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
                log.debug("Token 校验失败 [{}]: {}", request.getRequestURI(), ex.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request, String token) {
        ParsedToken parsed = jwtTokenService.parse(token);
        // 会话必须仍然有效（退出 / 禁用 / 重置密码 / 修改密码会清除 Redis 会话）
        if (!sessionManager.isSessionActive(parsed.realm(), parsed.userId(), parsed.jti())) {
            return;
        }
        // 双端隔离：Token 认证域必须与请求路径所属接口域一致
        Realm pathRealm = resolveRealm(request.getRequestURI());
        if (pathRealm != null && pathRealm != parsed.realm()) {
            return;
        }

        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority(parsed.realm().getRoleAuthority()));
        if (parsed.realm() == Realm.ADMIN) {
            for (String permission : loadAdminPermissions(parsed.userId())) {
                authorities.add(new SimpleGrantedAuthority(permission));
            }
        }

        LoginUser principal = new LoginUser(parsed.userId(), parsed.realm(), parsed.jti());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private Set<String> loadAdminPermissions(Long adminUserId) {
        var cached = sessionManager.getAdminPermissions(adminUserId);
        if (cached.isPresent()) {
            return cached.get();
        }
        AdminPermissionProvider provider = adminPermissionProvider.getIfAvailable();
        if (provider == null) {
            // 尚未接入 modules/system 的权限加载实现（B9 / B10 开发阶段提供）
            return Set.of();
        }
        Set<String> permissions = provider.loadPermissions(adminUserId);
        if (permissions == null) {
            permissions = Set.of();
        }
        sessionManager.cacheAdminPermissions(adminUserId, permissions);
        return permissions;
    }

    private Realm resolveRealm(String uri) {
        if (uri.startsWith(STUDENT_API_PREFIX)) {
            return Realm.STUDENT;
        }
        if (uri.startsWith(ADMIN_API_PREFIX)) {
            return Realm.ADMIN;
        }
        return null;
    }
}
