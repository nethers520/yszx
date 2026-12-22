# 学员端 API 请求封装

按业务模块拆分接口请求函数，与 `docs/design/04.API接口设计.md` 的 31 个学员端接口（S01～S31）一一对应，统一经由 `@/utils/request` 调用。

建议目录结构：

```text
api/
├── auth.ts          # C1 学员账号与认证（S01～S03）
├── profile.ts       # C8 个人信息（S04～S08）
├── home.ts          # C2 学员首页（S09）
├── learning.ts      # C3 学习路线与课程学习（S10～S14）
├── records.ts       # C7 学习记录（S15、S16）
├── practice.ts      # C4 刷题练习（S17～S20）
├── wrong.ts         # C5 错题本（S21～S23）
└── interview.ts     # C6 AI 面试（S24～S31）
```
