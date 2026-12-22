package com.yunshu.zhixue.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.system.entity.AdminUserRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统用户-角色关联 Mapper（admin_user_roles）。
 */
@Mapper
public interface AdminUserRoleMapper extends BaseMapper<AdminUserRole> {

    /** 查询绑定了指定角色的全部系统用户 ID（角色权限变更后失效其权限缓存） */
    List<Long> selectUserIdsByRoleId(@Param("roleId") Long roleId);
}
