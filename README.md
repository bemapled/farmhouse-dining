# 农家乐订餐管理系统 — IDEA 运行指南

> 后端：SpringBoot 3.2 + 前端：Vue 3

---

## 📁 项目解压后的结构

```
farmhouse-dining/
├── backend/          ← IDEA 用 Maven 打开这个目录
│   ├── pom.xml
│   └── src/...
├── frontend/         ← IDEA 终端里 npm 启动
│   ├── package.json
│   └── src/...
└── README.md         ← 就这个文件
```

---

## 🚀 第一步：初始化数据库

打开你的 MySQL（Navicat / DataGrip / 命令行都行），运行 SQL 文件：

```
backend/src/main/resources/farmhouse_dining.sql
```

它会自动创建数据库 `farmhouse_dining`、6 张表、以及 3 个测试账号。

---

## 🚀 第二步：配置数据库密码

**仓库中的配置已脱敏**（不含任何真实密码），敏感值通过两种方式注入：

**方式 A（本地开发，默认）**：新建 `backend/src/main/resources/application-local.yml`（该文件已被 `.gitignore` 排除，不会提交），内容参考：

```yaml
spring:
  datasource:
    password: 你的MySQL密码
  data:
    redis:
      password:            # Redis 无密码则留空
jwt:
  secret: 随便一串不少于32位的字符
```

启动时默认激活 `local` profile（`spring.profiles.default: local`），自动读取该文件。

**方式 B（服务器部署 / 命令行）**：设置环境变量即可，无需改任何代码：

```bash
export DB_HOST=localhost        # 数据库地址
export DB_PORT=3306             # 数据库端口
export DB_USERNAME=root         # 数据库用户名
export DB_PASSWORD=你的密码      # 数据库密码
export REDIS_HOST=localhost
export REDIS_PASSWORD=          # Redis 密码
export JWT_SECRET=一串随机的长字符串   # JWT 签名密钥
```

如果你本机**没有装 Redis**，把 `CartServiceImpl.java` 里的 Redis 改成用数据库存储也行（后面有说明）。

---

## 🚀 第三步：IDEA 打开后端

1. 打开 IDEA → **File → Open**
2. 选择 `farmhouse-dining/backend` 文件夹（注意是 backend，不是 farmhouse-dining 根目录）
3. IDEA 会自动识别为 Maven 项目，等右下角进度条跑完
4. 找到 `FarmhouseApplication.java`（src → main → java → com → farmhouse → FarmhouseApplication）
5. 右键 → **Run 'FarmhouseApplication'**
6. 看到控制台输出 `农家乐订餐管理系统启动成功！` 就 OK 了

---

## 🚀 第四步：IDEA 启动前端

1. 在 IDEA 底部打开 **Terminal** 标签页
2. 进入前端目录：
   ```
   cd frontend
   ```
3. 安装依赖（只需第一次）：
   ```
   npm install
   ```
4. 启动：
   ```
   npm run dev
   ```
5. 看到 `http://localhost:5173` 就 OK 了

**或者**你也可以在 IDEA 外单独开一个终端 / cmd 窗口，进入 `frontend` 目录执行同样操作。

---

## 🚀 第五步：打开浏览器测试

浏览器访问：**http://localhost:5173**

| 角色 | 手机号 | 密码 |
|------|--------|------|
| 管理员 | 13800000001 | 123456 |
| 员工 | 13800000002 | 123456 |
| 顾客 | 13800000003 | 123456 |

---

## ⚠️ 常见问题

### 1. 本机没有安装 Redis？

两招解决：

**方法 A（推荐）：装一个**

https://github.com/tporadowski/redis/releases 下载 Redis-x64-5.0.14.1.msi，双击安装，一路下一步。

**方法 B：不用 Redis，购物车存数据库**

把 `backend/pom.xml` 里的 Redis 依赖删掉：

```xml
<!-- 删除这一段 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

然后把 `CartServiceImpl.java` 和 `RedisConfig.java` 删掉，购物车改用数据库表存储。

### 2. 端口被占用了？

如果 8080 或 5173 端口被占，改 `application.yml` 里的 `server.port` 和 `vite.config.js` 里的 `server.port`。

### 3. 后端启动报"Access denied for user"？

检查 `application.yml` 里的 MySQL 用户名和密码是否正确。

### 4. 前端启动报"npm 不是内部命令"？

你还没装 Node.js，去 https://nodejs.org 下载 LTS 版本，安装后重启 IDEA。

---

## 🌐 在线部署指南

想让别人通过网址直接访问，需要把**前端**（静态文件）和**后端**（Java 服务 + MySQL + Redis）都部署到服务器上。

### 1. 前端构建

```bash
cd frontend
npm install
npm run build        # 产物在 frontend/dist/
```

把 `dist/` 目录交给 Nginx / GitHub Pages / 任意静态托管即可。

### 2. 后端打包

```bash
cd backend
mvn clean package -DskipTests    # 产物在 backend/target/farmhouse-dining-1.0.0.jar
```

### 3. 服务器上部署（以 Linux + Nginx 为例）

```bash
# 安装 MySQL、Redis、Java 17 后：
# ① 导入数据库
mysql -uroot -p < farmhouse_dining.sql

# ② 设置环境变量并启动后端
export DB_PASSWORD=你的密码
export JWT_SECRET=一串随机的长字符串
nohup java -jar farmhouse-dining-1.0.0.jar --server.port=8080 &

# ③ Nginx 反向代理：静态文件 + /api 转发到 8080
server {
    listen 80;
    server_name your-domain.com;

    root /var/www/farmhouse/dist;      # 前端构建产物
    index index.html;

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
    location /images/ { proxy_pass http://127.0.0.1:8080; }   # 图片若由后端提供
}
```
