package com.yunshu.zhixue.modules.content.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 学习路线详情（A19～A21 响应对象 RouteAdminDetail）：在 RouteAdminItem 基础上增加有序课程列表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RouteAdminDetailVO extends RouteAdminItemVO {

    /** 路线内课程（按路线内顺序） */
    private List<RouteCourseItemVO> courses;
}
