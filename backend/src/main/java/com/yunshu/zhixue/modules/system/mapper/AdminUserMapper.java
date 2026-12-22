package com.yunshu.zhixue.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.system.entity.AdminUser;
import com.yunshu.zhixue.modules.system.vo.AdminRoleVO;
import com.yunshu.zhixue.modules.system.vo.UserRoleRefVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 系统用户 Mapper（admin_users 及角色 / 权限关联查询，具体 SQL 见 mapper/system/AdminUserMapper.xml）。
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {

    /** 查询系统用户绑定的角色（按角色 ID 升序） */
    List<AdminRoleVO> selectRolesByUserId(@Param("userId") Long userId);

    /** 批量查询多个系统用户绑定的角色（列表页一次查询，避免 N+1） */
    List<UserRoleRefVO> selectRolesByUserIds(@Param("userIds") Collection<Long> userIds);

    /** 查询系统用户的全部权限点编码（多角色权限并集，按权限点排序号升序） */
    List<String> selectPermissionCodesByUserId(@Param("userId") Long userId);
}
