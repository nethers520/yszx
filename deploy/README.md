# 部署说明（Docker Compose 单机部署）

## 1. 服务组成

| 服务 | 镜像 / 构建 | 说明 |
|---|---|---|
| `nginx` | `deploy/nginx/Dockerfile` 构建 | 唯一对外入口：`/` 学员端、`/admin/` 管理后台、`/api/` 反向代理后端、`/uploads/` 反向代理 MinIO |
| `backend` | `backend/Dockerfile` 构建 | Spring Boot 3 后端，`prod` 配置，健康检查 `/actuator/health` |
| `mysql` | `mysql:8.4`（MySQL 8 LTS） | 首次启动自动执行 `scripts/sql/schema.sql`（建库 `yszx`、26 张表、权限点与内置角色初始化数据） |
| `redis` | `redis:7.4-alpine` | 登录会话 / 权限缓存 / 后续的看板缓存与锁，开启 AOF 持久化 |
| `minio` | `pgsty/minio:RELEASE.2026-08-04T00-00-00Z` | 对象存储（头像、封面、题目配图）；桶由后端首次写入时自动创建并设为匿名只读 |

数据卷：`mysql-data`、`redis-data`、`minio-data`。MySQL / Redis / MinIO 端口默认不发布到宿主机，只通过内部网络 `yszx-net` 访问。

## 2. 首次部署步骤

```bash
cd deploy
cp .env.example .env
# 编辑 .env：修改所有 change-me 占位值（数据库密码、Redis 密码、MinIO 密钥、JWT_SECRET、大模型配置等）
docker compose up -d --build
docker compose ps
```

访问：

- 学员端：`http://<主机地址>/`（默认 `HTTP_PORT=80`）
- 管理后台：`http://<主机地址>/admin/`
- 健康检查（容器内部）：`http://backend:8080/actuator/health`

> 初始超级管理员账号：后端首次启动时若 `admin_users` 表为空，会按 `.env` 中的 `INIT_ADMIN_ACCOUNT` / `INIT_ADMIN_PASSWORD` 自动创建内置超级管理员（密码经 BCrypt 加密写入）；账号已存在时不会重复创建或覆盖密码。

## 3. 常用运维命令

```bash
docker compose logs -f backend      # 查看后端日志
docker compose ps                   # 查看服务状态
docker compose restart backend      # 重启单个服务
docker compose down                 # 停止并移除容器（保留数据卷）
docker compose down -v              # 停止并删除数据卷（会清空所有数据，谨慎使用）
```

## 4. 重建某个前端 / 后端镜像

```bash
# 仅重新构建并启动后端（修改后端代码后）
docker compose up -d --build backend

# 仅重新构建并启动 Nginx（修改前端代码或 nginx 配置模板后）
docker compose up -d --build nginx
```

## 5. 环境变量说明

全部变量见 `deploy/.env.example`：

- `HTTP_PORT`：Nginx 对外端口；
- `MYSQL_ROOT_PASSWORD` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD`：MySQL 初始账号与应用连接；
- `REDIS_PASSWORD`：Redis 访问密码；
- `JWT_SECRET`（至少 32 字节）/ `JWT_EXPIRE_MINUTES`：JWT 签名密钥与有效期；
- `INIT_ADMIN_ACCOUNT` / `INIT_ADMIN_PASSWORD` / `INIT_ADMIN_NAME`：初始超级管理员账号（仅 `admin_users` 表为空时创建）；
- `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` / `MINIO_BUCKET`：MinIO 凭证与存储桶；
- `AI_BASE_URL` / `AI_API_KEY` / `AI_MODEL` 及超时重试参数：大模型接入配置，密钥仅保存在服务端；
- `MYSQL_IMAGE` / `REDIS_IMAGE` / `MINIO_IMAGE`（可选）：镜像覆盖，离线环境可使用本地已有镜像。

## 6. 本地开发（不使用 Docker 跑后端 / 前端）

```bash
# 1）启动中间件（可只用 compose 起 mysql / redis / minio）
cd deploy && docker compose up -d mysql redis minio

# 2）启动后端（默认 dev 配置，连接宿主机 localhost:3306 / 6379 / 9000；中间件端口需映射到宿主机）
cd backend && mvn spring-boot:run

# 3）启动两个前端（Vite 代理 /api、/uploads 到 http://localhost:8080）
cd frontend
pnpm install
pnpm dev:student   # http://localhost:5173
pnpm dev:admin     # http://localhost:5174/admin/
```

如本机没有 MinIO，可让后端使用本地磁盘存储：启动后端时设置环境变量 `STORAGE_TYPE=local`。
