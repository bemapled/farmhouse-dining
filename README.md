# 🏡 农家乐订餐管理系统

> 一个面向农家乐场景的全栈订餐管理系统：顾客在线点餐、员工接单备餐、管理员统管菜品与经营数据。

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-6db33f?logo=springboot&logoColor=white)
![Vue](https://img.shields.io/badge/Vue-3-42b883?logo=vuedotjs&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-5-646cff?logo=vite&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8-4479a1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-7-dc382d?logo=redis&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## ✨ 项目简介

**农家乐订餐管理系统** 为农家乐餐厅提供完整的线上点餐闭环：

- **顾客**：浏览菜品 → 加入点餐清单 → 填写就餐信息提交预订 → 在"我的订单"中确认/取消订单 → 实时跟进订单状态（待确认 → 已确认 → 制作中 → 已完成）
- **员工**：在"订单处理"中接单确认、开始制作、完成出餐，厨房视图展示进行中的订单队列
- **管理员**：菜品增删改查、分类管理、订单处理、经营数据统计（营收趋势 / 菜品销量排行）

## 📸 页面一览

| 角色 | 核心页面 |
|------|---------|
| 通用 | 首页（轮播招牌菜 / 时令推荐）、菜品菜单（搜索 / 分类 / 排序 / 结算） |
| 顾客 | 我的订单（各状态页签 + 订单详情）、订单确认 / 取消 |
| 员工 | 订单处理（列表视图 + 厨房视图） |
| 管理员 | 菜品管理、分类管理、数据统计（看板 + 营收趋势 + 销量排行） |

## 🛠️ 技术栈

| 层次 | 技术 |
|------|------|
| 前端 | Vue 3 (Options API) · Vite 5 · Vue Router · Axios |
| 后端 | Spring Boot 3.2 · MyBatis-Plus · Spring Data Redis · JWT (jjwt) |
| 存储 | MySQL 8（业务数据）· Redis 7（购物车缓存） |
| 部署 | Nginx · Docker Compose · systemd |

## 🏗️ 项目结构

```
farmhouse-dining/
├── backend/                # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/java/com/farmhouse/
│       ├── controller/     # 接口层（用户/菜品/分类/订单/购物车/统计/厨房）
│       ├── service/        # 业务层
│       ├── mapper/         # MyBatis-Plus 数据访问
│       ├── entity/         # 实体
│       ├── config/         # 拦截器 / Jackson / Redis / 全局异常
│       └── dto/            # 通用返回结构
├── frontend/               # Vue 3 前端
│   ├── src/views/          # 页面（customer / staff / admin）
│   ├── src/router/         # 路由（含角色权限控制）
│   └── src/api/            # Axios 封装
├── deploy/                 # 在线部署包（Docker Compose / systemd / Nginx）
└── README.md
```

## 🚀 快速开始（本地开发）

### 前置要求

- JDK 17+ · Maven 3.6+ · Node.js 18+ · MySQL 8 · Redis 5+

### 第 1 步：初始化数据库

用 MySQL 客户端执行：

```
backend/src/main/resources/farmhouse_dining.sql
```

自动创建数据库 `farmhouse_dining`、全部数据表、种子菜品数据和 3 个测试账号。

### 第 2 步：配置数据库密码（已脱敏）

仓库配置**不含任何真实密码**，本地开发请新建 `backend/src/main/resources/application-local.yml`（已被 .gitignore 排除，不会提交）：

```yaml
spring:
  datasource:
    password: 你的MySQL密码
jwt:
  secret: 随便一串不少于32位的字符
```

启动时默认激活 `local` profile 自动读取该文件。服务器部署则改用环境变量（见下方"在线部署"）。

### 第 3 步：启动后端

1. IDEA 打开 `backend` 目录（Maven 项目）
2. 运行 `com.farmhouse.FarmhouseApplication`
3. 控制台出现 `Started FarmhouseApplication` 即成功（端口 8080）

### 第 4 步：启动前端

```bash
cd frontend
npm install          # 首次
npm run dev          # http://localhost:5173
```

### 第 5 步：访问与测试账号

浏览器打开 **http://localhost:5173**

| 角色 | 手机号 | 密码 |
|------|--------|------|
| 管理员 | 13800000001 | 123456 |
| 员工 | 13800000002 | 123456 |
| 顾客 | 13800000003 | 123456 |

## 🌐 在线部署

- **前端演示**（GitHub Pages）：https://bemapled.github.io/farmhouse-dining/
- **完整部署指南**：见 [`deploy/README.md`](deploy/README.md)，支持两种方式：
  - **Docker Compose 一键部署**（推荐）：MySQL + Redis + 后端 + Nginx 一条命令拉起
  - **systemd + Nginx 传统部署**：`deploy.sh` 一键脚本 + 服务单元 + 反向代理配置

后端环境变量：`DB_HOST` / `DB_PORT` / `DB_USERNAME` / `DB_PASSWORD` / `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` / `JWT_SECRET` / `SERVER_PORT`

## ⚙️ 核心业务流程

```
顾客选菜加购 → 填写就餐信息提交 → 订单【待确认】→ 顾客确认 → 【已确认】
                                                        → 员工开始制作 → 【制作中】
                                                        → 员工完成出餐 → 【已完成】
             →（顾客可取消，原因选项化）→【已取消】
```

## 📝 常见问题

1. **加购物车报"无法连接 Redis"** → 确认 Redis 已启动，本地无 Redis 可在 `deploy/README.md` 中看安装方式
2. **后端启动报 Access denied** → 检查 application-local.yml 中 MySQL 密码
3. **端口占用** → 改 `application.yml` 的 `server.port` 和 `frontend/vite.config.js` 的 `server.port`

## 📄 License

MIT License
