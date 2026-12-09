# 我们俩 · 服务端部署（PocketBase + 宿主机 Nginx）

适用于 2 核 2G 云服务器（已备案域名，宿主机已有 Nginx / 宝塔面板提供 HTTPS）。

## 1. 启动 PocketBase

```bash
cd server
cp .env.example .env
# 编辑 .env，按需要选择 STORAGE_PROVIDER=tencent|aliyun|qiniu 并填写对应密钥
# 如需要，可先清理之前残留的 caddy 容器
docker compose down --remove-orphans
docker compose up -d --build
```

启动后：
- PocketBase 仅监听宿主机本机回环地址 `127.0.0.1:8090`，不直接暴露公网端口。
- 会自动执行 `pb_migrations/` 建表，并加载 `pb_hooks/`。

## 2. 配置宿主机 Nginx / 宝塔反向代理

参考 [nginx.conf.example](nginx.conf.example)，在你的现有 Nginx 或宝塔面板中添加站点、配置 SSL 证书，并将 `/` 反向代理到 `http://127.0.0.1:8090`。

关键参数（确保 SSE 实时推送不被缓冲）：
- `proxy_http_version 1.1;`
- `proxy_set_header Connection "";`
- `proxy_buffering off;`
- `proxy_read_timeout 3600s;`
- `client_max_body_size 15M;`

## 3. 初始化管理员

在浏览器打开 `https://<你的域名>/_/`，创建 PocketBase 超级管理员账号。

## 4. 配置每日定时备份（保留 30 天）

```bash
chmod +x scripts/backup.sh
crontab -e
```

添加每天凌晨 3:30 自动备份：

```cron
30 3 * * * /path/to/couple-app/server/scripts/backup.sh >> /var/log/er-backup.log 2>&1
```

如需同步上传到腾讯云 COS，可安装 `coscli` 后取消 `scripts/backup.sh` 末尾的注释。
