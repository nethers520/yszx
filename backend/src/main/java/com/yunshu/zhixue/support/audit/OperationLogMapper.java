package com.yunshu.zhixue.support.audit;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志 Mapper（operation_logs）。
 */
@Mapper
public interface OperationLogMapper extends BaseMapper<OperationLog> {
}
