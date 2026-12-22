# 数据库脚本说明

数据库建表与初始化脚本的唯一基线为 `scripts/sql/schema.sql`（与 `docs/design/03.数据库设计.md` 保持一致，已冻结）。

- Docker 部署：`deploy/docker-compose.yml` 将 `scripts/sql/schema.sql` 挂载到 MySQL 容器 `/docker-entrypoint-initdb.d/` 自动执行；
- 本地开发：可直接执行 `scripts/sql/schema.sql` 建库建表（库名 `yszx`）。

后续如需版本化迁移脚本，在此目录按 `V{版本}__{说明}.sql` 命名补充，并同步更新设计文档。
