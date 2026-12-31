## 前言
如需代部署服务请添加【bocchi66】或QQ【1158108921】

## 使用千问办公协助部署
[点击下载](https://qwenwork.cn/download?utm_source=rentuibang&utm_content=banner5233) 千问办公桌面版，快捷解决部署问题，还有写周报、PPT、分析表格、写文章等超多功能。下载登录完成新手任务即可领取一个月会员，每月赠送500积分。

![千问办公](https://er-1253702245.cos.ap-beijing.myqcloud.com/0-web-doc/qianwen.jpg)


## 推广

【腾讯云】云服务器、云数据库、COS、CDN、短信等云产品特惠热卖中，[查看详情](https://curl.qcloud.com/1hIo3okB)

[![img](https://us.orzzzz.icu/img/txy.png)](https://curl.qcloud.com/1hIo3okB)

## 推荐配置

「我们俩」服务端基于 **PocketBase（Go + SQLite）** 构建，资源占用极低，适合个人或情侣私有部署：

| 配置项 | 最低要求 | 推荐配置 | 说明 |
|---|---|---|---|
| CPU / 内存 | 1 核 1G | 2 核 2G | 运行 PocketBase + Docker + 宝塔/Nginx 绰绰有余 |
| 系统盘 | 20 GB | 40 GB SSD | 日记与足迹图片走对象存储，本地仅存数据库与备份 |
| 带宽 | 1 Mbps | 3 Mbps 及以上 | 仅承载 API 与 SSE 实时推送，图片直传云端 |
| 操作系统 | Ubuntu 22.04 / Debian 12 | Ubuntu 22.04 LTS | 建议使用主流 Linux 发行版，便于安装 Docker |

> 提示：如果不希望自备宿主机 Nginx，也可以直接选用支持 Docker Compose 的云服务器，配合仓库内自带的 `Caddyfile` 自动申请 HTTPS 证书。

## 域名与备案准备

1. **HTTPS 是必需条件**：微信小程序端强制要求 `https://` 域名通信；Android 端也建议全程开启 HTTPS 以保障隐私数据安全。
2. **国内服务器备案**：如果购买中国大陆节点（如阿里云、腾讯云国内区域）并绑定域名对外服务，需要先完成 ICP 备案与域名实名认证。
3. **DNS 解析**：在域名服务商控制台添加一条 `A` 记录（例如 `api.yourdomain.com`）指向你的云服务器公网 IP。

## 端口与防火墙

在云厂商安全组 / 防火墙中仅放行必要端口即可：

- **22 / TCP**：SSH 远程连接（建议限制来源 IP 或改用密钥登录）
- **80 / TCP**：HTTP（用于证书签发及自动跳转 HTTPS）
- **443 / TCP**：HTTPS（对外提供 API、SSE 与下载页访问）
- **8090 / TCP**：**无需对外放行**，Docker 默认仅绑定 `127.0.0.1:8090`，由 Nginx/Caddy 本机反代。
