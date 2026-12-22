# 云枢智学

学员在线学习、刷题与 AI 面试平台（单机构自营、完全免费）。本仓库采用 **Monorepo** 组织：后端、学员端、管理后台、部署编排与设计文档统一管理。

## 技术栈

| 端 | 技术选型 |
|---|---|
| 后端 | Java 17 · Spring Boot 3.3 · Spring Security 6 + JWT + Redis 会话 · MyBatis-Plus 3.5 · MySQL 8 · Redis 7 · MinIO · springdoc-openapi · Maven |
| 部署中间件 | MySQL 8.4 LTS · Redis 7.4 · MinIO · Nginx 1.25 |
| 学员端（student-web） | Vue 3 · TypeScript · Vite · Vue Router 4 · Pinia · Element Plus · Axios |
| 管理后台（admin-web） | Vue 3 · TypeScript · Vite · Vue Router 4 · Pinia · Element Plus · ECharts · Axios |
| 部署 | Nginx 1.25 · Docker · Docker Compose（nginx / backend / mysql / redis / minio） |

设计基线见 [docs/design/](docs/design/)：
- [01.功能模块梳理.md](docs/design/01.功能模块梳理.md)
- [02.整体架构设计.md](docs/design/02.整体架构设计.md)
- [03.数据库设计.md](docs/design/03.数据库设计.md)
- [04.API接口设计.md](docs/design/04.API接口设计.md)
- [05.设计方案评审结果.md](docs/design/05.设计方案评审结果.md)
- 数据库脚本：[scripts/sql/schema.sql](scripts/sql/schema.sql)（26 张表 + 权限点 / 内置角色初始化数据）
- 规范：[docs/rules/database-rules.md](docs/rules/database-rules.md)、[docs/rules/api-rules.md](docs/rules/api-rules.md)
- 交互原型：[prototype/index.html](prototype/index.html)（视觉与交互参照，不参与构建）

## 目录结构

```text
云枢智学/
├── backend/                        # Spring Boot 后端（模块化单体）
│   ├── pom.xml / Dockerfile
│   └── src/main/java/com/yunshu/zhixue/
│       ├── YunshuZhixueApplication.java
│       ├── common/                 # 统一响应、错误码、业务异常、全局异常处理、枚举、工具类
│       ├── config/                 # Jackson、MyBatis-Plus、异步线程池、OpenAPI、Web、配置属性
│       ├── security/               # JWT、Redis 会话、双端认证域隔离、权限点校验
│       ├── modules/                # 业务模块包（student / home / learning / practice /
│       │                           #   interview / content / questionbank / studentadmin /
│       │                           #   system / dashboard / ai）
│       └── support/                # 公共支撑组件（storage 已实现，audit / contentguard / stats 待开发）
├── frontend/
│   ├── student-web/                # 学员端 SPA（部署于 /）
│   └── admin-web/                  # 管理后台 SPA（部署于 /admin/）
├── deploy/                         # Docker Compose、Nginx 配置模板、.env.example、部署说明
├── docs/                           # 需求、设计、规范文档
├── prototype/                      # 交互原型（参照物）
└── scripts/sql/schema.sql          # 数据库建表与初始化脚本
```

## 基础工程已完成的内容

**后端**
- Maven 工程与启动类；`dev` / `prod` 双环境配置，敏感项全部由环境变量注入；
- 统一响应 `ApiResponse<T>`、分页 `PageResult<T>`、46 个业务错误码 `ErrorCode`、`BizException`、全局异常处理；
- JSON 约定：包装类型 `Long`（ID）统一序列化为字符串，时间点统一 UTC ISO-8601 毫秒格式；
- 安全：JWT 签发与解析、Redis 会话管理（支持单会话退出与按账号全部会话失效）、双端认证域隔离（`ROLE_STUDENT` / `ROLE_ADMIN`）、接口权限点校验（`@PreAuthorize("hasAuthority('subject:add')")`）与 `AdminPermissionProvider` 扩展点、BCrypt 密码编码器；
- 持久层：MyBatis-Plus 分页插件、`@Mapper` 自动扫描、MySQL UTC 会话时区；
- 异步评分线程池 `aiScoringExecutor`、定时任务支持、OpenAPI 文档；
- S2 文件存储适配层：`FileStorage` 接口 + MinIO 默认实现（自动建桶与匿名只读策略）+ 本地磁盘备选实现，统一校验扩展名 / Content-Type / 文件头魔数 / ≤2MB；
- 模板目录：`resources/mapper`、`resources/prompts`、`resources/db`；
- 单元测试：JWT、分页、图片存储校验（16 个用例）。

**前端（两个 SPA 结构一致）**
- Vite + Vue 3 + TypeScript + Pinia + Vue Router + Element Plus + Axios 工程；
- 统一请求封装 `utils/request.ts`（注入 Token、解包统一响应、`ApiError`、401 自动清理登录态并跳转登录页、可关闭的全局错误提示）；
- 登录态 Store（本地持久化）；学员端顶部导航布局 / 管理后台侧边菜单布局；
- 路由表与导航守卫：学员端登录守卫；管理后台按权限点控制路由访问（`meta.permission`）、`v-perm` 按钮权限指令、按权限过滤的侧边菜单；
- 页面占位视图（覆盖设计文档 4.2 节全部页面清单）、分页 / 格式化等组合式工具；
- 原型主题变量（主色 `#4f46e5` 等）统一写入全局样式，并映射到 Element Plus 主题变量。

**部署**
- `deploy/docker-compose.yml`：nginx / backend / mysql / redis / minio 五服务编排，MySQL 首次启动自动执行 `scripts/sql/schema.sql`；
- `deploy/nginx/`：多阶段构建镜像（构建两个前端 → Nginx 托管），`/` 学员端、`/admin/` 管理后台、`/api/` 反代后端、`/uploads/` 反代 MinIO；
- `deploy/.env.example` 环境变量模板与 `deploy/README.md` 部署说明。

## 本地开发

### 前置要求

- JDK 17、Maven 3.9+
- Node.js 20+、pnpm 9（`npm i -g pnpm@9`）
- MySQL 8、Redis 7、MinIO（或使用 Docker 启动，见下）

### 启动后端

```bash
# 1）准备数据库：执行建表脚本（库名 yszx），并创建 yszx 账号并授予 yszx.* 权限
mysql -uroot -p < scripts/sql/schema.sql

# 2）配置本地连接信息（已被 .gitignore 忽略，不会提交）
cd backend
cp .env.local.example .env.local    # 填写 MySQL / Redis / MinIO 连接参数，application-dev.yml 会自动加载
#    首次启动且 admin_users 表为空时，会按 INIT_ADMIN_ACCOUNT / INIT_ADMIN_PASSWORD 自动创建初始超级管理员

# 3）启动（默认 dev 配置）
mvn spring-boot:run
# 若在 Windows 中文路径下 spring-boot:run 报"找不到或无法加载主类"，可改为打包后运行：
# mvn -DskipTests package && java -jar target/yunshu-zhixue-backend.jar --spring.profiles.active=dev
```

- 没有 MinIO 时，可在 `.env.local` 中设置 `STORAGE_TYPE=local` 使用本地磁盘存储（`./data/uploads`，通过 `/uploads/**` 访问）；
- 健康检查：`http://localhost:8080/actuator/health`；
- 接口文档（dev 开启）：`http://localhost:8080/swagger-ui.html`。

### 启动前端

```bash
cd frontend
pnpm install
pnpm dev:student    # http://localhost:5173  （/api 代理到后端 8080；/uploads 代理到 MinIO 存储桶）
pnpm dev:admin      # http://localhost:5174/admin/
```

### 构建与测试

```bash
cd backend && mvn test            # 后端单元测试
cd frontend && pnpm -r build      # 两个前端类型检查 + 生产构建
```

### Docker 一键部署

```bash
cd deploy
cp .env.example .env    # 修改所有 change-me 占位值
docker compose up -d --build
```

详见 [deploy/README.md](deploy/README.md)。

## 后续开发须知

- 模块边界：`modules/*` 按第一阶段模块划分（见 `02.整体架构设计.md` 3.7 节），模块间只通过 Service 接口调用，禁止跨模块直接使用对方 Mapper；Mapper 接口使用 `@Mapper` 注解。
- 接口约定：统一返回 `ApiResponse`（成功 `code=OK`，失败为 `ErrorCode` 枚举名）；分页返回 `PageResult`；接口路径前缀 `/api/student/**`、`/api/admin/**`；后台接口使用 `@PreAuthorize("hasAuthority('权限点编码')")`。
- ID 与计数：主键 / 关联 ID 使用包装类型 `Long`（JSON 输出为字符串）；计数使用 `Integer` 或基本类型 `long`（JSON 保持数字）。
- 时间：数据库存 UTC（`DATETIME(3)`），实体使用 `LocalDateTime`，JSON 输出 UTC ISO-8601 毫秒格式。
- 密码：统一使用 `PasswordEncoder`（BCrypt），响应不得返回密码哈希。
- 前端：页面统一使用 `<script setup lang="ts">`；接口请求封装在 `src/api/*` 并通过 `request` 调用；权限点仅用于前端显隐与导航，接口权限由后端强制校验。
