## 1. 拉取代码并准备环境变量

在服务器上克隆仓库并进入 `server/` 目录：

```bash
git clone https://github.com/bocchi66/couple-app.git
cd couple-app/server
cp .env.example .env
```

编辑 `.env` 文件，填写你的域名与对象存储/第三方服务密钥（各项配置说明可查看下一篇「API 与密钥申请」）：

```bash
vim .env
```

## 2. 启动 PocketBase 容器

```bash
# 如需清理之前残留的 caddy 容器可执行
docker compose down --remove-orphans

# 构建并后台启动 PocketBase
docker compose up -d --build
```

启动完成后：
- PocketBase 仅监听宿主机本机回环地址 `127.0.0.1:8090`，不会直接暴露公网端口。
- 首次启动会自动执行 `pb_migrations/` 建表，并加载 `pb_hooks/` 中的业务钩子与定时任务。

## 3. 配置 Nginx / 宝塔反向代理

参考仓库中的 `server/nginx.conf.example`，在宿主机 Nginx 或宝塔面板中新建站点、配置 SSL 证书，并将 `/` 反向代理到 `http://127.0.0.1:8090`。

> 关键点：为了保证 PocketBase 的 **SSE 实时推送（`/api/realtime`）** 不被缓冲延迟，务必保留以下代理参数：

```nginx
location / {
    proxy_pass http://127.0.0.1:8090;
    proxy_http_version 1.1;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_set_header Connection "";

    # 关闭缓冲，确保 SSE 实时推送立即到达客户端
    proxy_buffering off;
    proxy_read_timeout 3600s;
}
```

同时建议将站点最大请求体限制调整为 `client_max_body_size 15M;`。

## 4. 初始化超级管理员

在浏览器访问 `https://<你的域名>/_/`，按照引导创建 PocketBase 超级管理员账号即可进入后台管理界面。

## 5. 配置每日定时备份（保留 30 天）

为备份脚本赋予执行权限并添加到 `crontab`：

```bash
chmod +x scripts/backup.sh
crontab -e
```

添加每天凌晨 3:30 自动备份任务：

```cron
30 3 * * * /path/to/couple-app/server/scripts/backup.sh >> /var/log/er-backup.log 2>&1
```

如需同时异地上传到腾讯云 COS，可在服务器安装 `coscli` 后，取消 `scripts/backup.sh` 末尾对应的上传注释。
