package com.yunshu.zhixue.modules.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshu.zhixue.modules.content.entity.CourseSubject;
import org.apache.ibatis.annotations.Mapper;

/**
 * 课程-学科关联 Mapper。
 */
@Mapper
public interface CourseSubjectMapper extends BaseMapper<CourseSubject> {
}
