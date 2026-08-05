# 农家乐订餐管理系统 — 在线部署指南

> 目标：让其他人通过 **http://你的服务器IP** 直接访问网站，无需在本机启动任何服务。

---

## 整体架构

```
浏览器 ──> Nginx (80端口)
              ├── /            → 前端静态文件（frontend/dist 构建产物）
              ├── /api/*       → 转发到 SpringBoot 后端 (8080)
              └── /upload/*    → 转发到后端的文件上传资源

后端(SpringBoot jar) ──> MySQL (数据库) + Redis (购物车缓存)
```

---

## 方式一：Docker Compose 一键部署（推荐，最快）

需要服务器上已安装 Docker（`curl -fsSL https://get.docker.com | sh`）。

```bash
# 1. 在本地构建后端镜像
cd backend
docker build -f ../deploy/Dockerfile -t farmhouse-backend .

# 2. 把整个项目传到服务器（或服务器上直接 git clone）
git clone https://github.com/bemapled/farmhouse-dining.git
cd farmhouse-dining

# 3. 构建前端
cd frontend && npm install && npm run build && cd ..

# 4. 修改 compose 里的数据库密码环境变量
vim deploy/docker-compose.yml   # 改 DB_PASSWORD 和 JWT_SECRET

# 5. 启动（MySQL 会自动导入 farmhouse_dining.sql 种子数据）
cd deploy
docker compose up -d

# 6. 完成！浏览器访问 http://服务器IP
```

常用命令：
```bash
docker compose ps              # 查看容器状态
docker compose logs -f backend # 查看后端日志
docker compose down            # 停止
```

---

## 方式二：传统 systemd + Nginx 部署

```bash
# 1. 上传部署包到服务器，并放入后端 jar
cd backend && mvn clean package -DskipTests
#    然后把 backend/target/farmhouse-dining-1.0.0.jar 传到服务器

# 2. 服务器上执行一键脚本（Ubuntu/Debian）
bash deploy.sh

# 3. 按提示编辑 /etc/farmhouse.env，填数据库密码和 JWT_SECRET
vim /etc/farmhouse.env
systemctl restart farmhouse

# 4. 上传前端构建产物
cd frontend && npm run build
scp -r dist/* root@服务器IP:/var/www/farmhouse/dist/

# 5. 完成！浏览器访问 http://服务器IP
```

---

## 服务器上需要预装什么

| 组件 | 版本要求 | 说明 |
|------|---------|------|
| JDK | 17+ | 运行后端 jar |
| MySQL | 8.x | 数据库，导入 `backend/src/main/resources/farmhouse_dining.sql` |
| Redis | 5+ | 购物车缓存，无密码启动即可（或设置 REDIS_PASSWORD） |
| Nginx | 1.2x | 静态文件 + 反向代理 |

> 云服务器选购建议：腾讯云/阿里云 **轻量应用服务器 2核2G** 即可（约 ¥50-100/月），
> 系统选 Ubuntu 22.04。记得在**安全组/防火墙**放行 80 端口。
> 如果购买时已有 MySQL/Redis 应用镜像，直接用即可。

---

## 环境变量说明（后端）

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `DB_HOST` | localhost | MySQL 地址 |
| `DB_PORT` | 3306 | MySQL 端口 |
| `DB_USERNAME` | root | MySQL 用户名 |
| `DB_PASSWORD` | （必填） | MySQL 密码 |
| `REDIS_HOST` | localhost | Redis 地址 |
| `REDIS_PORT` | 6379 | Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 密码 |
| `JWT_SECRET` | （必填） | JWT 签名密钥，至少 32 位随机字符串 |
| `SERVER_PORT` | 8080 | 后端服务端口 |

---

## 常见问题

**Q: 页面能打开但登录报错？**
后端没连上数据库。检查 `docker compose logs backend` 或 `journalctl -u farmhouse -f` 里的报错，确认 MySQL 密码与 /etc/farmhouse.env（或 compose 环境变量）一致。

**Q: 加购物车报"无法连接 Redis"？**
Redis 没启动或地址不对。确认 `REDIS_HOST/REDIS_PORT` 配置正确。

**Q: 菜品图片不显示？**
图片在前端 dist 里，确认 dist 已完整上传（包含 images/ 目录）。Nginx 的 `/images/` 走静态即可，无需代理。

**Q: 想让别人用域名访问？**
买域名后，DNS 解析到服务器 IP，把 nginx.conf 里 `server_name` 改成你的域名，并配置 HTTPS（可用 certbot 免费签发证书）。
