# MyBatis XML Mapper 目录

按业务模块划分子目录存放复杂查询 / 聚合统计 SQL，例如：

```text
mapper/
├── learning/LearningRouteMapper.xml
├── practice/PracticeMapper.xml
├── interview/InterviewMapper.xml
├── dashboard/DashboardMapper.xml
└── ...
```

约定：

- 与 Java Mapper 接口（`@Mapper`）的包路径 + 方法名一一对应（`namespace` = 接口全限定名）；
- SQL 参数统一使用 `#{}` 预编译绑定，禁止字符串拼接；`${}` 仅用于受控白名单场景；
- 统计口径统一由 S6（`support/stats`）在 SQL / Service 中收敛实现，不分散在页面接口。
