---
name: linux-deployment-guide
version: 1.0.0
supported_distros:
  - name: Ubuntu
    versions: ["20.04", "22.04", "24.04"]
  - name: CentOS
    versions: ["7", "8", "9"]
  - name: Debian
    versions: ["11", "12"]
  - name: Alpine
    versions: ["3.18", "3.19"]
---

# Dev-Team Skill Linux 部署完整指南

## 目录

1. [系统要求](#1-系统要求)
2. [快速安装](#2-快速安装)
3. [详细安装步骤](#3-详细安装步骤)
4. [服务配置](#4-服务配置)
5. [可视化系统部署](#5-可视化系统部署)
6. [安全配置](#6-安全配置)
7. [性能调优](#7-性能调优)
8. [常见问题排查](#8-常见问题排查)
9. [维护与监控](#9-维护与监控)
10. [附录](#10-附录)

---

## 1. 系统要求

### 1.1 硬件要求

| 项目 | 最低配置 | 推荐配置 |
|------|---------|---------|
| CPU | 2核 | 4核+ |
| 内存 | 4GB | 8GB+ |
| 存储 | 10GB | 50GB+ |
| 网络 | 10Mbps | 100Mbps+ |

### 1.2 软件要求

| 组件 | 版本要求 | 用途 |
|------|---------|------|
| Node.js | v18 LTS+ | Agent 运行环境 |
| PostgreSQL | 14+ | 状态持久化 |
| Redis | 6+ | 实时缓存/消息队列 |
| Nginx | 1.18+ | 反向代理 |
| Docker | 20.10+ | 容器化部署（可选） |

### 1.3 支持的 Linux 发行版

```bash
# Ubuntu
Ubuntu 20.04 LTS (Focal)
Ubuntu 22.04 LTS (Jammy)
Ubuntu 24.04 LTS (Noble)

# CentOS / RHEL
CentOS 7
CentOS 8 / 9
RHEL 8 / 9

# Debian
Debian 11 (Bullseye)
Debian 12 (Bookworm)

# Alpine
Alpine 3.18
Alpine 3.19
```

---

## 2. 快速安装

### 2.1 一键安装脚本

```bash
# Ubuntu / Debian
curl -fsSL https://get.dev-team.sh | bash

# CentOS / RHEL
curl -fsSL https://get.dev-team.sh | bash -s -- --rpm

# Alpine
curl -fsSL https://get.dev-team.sh | bash -s -- --alpine
```

### 2.2 手动验证安装

```bash
# 检查服务状态
dev-team status

# 检查 Agent 状态
dev-team agents --list

# 启动可视化页面
dev-team visualizer --port 3000

# 访问 http://localhost:3000 查看仪表盘
```

---

## 3. 详细安装步骤

### 3.1 系统依赖安装

#### Ubuntu / Debian

```bash
# 更新系统
sudo apt-get update && sudo apt-get upgrade -y

# 安装 Node.js 18 LTS
curl -fsSL https://deb.nodesource.com/setup_18.x | sudo -E bash -
sudo apt-get install -y nodejs

# 安装 PostgreSQL 14
sudo apt-get install -y postgresql-14 postgresql-contrib-14

# 安装 Redis
sudo apt-get install -y redis-server

# 安装 Nginx
sudo apt-get install -y nginx

# 安装其他依赖
sudo apt-get install -y git curl wget build-essential
```

#### CentOS / RHEL

```bash
# 更新系统
sudo yum update -y

# 安装 Node.js 18 LTS
curl -fsSL https://rpm.nodesource.com/setup_18.x | sudo bash -
sudo yum install -y nodejs

# 安装 PostgreSQL 14
sudo yum install -y postgresql14-server postgresql14-contrib
sudo postgresql-14-setup initdb
sudo systemctl enable postgresql-14
sudo systemctl start postgresql-14

# 安装 Redis
sudo yum install -y redis
sudo systemctl enable redis
sudo systemctl start redis

# 安装 Nginx
sudo yum install -y nginx
sudo systemctl enable nginx
sudo systemctl start nginx

# 安装其他依赖
sudo yum install -y git curl wget gcc make
```

#### Alpine

```bash
# 更新系统
apk update && apk upgrade

# 安装 Node.js
apk add nodejs npm

# 安装 PostgreSQL
apk add postgresql postgresql-contrib
# 初始化数据库
initdb -D /var/lib/postgresql/data
# 启动服务
rc-service postgresql start

# 安装 Redis
apk add redis
rc-service redis start

# 安装 Nginx
apk add nginx
rc-service nginx start

# 安装其他依赖
apk add git curl wget bash
```

### 3.2 安装 Dev-Team Core

```bash
# 克隆仓库
git clone https://github.com/your-org/dev-team-skill.git
cd dev-team-skill

# 安装依赖
npm install

# 构建项目
npm run build

# 安装 CLI
npm link
```

### 3.3 PostgreSQL 配置

```bash
# 创建数据库和用户
# ⚠️ 安全警告：请勿在配置文件中使用明文密码！
# 正确做法：使用环境变量引用，如 ${DB_PASSWORD}
sudo -u postgres psql <<EOF
CREATE DATABASE dev_team;
CREATE USER dev_team_user WITH ENCRYPTED PASSWORD '${DB_PASSWORD}';
GRANT ALL PRIVILEGES ON DATABASE dev_team TO dev_team_user;
EOF

# 环境变量设置方式（推荐）：
# export DB_PASSWORD="$(openssl rand -base64 32)"  # 生成随机密码
# 或从安全存储读取：export DB_PASSWORD="$(cat /opt/dev-team/secrets/db/password)"

# 配置连接权限 (编辑 pg_hba.conf)
sudo vim /etc/postgresql/14/main/pg_hba.conf
# 添加:
# host    dev_team    dev_team_user    127.0.0.1/32    md5

# 重启 PostgreSQL
sudo systemctl restart postgresql
```

### 3.4 Redis 配置

```bash
# 配置 Redis (编辑 redis.conf)
sudo vim /etc/redis/redis.conf

# 设置密码
requirepass your_redis_password

# 设置最大内存
maxmemory 2gb
maxmemory-policy allkeys-lru

# 重启 Redis
sudo systemctl restart redis
```

### 3.5 环境变量配置

```bash
# 创建配置文件
sudo mkdir -p /etc/dev-team
# ⚠️ 安全警告：请勿在配置文件中硬编码密码！
# 所有密码应通过环境变量设置，并在 /opt/dev-team/secrets/ 目录中安全存储
sudo vim /etc/dev-team/config.env

# 配置内容（使用环境变量引用）:
NODE_ENV=production
DB_HOST=127.0.0.1
DB_PORT=5432
DB_NAME=dev_team
DB_USER=dev_team_user
DB_PASSWORD=${DB_PASSWORD}          # 从环境变量读取
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_PASSWORD=${REDIS_PASSWORD}    # 从环境变量读取
VISUALIZER_PORT=3000
LOG_LEVEL=info

# 密码设置方式（推荐）：
# 方法1: 从安全文件读取
#   export DB_PASSWORD=$(cat /opt/dev-team/secrets/db/password)
#   export REDIS_PASSWORD=$(cat /opt/dev-team/secrets/redis/password)
# 方法2: 使用 openssl 生成随机密码并存储
#   DB_PASS=$(openssl rand -base64 32) && echo "$DB_PASS" > /opt/dev-team/secrets/db/password
# 方法3: 使用 vault 等密钥管理服务
#   export DB_PASSWORD=$(vault read -field=password secret/dev-team/db)
```

---

## 4. 服务配置

### 4.1 Systemd 服务文件

```bash
# 创建服务文件
sudo vim /etc/systemd/system/dev-team.service
```

```ini
[Unit]
Description=Dev-Team Agent Service
After=network.target postgresql.service redis.service

[Service]
Type=simple
User=dev-team
Group=dev-team
WorkingDirectory=/opt/dev-team
EnvironmentFile=/etc/dev-team/config.env
ExecStart=/usr/bin/node /opt/dev-team/dist/server.js
Restart=on-failure
RestartSec=10
StandardOutput=syslog
StandardError=syslog
SyslogIdentifier=dev-team

# 安全限制
LimitNOFILE=65536
MemoryLimit=4G
CPUQuota=200%

[Install]
WantedBy=multi-user.target
```

### 4.2 启用并启动服务

```bash
# 创建服务用户
sudo useradd -r -s /bin/false dev-team
sudo chown -R dev-team:dev-team /opt/dev-team

# 启用服务
sudo systemctl daemon-reload
sudo systemctl enable dev-team
sudo systemctl start dev-team

# 检查状态
sudo systemctl status dev-team
```

### 4.3 日志配置

```bash
# 创建日志目录
sudo mkdir -p /var/log/dev-team
sudo chown dev-team:dev-team /var/log/dev-team

# 配置 logrotate
sudo vim /etc/logrotate.d/dev-team
```

```
/var/log/dev-team/*.log {
    daily
    rotate 30
    compress
    delaycompress
    missingok
    notifempty
    create 0640 dev-team dev-team
    sharedscripts
    postrotate
        systemctl reload dev-team > /dev/null 2>&1 || true
    endscript
}
```

---

## 5. 可视化系统部署

### 5.1 前端构建

```bash
# 进入可视化目录
cd /opt/dev-team/visualizer

# 安装依赖
npm install

# 构建生产版本
npm run build

# 输出到 /opt/dev-team/visualizer/dist
```

### 5.2 Nginx 配置

```bash
# 创建 Nginx 配置
sudo vim /etc/nginx/sites-available/dev-team
```

```nginx
server {
    listen 80;
    server_name dev-team.yourdomain.com;

    # 前端静态文件
    root /opt/dev-team/visualizer/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    # WebSocket 代理
    location /ws {
        proxy_pass http://127.0.0.1:3001;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
        proxy_read_timeout 86400;
    }

    # API 代理
    location /api {
        proxy_pass http://127.0.0.1:3001;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }

    # 安全头
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;
}
```

```bash
# 启用配置
sudo ln -s /etc/nginx/sites-available/dev-team /etc/nginx/sites-enabled/
sudo nginx -t
sudo systemctl reload nginx
```

### 5.3 SSL 配置 (推荐)

```bash
# 安装 Certbot
sudo apt-get install -y certbot python3-certbot-nginx

# 获取证书
sudo certbot --nginx -d dev-team.yourdomain.com

# 自动续期
sudo systemctl enable certbot.timer
```

---

## 6. 安全配置

### 6.1 SSH 安全提示

```markdown
⚠️ 安全警告

SSH 连接安全:
- 禁止使用密码登录，必须使用 SSH 密钥
- 生产服务器 IP 必须在白名单中
- 连接超时设置不超过 30 秒
```

```bash
# 配置 SSH (编辑 /etc/ssh/sshd_config)
PubkeyAuthentication yes
PasswordAuthentication no
PermitRootLogin no
AllowUsers dev-team
```

### 6.2 密钥管理

```bash
# 创建密钥目录
sudo mkdir -p /opt/dev-team/secrets
sudo chmod 700 /opt/dev-team/secrets
sudo chown dev-team:dev-team /opt/dev-team/secrets

# 配置文件权限
# 密钥文件权限必须设置为 600
# 禁止在日志中记录任何密钥内容
```

### 6.3 防火墙配置

```bash
# UFW (Ubuntu)
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow ssh
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw enable

# firewalld (CentOS)
sudo firewall-cmd --permanent --add-service=ssh
sudo firewall-cmd --permanent --add-service=http
sudo firewall-cmd --permanent --add-service=https
sudo firewall-cmd --reload
```

### 6.4 API 鉴权

```yaml
# 配置 JWT 鉴权
auth:
  type: jwt
  secret: your_jwt_secret_key
  expires_in: 2h
  refresh_token:
    expires_in: 7d

# IP 白名单
allowed_ips:
  - 10.0.0.0/8      # 内网
  - 192.168.0.0/16  # 内网
```

---

## 7. 性能调优

### 7.1 Agent 并发配置

```yaml
# /opt/dev-team/config/agents.yaml
concurrency:
  max_parallel_agents: 4
  max_sub_agents_per_agent: 4
  queue_size: 100
  
timeout:
  agent_task: 30m
  sub_agent_task: 15m
  deployment: 1h
```

### 7.2 数据库连接池

```yaml
# PostgreSQL 连接池
database:
  pool_size: 20
  max_overflow: 10
  pool_timeout: 30s
  idle_timeout: 5m
```

### 7.3 Redis 缓存策略

```yaml
# Redis 配置
redis:
  cache_ttl:
    agent_status: 5m
    blackboard: 1m
    project_memory: 1h
  max_connections: 50
```

### 7.4 Node.js 性能参数

```bash
# 启动参数
node --max-old-space-size=4096 \
     --max-semi-space-size=128 \
     --optimize-for-size=false \
     dist/server.js
```

---

## 8. 常见问题排查

### 8.1 安装失败

| 问题 | 症状 | 解决方案 |
|-----|-----|---------|
| Node.js 版本不兼容 | 运行时错误 | `node -v` 确认版本 >= 18 |
| PostgreSQL 连接失败 | `Connection refused` | 检查 pg_hba.conf 和服务状态 |
| Redis 连接失败 | `ECONNREFUSED` | 检查 Redis 服务和密码配置 |
| 权限不足 | `Permission denied` | `chown -R dev-team:dev-team` |

### 8.2 启动失败

```bash
# 检查日志
sudo journalctl -u dev-team -n 50

# 常见错误
# 1. 端口被占用
sudo netstat -tlnp | grep :3000
sudo kill -9 <PID>

# 2. 内存不足
free -h
# 增加内存或调整 Node.js 内存限制

# 3. 配置文件错误
dev-team config validate
```

### 8.3 网络问题

```bash
# 检查端口
sudo netstat -tlnp

# 测试数据库连接
psql -h 127.0.0.1 -U dev_team_user -d dev_team

# 测试 Redis 连接
redis-cli -h 127.0.0.1 -p 6379 -a your_redis_password ping

# 测试 WebSocket
wscat -c ws://localhost/ws
```

### 8.4 前后端通信失败

```bash
# 检查 Agent 通信
dev-team agents --health

# 检查消息队列
redis-cli LLEN dev-team:messages

# 检查黑板状态
cat /opt/dev-team/memory/blackboard.json
```

---

## 9. 维护与监控

### 9.1 健康检查脚本

```bash
#!/bin/bash
# /opt/dev-team/scripts/health-check.sh

# 检查服务状态
systemctl is-active --quiet dev-team || echo "Service DOWN"

# 检查数据库
pg_isready -h 127.0.0.1 || echo "PostgreSQL DOWN"

# 检查 Redis
redis-cli ping || echo "Redis DOWN"

# 检查 Agent 数量
ACTIVE_AGENTS=$(dev-team agents --count)
if [ "$ACTIVE_AGENTS" -lt 1 ]; then
    echo "No active agents"
fi

# 检查内存使用
MEMORY_USAGE=$(free | grep Mem | awk '{print ($3/$2)*100}')
if [ "$MEMORY_USAGE" -gt 80 ]; then
    echo "High memory usage: $MEMORY_USAGE%"
fi
```

### 9.2 监控配置 (Prometheus)

```yaml
# prometheus.yml
scrape_configs:
  - job_name: 'dev-team'
    static_configs:
      - targets: ['localhost:9091']
    metrics_path: /metrics
```

### 9.3 备份策略

```bash
# 每日备份脚本
#!/bin/bash
# /opt/dev-team/scripts/backup.sh

DATE=$(date +%Y%m%d)
BACKUP_DIR="/backup/dev-team/$DATE"

mkdir -p "$BACKUP_DIR"

# 备份 PostgreSQL
pg_dump -h 127.0.0.1 -U dev_team_user dev_team > "$BACKUP_DIR/database.sql"

# 备份记忆文件
cp -r /opt/dev-team/memory "$BACKUP_DIR/memory"

# 备份配置
cp /etc/dev-team/config.env "$BACKUP_DIR/config.env"

# 压缩
tar -czf "$BACKUP_DIR.tar.gz" "$BACKUP_DIR"
rm -rf "$BACKUP_DIR"

# 保留最近 7 天
find /backup/dev-team -mtime +7 -delete
```

### 9.4 日志查看

```bash
# 查看服务日志
sudo journalctl -u dev-team -f

# 查看 Agent 日志
tail -f /var/log/dev-team/agents.log

# 查看部署日志
tail -f /var/log/dev-team/deployment.log

# 搜索错误
grep -i error /var/log/dev-team/*.log
```

---

## 10. 附录

### 10.1 命令速查表

| 命令 | 说明 |
|-----|------|
| `dev-team start` | 启动服务 |
| `dev-team stop` | 停止服务 |
| `dev-team status` | 查看状态 |
| `dev-team agents --list` | 查看所有 Agent |
| `dev-team agents --health` | Agent 健康检查 |
| `dev-team visualizer` | 启动可视化 |
| `dev-team config validate` | 验证配置 |
| `dev-team memory --status` | 查看记忆状态 |
| `dev-team backup` | 手动备份 |

### 10.2 配置文件完整示例

```yaml
# /opt/dev-team/config/settings.yaml

server:
  host: 0.0.0.0
  port: 3001
  workers: 4

database:
  host: 127.0.0.1
  port: 5432
  name: dev_team
  user: dev_team_user
  password: ${DB_PASSWORD}
  pool:
    min: 5
    max: 20

redis:
  host: 127.0.0.1
  port: 6379
  password: ${REDIS_PASSWORD}

agents:
  max_concurrent: 4
  sub_agent_rules:
    frontend:
      min_components: 10
      max_parallel: 4
    backend:
      min_endpoints: 8
      max_parallel: 4

memory:
  base_path: /opt/dev-team/memory
  archive:
    daily: true
    weekly: true

visualizer:
  port: 3000
  websocket:
    enabled: true
    path: /ws

logging:
  level: info
  path: /var/log/dev-team
  rotation: daily
  retention: 30d

security:
  auth:
    type: jwt
    secret: ${JWT_SECRET}
  allowed_ips:
    - 10.0.0.0/8
    - 192.168.0.0/16
```

### 10.3 目录结构

```
/opt/dev-team/
├── dist/                    # 编译输出
│   ├── server.js
│   └── agents/
├── visualizer/              # 可视化前端
│   ├── dist/
│   └── src/
├── config/                  # 配置文件
│   ├── settings.yaml
│   └ agents.yaml
├── memory/                  # 记忆系统
│   ├── blackboard.json
│   ├── message-queue/
│   ├── memories/
│   └── archives/
├── secrets/                 # 密钥目录 (权限 700)
├── scripts/                 # 维护脚本
│   ├── backup.sh
│   └ health-check.sh
│   └ install.sh
└── logs/                    # 日志目录
```

---

## 支持

如有问题，请查阅：
- [常见问题 FAQ](https://github.com/your-org/dev-team-skill/wiki/FAQ)
- [Issue Tracker](https://github.com/your-org/dev-team-skill/issues)
- [社区讨论](https://github.com/your-org/dev-team-skill/discussions)