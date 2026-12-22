package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yunshu.zhixue.common.enums.AccountStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.enums.OperationResult;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.modules.system.dto.AdminLoginRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.vo.AdminLoginVO;
import com.yunshu.zhixue.modules.system.vo.AdminMeVO;
import com.yunshu.zhixue.modules.system.vo.AdminRoleVO;
import com.yunshu.zhixue.modules.system.vo.AdminUserVO;
import com.yunshu.zhixue.security.JwtTokenService;
import com.yunshu.zhixue.security.LoginUser;
import com.yunshu.zhixue.security.Realm;
import com.yunshu.zhixue.security.SessionManager;
import com.yunshu.zhixue.support.audit.OperationLogRecorder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * B1 后台认证：登录、退出、当前登录用户与权限点。
 */
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private final AdminUserMapper adminUserMapper;
    private final JwtTokenService jwtTokenService;
    private final SessionManager sessionManager;
    private final PasswordEncoder passwordEncoder;
    private final OperationLogRecorder operationLogRecorder;

    /**
     * A01 后台登录：校验账号密码与账号状态，签发 JWT 并写入 Redis 会话；
     * 登录成功 / 失败均写入操作日志（module=auth, action=login）。
     */
    public AdminLoginVO login(AdminLoginRequest request, String clientIp) {
        String account = request.getAccount().trim();
        AdminUser user = adminUserMapper.selectOne(
                Wrappers.<AdminUser>query().eq("account", account));

        // 账号不存在或密码错误统一提示，不区分原因
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            recordLoginLog(user == null ? null : user.getId(), account,
                    user == null ? "" : user.getName(), OperationResult.FAILURE, clientIp);
            throw new BizException(ErrorCode.INVALID_CREDENTIALS, "账号或密码错误");
        }
        if (!AccountStatus.ENABLED.getCode().equals(user.getStatus())) {
            recordLoginLog(user.getId(), user.getAccount(), user.getName(), OperationResult.FAILURE, clientIp);
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, "账号已被禁用，请联系管理员");
        }

        AdminUser update = new AdminUser();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now(ZoneOffset.UTC));
        adminUserMapper.updateById(update);

        JwtTokenService.IssuedToken issued = jwtTokenService.issue(Realm.ADMIN, user.getId());
        sessionManager.saveSession(Realm.ADMIN, user.getId(), issued.jti(), issued.ttl());

        recordLoginLog(user.getId(), user.getAccount(), user.getName(), OperationResult.SUCCESS, clientIp);
        return new AdminLoginVO(issued.token(), issued.expiresAt(), buildUserVO(user));
    }

    /**
     * A02 后台退出登录：撤销当前 Token 对应的 Redis 会话，后续使用该 Token 访问接口返回 401。
     */
    public void logout(LoginUser loginUser) {
        if (loginUser.realm() != Realm.ADMIN) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        sessionManager.revokeSession(loginUser.realm(), loginUser.userId(), loginUser.jti());
    }

    /**
     * A03 当前登录用户与权限点（多角色权限并集）。
     */
    public AdminMeVO me(Long adminUserId) {
        AdminUser user = adminUserMapper.selectById(adminUserId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        List<String> permissions = adminUserMapper.selectPermissionCodesByUserId(adminUserId);
        return new AdminMeVO(buildUserVO(user), permissions == null ? List.of() : permissions);
    }

    private AdminUserVO buildUserVO(AdminUser user) {
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setAccount(user.getAccount());
        vo.setName(user.getName());
        vo.setIsBuiltin(user.getIsBuiltin() != null && user.getIsBuiltin() == 1);
        List<AdminRoleVO> roles = adminUserMapper.selectRolesByUserId(user.getId());
        vo.setRoles(roles == null ? List.of() : roles);
        return vo;
    }

    private void recordLoginLog(Long adminUserId, String account, String operatorName,
                                OperationResult result, String clientIp) {
        operationLogRecorder.record(new OperationLogRecorder.Command(
                adminUserId,
                account,
                operatorName == null ? "" : operatorName,
                OperationModule.AUTH,
                OperationAction.LOGIN,
                "账号 " + account,
                result,
                clientIp));
    }
}
