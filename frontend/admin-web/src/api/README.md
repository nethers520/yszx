# 管理后台 API 请求封装

按后台模块拆分接口请求函数，与 `docs/design/04.API接口设计.md` 的 61 个管理后台接口（A01～A61）一一对应，统一经由 `@/utils/request` 调用。

建议目录结构：

```text
api/
├── auth.ts             # B1 后台认证（A01～A03）
├── dashboard.ts        # B2 数据看板（A04、A05）
├── file.ts             # S2 图片上传（A06）
├── subject.ts          # B3 学科与阶段（A07～A17）
├── route.ts            # B4 学习路线（A18～A24）
├── course.ts           # B5 B 站课程库（A25～A30）
├── question.ts         # B6 刷题题库（A31～A36）
├── interviewQuestion.ts# B7 面试题库（A37～A42）
├── student.ts          # B8 学员管理（A43～A48）
├── systemUser.ts       # B9 系统用户（A49～A54）
├── role.ts             # B10 角色与权限（A55～A60）
└── operationLog.ts     # B11 操作日志（A61）
```
