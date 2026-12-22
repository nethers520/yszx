package com.yunshu.zhixue.modules.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.system.entity.Role;
import com.yunshu.zhixue.modules.system.vo.RolePermissionCodeVO;
import com.yunshu.zhixue.modules.system.vo.RoleUserCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 角色 Mapper（roles 及角色权限关联查询，具体 SQL 见 mapper/system/RoleMapper.xml）。
 */
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

    /** 批量统计多个角色绑定的系统用户数（一次查询，避免 N+1） */
    List<RoleUserCountVO> selectUserCountsByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    /** 批量查询多个角色已配置的权限点编码（按权限点排序号升序） */
    List<RolePermissionCodeVO> selectPermissionCodesByRoleIds(@Param("roleIds") Collection<Long> roleIds);
}
