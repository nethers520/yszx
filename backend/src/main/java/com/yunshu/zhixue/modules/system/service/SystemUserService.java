package com.yunshu.zhixue.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yunshu.zhixue.common.dto.PageQuery;
import com.yunshu.zhixue.common.enums.AccountStatus;
import com.yunshu.zhixue.common.enums.OperationAction;
import com.yunshu.zhixue.common.enums.OperationModule;
import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import com.yunshu.zhixue.common.response.PageResult;
import com.yunshu.zhixue.common.util.PageUtils;
import com.yunshu.zhixue.modules.system.dto.AdminUserCreateRequest;
import com.yunshu.zhixue.modules.system.dto.AdminUserUpdateRequest;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.entity.AdminUserRole;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.mapper.AdminUserMapper;
import com.yunshu.zhixue.modules.system.mapper.AdminUserRoleMapper;
import com.yunshu.zhixue.modules.system.mapper.RoleMapper;
import com.yunshu.zhixue.modules.system.vo.AdminRoleVO;
import com.yunshu.zhixue.modules.system.vo.AdminUserItemVO;
import com.yunshu.zhixue.modules.system.vo.DeletedVO;
import com.yunshu.zhixue.modules.system.vo.ResetPasswordVO;
import com.yunshu.zhixue.modules.system.vo.UserRoleRefVO;
import com.yunshu.zhixue.modules.system.vo.UserStatusVO;
import com.yunshu.zhixue.security.Realm;
import com.yunshu.zhixue.security.SessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * B9 系统用户管理（A49～A54）。
 */
@Service
@RequiredArgsConstructor
public class SystemUserService {

    private static final String TABLE_ACCOUNT = "account";
    private static final String TABLE_NAME = "name";
    private static final String TARGET_PREFIX = "系统用户 ";

    private final AdminUserMapper adminUserMapper;
    private final AdminUserRoleMapper adminUserRoleMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final SessionManager sessionManager;
    private final AdminOperationLogger adminOperationLogger;

    /** A49 系统用户列表（keyword 模糊匹配账号或姓名，分页） */
    public PageResult<AdminUserItemVO> list(String keyword, PageQuery pageQuery) {
        Page<AdminUser> page = PageUtils.toPage(pageQuery);
        QueryWrapper<AdminUser> wrapper = Wrappers.query();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(TABLE_ACCOUNT, kw).or().like(TABLE_NAME, kw));
        }
        wrapper.orderByAsc("id");
        Page<AdminUser> result = adminUserMapper.selectPage(page, wrapper);

        List<AdminUser> records = result.getRecords();
        Map<Long, List<AdminRoleVO>> rolesMap = loadRolesByUserIds(records);
        List<AdminUserItemVO> list = records.stream()
                .map(user -> toItemVO(user, rolesMap.getOrDefault(user.getId(), List.of())))
                .toList();
        return PageResult.of(list, (int) result.getCurrent(), (int) result.getSize(), result.getTotal());
    }

    /** A50 新增系统用户 */
    @Transactional
    public AdminUserItemVO create(AdminUserCreateRequest request, Long operatorId, String clientIp) {
        String account = request.getAccount().trim();
        if (adminUserMapper.selectCount(Wrappers.<AdminUser>query().eq(TABLE_ACCOUNT, account)) > 0) {
            throw new BizException(ErrorCode.ACCOUNT_EXISTS);
        }
        List<Long> roleIds = normalizeRoleIds(request.getRoleIds());
        validateRolesExist(roleIds);

        String status = StringUtils.hasText(request.getStatus()) ? request.getStatus() : AccountStatus.ENABLED.getCode();
        AdminUser user = new AdminUser();
        user.setAccount(account);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setName(request.getName().trim());
        user.setIsBuiltin(0);
        user.setStatus(status);
        try {
            adminUserMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            // 并发下由唯一约束 uk_admin_users_account 兜底
            throw new BizException(ErrorCode.ACCOUNT_EXISTS);
        }
        insertUserRoles(user.getId(), roleIds);

        adminOperationLogger.record(operatorId, OperationModule.USER, OperationAction.CREATE, TARGET_PREFIX + account, clientIp);
        return toItemVO(adminUserMapper.selectById(user.getId()), adminUserMapper.selectRolesByUserId(user.getId()));
    }

    /** A51 编辑系统用户（账号不可修改；内置账号角色与状态固定） */
    @Transactional
    public AdminUserItemVO update(Long userId, AdminUserUpdateRequest request, Long operatorId, String clientIp) {
        AdminUser user = requireUser(userId);
        List<Long> roleIds = normalizeRoleIds(request.getRoleIds());
        validateRolesExist(roleIds);
        String newStatus = request.getStatus();

        if (isBuiltin(user)) {
            Role builtinRole = requireBuiltinRole();
            boolean rolesUnchanged = roleIds.size() == 1 && roleIds.get(0).equals(builtinRole.getId());
            if (!rolesUnchanged || !AccountStatus.ENABLED.getCode().equals(newStatus)) {
                throw new BizException(ErrorCode.BUILTIN_USER_PROTECTED);
            }
        }
        if (userId.equals(operatorId) && AccountStatus.DISABLED.getCode().equals(newStatus)) {
            throw new BizException(ErrorCode.CANNOT_OPERATE_SELF);
        }

        adminUserMapper.update(null, Wrappers.<AdminUser>update()
                .eq("id", userId)
                .set(TABLE_NAME, request.getName().trim())
                .set("status", newStatus));

        // 角色绑定整体替换
        adminUserRoleMapper.delete(Wrappers.<AdminUserRole>query().eq("admin_user_id", userId));
        insertUserRoles(userId, roleIds);

        // 角色 / 状态变更后使该用户权限缓存失效；禁用时清除其全部会话
        sessionManager.evictAdminPermissions(userId);
        if (AccountStatus.DISABLED.getCode().equals(newStatus)) {
            sessionManager.revokeAllSessions(Realm.ADMIN, userId);
        }

        adminOperationLogger.record(operatorId, OperationModule.USER, OperationAction.UPDATE,
                TARGET_PREFIX + user.getAccount(), clientIp);
        return toItemVO(adminUserMapper.selectById(userId), adminUserMapper.selectRolesByUserId(userId));
    }

    /** A52 启用 / 禁用系统用户（置为相同状态视为幂等成功，不记录日志） */
    public UserStatusVO updateStatus(Long userId, String status, Long operatorId, String clientIp) {
        AdminUser user = requireUser(userId);
        if (status.equals(user.getStatus())) {
            return new UserStatusVO(userId, status);
        }
        boolean disabling = AccountStatus.DISABLED.getCode().equals(status);
        if (disabling) {
            if (isBuiltin(user)) {
                throw new BizException(ErrorCode.BUILTIN_USER_PROTECTED);
            }
            if (userId.equals(operatorId)) {
                throw new BizException(ErrorCode.CANNOT_OPERATE_SELF);
            }
        }

        adminUserMapper.update(null, Wrappers.<AdminUser>update()
                .eq("id", userId)
                .set("status", status));
        if (disabling) {
            sessionManager.revokeAllSessions(Realm.ADMIN, userId);
        }
        sessionManager.evictAdminPermissions(userId);

        adminOperationLogger.record(operatorId, OperationModule.USER,
                disabling ? OperationAction.DISABLE : OperationAction.ENABLE,
                TARGET_PREFIX + user.getAccount(), clientIp);
        return new UserStatusVO(userId, status);
    }

    /** A53 重置系统用户密码：写入新哈希并使该用户现有会话全部失效 */
    public ResetPasswordVO resetPassword(Long userId, String newPassword, Long operatorId, String clientIp) {
        AdminUser user = requireUser(userId);
        adminUserMapper.update(null, Wrappers.<AdminUser>update()
                .eq("id", userId)
                .set("password_hash", passwordEncoder.encode(newPassword)));
        sessionManager.revokeAllSessions(Realm.ADMIN, userId);

        adminOperationLogger.record(operatorId, OperationModule.USER, OperationAction.RESET_PASSWORD,
                TARGET_PREFIX + user.getAccount(), clientIp);
        return new ResetPasswordVO(true);
    }

    /** A54 删除系统用户（同事务删除其角色绑定；操作日志保留） */
    @Transactional
    public DeletedVO delete(Long userId, Long operatorId, String clientIp) {
        AdminUser user = requireUser(userId);
        if (isBuiltin(user)) {
            throw new BizException(ErrorCode.BUILTIN_USER_PROTECTED);
        }
        if (userId.equals(operatorId)) {
            throw new BizException(ErrorCode.CANNOT_OPERATE_SELF);
        }
        adminUserRoleMapper.delete(Wrappers.<AdminUserRole>query().eq("admin_user_id", userId));
        adminUserMapper.deleteById(userId);
        sessionManager.revokeAllSessions(Realm.ADMIN, userId);
        sessionManager.evictAdminPermissions(userId);

        adminOperationLogger.record(operatorId, OperationModule.USER, OperationAction.DELETE,
                TARGET_PREFIX + user.getAccount(), clientIp);
        return new DeletedVO(true);
    }

    // ---------------- 私有辅助 ----------------

    private AdminUser requireUser(Long userId) {
        AdminUser user = adminUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.USER_NOT_FOUND);
        }
        return user;
    }

    private Role requireBuiltinRole() {
        Role role = roleMapper.selectOne(Wrappers.<Role>query()
                .eq("is_builtin", 1).orderByAsc("id").last("LIMIT 1"));
        if (role == null) {
            throw new IllegalStateException("内置超级管理员角色不存在，请检查数据库初始化数据");
        }
        return role;
    }

    private boolean isBuiltin(AdminUser user) {
        return user.getIsBuiltin() != null && user.getIsBuiltin() == 1;
    }

    private List<Long> normalizeRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw BizException.validation("roleIds", "请至少选择一个角色");
        }
        LinkedHashSet<Long> distinct = new LinkedHashSet<>();
        for (Long roleId : roleIds) {
            if (roleId == null) {
                throw BizException.validation("roleIds", "角色 ID 不能为空");
            }
            distinct.add(roleId);
        }
        return new ArrayList<>(distinct);
    }

    private void validateRolesExist(List<Long> roleIds) {
        List<Role> roles = roleMapper.selectBatchIds(roleIds);
        if (roles == null || roles.size() != roleIds.size()) {
            throw BizException.validation("roleIds", "存在不存在的角色");
        }
    }

    private void insertUserRoles(Long userId, List<Long> roleIds) {
        for (Long roleId : roleIds) {
            AdminUserRole relation = new AdminUserRole();
            relation.setAdminUserId(userId);
            relation.setRoleId(roleId);
            adminUserRoleMapper.insert(relation);
        }
    }

    private Map<Long, List<AdminRoleVO>> loadRolesByUserIds(List<AdminUser> users) {
        if (users.isEmpty()) {
            return Map.of();
        }
        List<Long> userIds = users.stream().map(AdminUser::getId).toList();
        List<UserRoleRefVO> refs = adminUserMapper.selectRolesByUserIds(userIds);
        Map<Long, List<AdminRoleVO>> rolesMap = new HashMap<>();
        for (UserRoleRefVO ref : refs) {
            AdminRoleVO role = new AdminRoleVO();
            role.setId(ref.getId());
            role.setName(ref.getName());
            rolesMap.computeIfAbsent(ref.getUserId(), key -> new ArrayList<>()).add(role);
        }
        return rolesMap;
    }

    private AdminUserItemVO toItemVO(AdminUser user, List<AdminRoleVO> roles) {
        AdminUserItemVO vo = new AdminUserItemVO();
        vo.setId(user.getId());
        vo.setAccount(user.getAccount());
        vo.setName(user.getName());
        vo.setIsBuiltin(isBuiltin(user));
        vo.setStatus(user.getStatus());
        vo.setRoles(roles == null ? List.of() : roles);
        vo.setCreatedAt(user.getCreatedAt());
        vo.setLastLoginAt(user.getLastLoginAt());
        return vo;
    }
}
