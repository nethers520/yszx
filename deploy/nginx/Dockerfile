# ============================================================================
# 云枢智学 · Nginx 统一入口镜像（多阶段构建）
# 阶段一：构建学员端与管理后台两个 SPA；阶段二：Nginx 托管静态资源并反向代理 /api 与 /uploads
# 构建上下文：仓库根目录（docker compose 中 context: ..）
# ============================================================================

FROM node:20-alpine AS build
WORKDIR /build

RUN corepack enable && corepack prepare pnpm@9.15.9 --activate

# 先安装依赖，利用 Docker 层缓存
COPY frontend/package.json frontend/pnpm-workspace.yaml frontend/pnpm-lock.yaml ./
COPY frontend/student-web/package.json ./student-web/package.json
COPY frontend/admin-web/package.json ./admin-web/package.json
RUN pnpm install --frozen-lockfile

COPY frontend/ ./
RUN pnpm build

# ---------- 运行阶段 ----------
FROM nginx:1.25-alpine
COPY --from=build /build/student-web/dist /usr/share/nginx/html/student
COPY --from=build /build/admin-web/dist /usr/share/nginx/html/admin
# 官方镜像启动时用环境变量渲染模板到 /etc/nginx/conf.d/default.conf
COPY deploy/nginx/default.conf.template /etc/nginx/templates/default.conf.template
EXPOSE 80
