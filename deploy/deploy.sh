#!/usr/bin/env bash
# ============================================================
# deploy.sh — 农家乐后端一键部署脚本（传统 systemd 方式）
# 适用：Ubuntu 20.04+ / Debian 11+ 云服务器（2核2G 即可）
# 用法：bash deploy.sh   （需 root 或 sudo）
# ============================================================
set -euo pipefail

APP_NAME="farmhouse-dining"
APP_DIR="/opt/farmhouse"
JAR_URL=""   # 可选：jar 下载地址（如 https://你的域名/farmhouse-dining.jar）

echo "===== 1/6 安装依赖（JDK17 + Nginx）====="
apt-get update -y
apt-get install -y openjdk-17-jre-headless nginx

echo "===== 2/6 创建运行目录与用户 ====="
id -u farmhouse &>/dev/null || useradd -r -s /usr/sbin/nologin farmhouse
mkdir -p "$APP_DIR" /var/www/farmhouse
chown farmhouse:farmhouse "$APP_DIR"

echo "===== 3/6 部署 jar 包 ====="
if [ -f ./farmhouse-dining-1.0.0.jar ]; then
    cp ./farmhouse-dining-1.0.0.jar "$APP_DIR/"
elif [ -n "$JAR_URL" ]; then
    wget -q -O "$APP_DIR/farmhouse-dining-1.0.0.jar" "$JAR_URL"
else
    echo "❌ 未找到 jar 包。请先在本机执行: cd backend && mvn clean package -DskipTests"
    echo "   然后把 backend/target/farmhouse-dining-1.0.0.jar 上传到本目录，或设置 JAR_URL"
    exit 1
fi

echo "===== 4/6 配置环境变量 ====="
if [ ! -f /etc/farmhouse.env ]; then
    cat > /etc/farmhouse.env <<'EOF'
# 请改成你的真实值（生产环境务必使用强密码！）
DB_HOST=127.0.0.1
DB_PORT=3306
DB_USERNAME=root
DB_PASSWORD=CHANGE_ME
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_PASSWORD=
JWT_SECRET=CHANGE_ME_TO_A_LONG_RANDOM_STRING_AT_LEAST_32_CHARS
EOF
    chmod 600 /etc/farmhouse.env
    echo "⚠️  已生成 /etc/farmhouse.env，请编辑修改里面的数据库密码和 JWT_SECRET 后重新运行"
    exit 1
fi
echo "✓ /etc/farmhouse.env 已存在"

echo "===== 5/6 安装 systemd 服务 ====="
cp farmhouse.service /etc/systemd/system/
systemctl daemon-reload
systemctl enable farmhouse
systemctl restart farmhouse
sleep 5
systemctl status farmhouse --no-pager | head -5 || true

echo "===== 6/6 配置 Nginx ====="
sed -i "s/server_name your-domain.com;/server_name $(hostname -I | awk '{print $1}');/" nginx.conf
cp nginx.conf /etc/nginx/conf.d/farmhouse.conf
nginx -t && systemctl reload nginx

echo ""
echo "✅ 部署完成！"
echo "  前端静态文件请上传到 /var/www/farmhouse/dist"
echo "  （在本机 frontend/ 目录执行 npm run build，然后 scp -r dist 到服务器）"
echo "  访问: http://$(hostname -I | awk '{print $1}')"
echo ""
echo "  常用命令："
echo "    sudo systemctl status farmhouse    # 查看后端状态"
echo "    sudo journalctl -u farmhouse -f    # 查看后端日志"
echo "    sudo systemctl restart farmhouse   # 重启后端"
