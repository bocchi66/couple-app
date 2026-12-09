<div align="center">
  <img src="docs/screenshot/00-banner.png" alt="我们俩 Banner" width="100%" />

  <h1>我们俩 · 只属于两个人的小世界</h1>
  <p>纯净、无广告、私有部署的情侣日常记录与生活协作 Android APP（<code>com.er.forever</code>）</p>

  <p>
    <img src="https://img.shields.io/badge/Version-v1.0.0-E8A0A8?style=flat-square" alt="Version v1.0.0" />
    <img src="https://img.shields.io/badge/Android-Kotlin%20%2B%20Compose-B5666E?style=flat-square" alt="Kotlin Compose" />
    <img src="https://img.shields.io/badge/Backend-PocketBase%20v0.25.9-3D2C2E?style=flat-square" alt="PocketBase" />
  </p>
</div>

---

## ✨ 界面预览

<table>
  <tr>
    <td align="center"><img src="docs/screenshot/01-首页.jpg" width="170" alt="首页" /><br /><sub><b>首页 · 天数/心情/动态</b></sub></td>
    <td align="center"><img src="docs/screenshot/01-1-首页-纪念日.jpg" width="170" alt="首页-纪念日" /><br /><sub><b>首页 · 纪念日倒计时</b></sub></td>
    <td align="center"><img src="docs/screenshot/02-日记.jpg" width="170" alt="日记" /><br /><sub><b>日记 · 时间线与互动</b></sub></td>
    <td align="center"><img src="docs/screenshot/02-2-日记-相册.jpg" width="170" alt="相册" /><br /><sub><b>相册 · 日记与足迹照片墙</b></sub></td>
    <td align="center"><img src="docs/screenshot/03-地图.jpg" width="170" alt="地图" /><br /><sub><b>地图 · 全国视图与实时位置</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshot/03-1-地图-添加地点.jpg" width="170" alt="添加地点" /><br /><sub><b>地图 · POI 搜索选点</b></sub></td>
    <td align="center"><img src="docs/screenshot/04-家-待办.jpg" width="170" alt="家-待办" /><br /><sub><b>家 · 共同待办清单</b></sub></td>
    <td align="center"><img src="docs/screenshot/04-1-家-家务.jpg" width="170" alt="家-家务" /><br /><sub><b>家 · 家务打卡与撤回</b></sub></td>
    <td align="center"><img src="docs/screenshot/04-2-家-商店.jpg" width="170" alt="家-商店" /><br /><sub><b>家 · 心愿奖励商店</b></sub></td>
    <td align="center"><img src="docs/screenshot/04-3-家-券包.jpg" width="170" alt="家-券包" /><br /><sub><b>家 · 专属心愿券包</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshot/05-我的.jpg" width="170" alt="我的" /><br /><sub><b>我的 · 个人中心与备份</b></sub></td>
    <td align="center"><img src="docs/screenshot/05-1-我的-个性化装扮1.jpg" width="170" alt="个性化装扮1" /><br /><sub><b>我的 · 主题与卡片装扮</b></sub></td>
    <td align="center"><img src="docs/screenshot/05-2-我的-个性化装扮2.jpg" width="170" alt="个性化装扮2" /><br /><sub><b>我的 · 布局与标签自定义</b></sub></td>
    <td align="center"></td>
    <td align="center"></td>
  </tr>
</table>

---

## 💡 核心功能

### 1. 首页 · 把每天都过成纪念日
- **在一起计时卡片**：支持「总天数 / 年月日 / 实时时分秒」三种展示模式一键切换，支持自定义首页顶栏文字与天数卡片背景（纯色 / 渐变 / 自定义照片，实时同步给对方）。
- **纪念日倒计时**：同时支持**公历与农历**（如农历生日），内置百日/周年里程碑，支持置顶与长按拖拽排序，每天 09:00 自动推送当天/次日纪念日提醒。
- **桌面小组件**：基于 Jetpack Glance 实现的桌面计时与下一个纪念日小组件。
- **今日心情 & 心情日历**：每天记录心情与一句话备注，自动汇总到「心情日历」，支持按月翻看双方每日心情轨迹，并支持在「个性化装扮」中自定义心情选项。
- **最近动态 & 首页布局**：自动聚合双方最新日记、评论、打卡、用券、足迹与待办动态，点击直达对应页面；支持首页模块显示开关与顺序调整。

### 2. 日记与相册 · 留住细碎的温柔
- **共享、私密与二次编辑**：支持写给彼此看的共享日记与仅自己可见的私密日记，本人日记支持随时修改；支持自定义心情/天气标签、最多 9 张高清图片（压缩后预签名直传腾讯云 COS）及关联地图足迹。
- **足迹联动与检索**：点击日记中关联的足迹地点标签可直接跳转地图页并定位到该地点；支持评论、表情回应以及顶栏关键词搜索。
- **双人时光照片墙**：在「我的 -> 我们的相册」或日记页右上角打开，自动按月份聚合**日记照片与地图足迹照片**，支持按「全部 / 日记 / 足迹」筛选浏览。

### 3. 美食 / 旅行地图 · 一起点亮每座城
- **全国视图与实时位置**：打开地图默认呈现全国视图；支持开启前台实时位置共享，在地图上以双方头像气泡展示实时位置与直线距离，支持点击快速聚焦、一键回到「全国」视图或随时暂停共享。
- **高德 3D 地图与 POI 选点**：接入高德地图 SDK 与隐私合规弹窗，支持 POI 关键词搜索或长按地图逆地理编码选点。
- **足迹档案与城市统计**：支持美食/旅行分类、1–5 星评分、评价文字与最多 9 张合照（同步进入相册照片墙），自动汇总共同点亮的城市与足迹清单。

### 4. 「家」· 把日常协作变成小情趣
- **共同待办**：支持指派负责人、设置截止日期（支持「今天 / 明天」快捷选择）与关联全部家务模板；支持搜索、点击修改、删除确认提示，以及已完成待办一键折叠与一键清空。
- **家务打卡与撤回**：拍照打卡家务后由对方确认并可追加额外奖励分，本人「待确认」打卡支持在最近记录中随时撤回；超过 24 小时未处理由服务端定时任务自动入账，所有收支写入积分账本。
- **心愿商店 & 券包**：双方共同维护奖励商品并指定履行人，用积分兑换成有时效的心愿券；使用心愿券时实时提醒履行方确认「已兑现」或留言协商「暂缓退回」。
- **全页搜索与 Emoji 选择器**：待办、家务、商店、券包四页均支持关键词实时检索；所有 Emoji 图标均支持分类网格点选，无需手动输入。

### 5. 账号、体验模式、备份与更新
- **私密配对与先体验**：邮箱验证码注册 → 6 位邀请码配对成 `couple`（数据按 `couple_id` 严格隔离）；也支持注册后**暂不绑定邀请码先进入 APP**，优先体验并修改个人信息。
- **实时同步与推送**：前台通过 PocketBase SSE 实时刷新，后台通过极光推送（JPush）接收对方互动提醒，点击通知直达对应页签；开启推送时提供自启动与后台运行权限快捷引导。
- **数据备份与恢复**：支持将双人数据导出为 JSON 备份文件，并支持解析预览与增量恢复历史记录。
- **应用内更新与开源支持**：内置 `UpdateManager` 检查 `app_versions` 表并流式下载安装 APK；服务端 `pb_public/index.html` 提供单页面下载发布页；「我的」页面提供 GitHub 项目地址入口与赞助支持。
- **离线缓存与个性化装扮**：Room 本地缓存支持离线只读浏览（断网顶部显示离线提示条）；支持多套主题色、浅色/深色模式、卡片样式、首页布局及标签自定义。

---

## 🏗️ 系统架构与技术栈

```mermaid
flowchart LR
    A["手机 A (Android)"] -- "REST + SSE (HTTPS)" --> N["Nginx / Caddy"]
    B["手机 B (Android)"] -- "REST + SSE (HTTPS)" --> N
    N --> P["PocketBase v0.25.9<br/>SQLite + JS Hooks + Cron"]
    A -- "预签名 PUT 上传" --> COS["腾讯云 COS + CDN"]
    B -- "预签名 PUT 上传" --> COS
    P -- "JPush REST API v3" --> JP["极光推送 JPush"] --> A & B
```

| 端 | 技术选型 |
|---|---|
| **Android 客户端** | Kotlin、Jetpack Compose (Material 3)、Navigation Compose、Hilt、Retrofit + OkHttp + `okhttp-sse`、`kotlinx.serialization`、Room、DataStore、Coil 3、Jetpack Glance、`lunar-java`、高德 3D 地图/搜索 SDK、极光推送 JPush 6.3.1 |
| **服务端** | PocketBase v0.25.9（SQLite + `pb_migrations` + `pb_hooks` + `pb_public`）、Docker Compose、Nginx / Caddy、腾讯云 COS（预签名上传） |

---

## 📁 目录结构

```text
couple-app/
├── android/                  # Android 客户端工程 (Gradle Kotlin DSL)
│   ├── app/
│   │   ├── libs/             # 极光推送 AAR (jcore / jpush)
│   │   ├── src/main/
│   │   │   ├── java/com/er/forever/
│   │   │   │   ├── core/     # network, database, datastore, push, update, ui, util
│   │   │   │   ├── data/     # repositories
│   │   │   │   ├── feature/  # auth, pairing, home, diary, map, house, album, profile
│   │   │   │   └── widget/   # Glance 桌面小组件
│   │   │   └── AndroidManifest.xml
│   │   └── build.gradle.kts
│   └── keystore/             # Release 签名文件目录（需自行生成，勿提交公开仓库）
├── server/                   # PocketBase 服务端工程
│   ├── pb_hooks/             # 邀请配对、COS 签名、家务/积分/券/撤回事务、实时位置、备份恢复、邮件验证码、极光推送、最近动态
│   ├── pb_migrations/        # 数据库表结构迁移 (0001 ~ 0013)
│   ├── pb_public/            # 单页面 APP 下载发布页 (index.html)
│   ├── scripts/backup.sh     # 每日自动备份脚本（保留 30 天）
│   ├── Dockerfile
│   ├── docker-compose.yml
│   ├── nginx.conf.example
│   └── .env.example
└── docs/
    └── screenshot/           # 界面截图
```

---

## 🚀 部署指南

### 一、服务端部署（PocketBase + Docker）

详细的反向代理与备份步骤可参考 [server/README.md](server/README.md)。

1. **准备环境变量**
   ```bash
   cd server
   cp .env.example .env
   ```
   编辑 `.env`，填入以下配置：
   - `DOMAIN`：你的已备案域名（如 `api.yourdomain.com`）
   - `STORAGE_PROVIDER`：对象存储服务商，支持 `tencent`（腾讯云 COS，默认）、`aliyun`（阿里云 OSS）、`qiniu`（七牛云 Kodo）
     - 腾讯云 COS：`COS_SECRET_ID` / `COS_SECRET_KEY` / `COS_BUCKET` / `COS_REGION` / `COS_CDN_DOMAIN`
     - 阿里云 OSS：`OSS_ACCESS_KEY_ID` / `OSS_ACCESS_KEY_SECRET` / `OSS_BUCKET` / `OSS_ENDPOINT` / `OSS_CDN_DOMAIN`
     - 七牛云 Kodo：`QINIU_ACCESS_KEY` / `QINIU_SECRET_KEY` / `QINIU_BUCKET` / `QINIU_REGION` / `QINIU_PUBLIC_DOMAIN`（及可选 `QINIU_S3_ENDPOINT`）
     - 桶权限建议设为公共读（或绑定公网加速域名）+ 关闭目录列举
   - `JPUSH_APP_KEY` / `JPUSH_MASTER_SECRET`：极光推送应用凭证

2. **启动容器**
   ```bash
   docker compose up -d --build
   ```
   PocketBase 默认监听宿主机 `127.0.0.1:8090`，启动后会自动执行 `pb_migrations/` 建表并加载 `pb_hooks/`。

3. **配置反向代理（HTTPS + SSE）**
   参考 [server/nginx.conf.example](server/nginx.conf.example)，在 Nginx 或宝塔面板将域名反代到 `http://127.0.0.1:8090`。
   **务必关闭代理缓冲以保证 SSE 实时推送正常**：
   ```nginx
   proxy_http_version 1.1;
   proxy_set_header Connection "";
   proxy_buffering off;
   proxy_read_timeout 3600s;
   client_max_body_size 15M;
   ```

4. **初始化管理员与邮件服务**
   - 浏览器访问 `https://<你的域名>/_/` 创建 PocketBase 超级管理员账号。
   - 在 PocketBase 后台 **Settings -> Mail settings** 中配置 SMTP 邮件服务（用于注册与修改密码的邮箱验证码）。
   - 直接访问 `https://<你的域名>/` 即可打开 [pb_public/index.html](server/pb_public/index.html) 发布页。

5. **（可选）定时备份**
   ```bash
   chmod +x server/scripts/backup.sh
   # 在 crontab -e 中添加每天 03:30 备份：
   30 3 * * * /path/to/couple-app/server/scripts/backup.sh >> /var/log/er-backup.log 2>&1
   ```

---

### 二、Android 客户端编译

#### 环境要求
- JDK 17、Android SDK（`compileSdk = 36`，`minSdk = 26`）

#### 1. 配置你自己的服务端与第三方 Key
参考 [android/local.properties.example](android/local.properties.example)，在 `android/local.properties`（已被 `.gitignore` 忽略）中追加以下配置：
```properties
ER_DEFAULT_BASE_URL=https://api.yourdomain.com/
JPUSH_APPKEY=你的极光推送AppKey
AMAP_API_KEY=你的高德地图AndroidKey
```
（服务端地址也可在 APP 登录页底部或「我的 -> 连续点击版本号 5 次」随时修改；高德 Key 需绑定包名 `com.er.forever` 及你的签名 SHA1。）

#### 2. 配置 Release 签名（首次打正式包）
在 `android/keystore/` 下生成签名密钥并创建 `android/keystore/keystore.properties`：
```properties
storeFile=../keystore/er-release.jks
storePassword=你的密码
keyAlias=er_release
keyPassword=你的密码
```

#### 3. 执行编译
```bash
cd android
./gradlew :app:assembleDebug :app:assembleRelease
```
Windows PowerShell 可使用 `.\gradlew.bat :app:assembleDebug :app:assembleRelease --no-daemon`。
编译产物位于：
- Debug：`android/app/build/outputs/apk/debug/app-debug.apk`
- Release：`android/app/build/outputs/apk/release/app-release.apk`

---

### 三、发布新版本与 APP 内更新
1. 调高 `android/app/build.gradle.kts` 中的 `versionCode` 与 `versionName`，使用同一份 Release Keystore 编译 `app-release.apk`。
2. 将 APK 上传至对象存储或 CDN，获取直链。
3. 登录 PocketBase 后台，在 `app_versions` 表中新增记录（`version_code`、`version_name`、`apk_url`、`changelog`、`force`）。
4. 客户端首页启动静默检测、「我的 -> 检查更新」以及 `https://<你的域名>/` 发布页都会自动读取最新版本。


---

## 💗 赞助支持

如果这个项目对你有帮助，欢迎请作者喝杯奶茶，支持项目持续维护与更新：

<table>
  <tr>
    <td align="center"><img src="docs/qrcode/weixin.png" width="220" alt="微信赞赏码" /><br /><sub><b>微信赞赏</b></sub></td>
    <td align="center"><img src="docs/qrcode/alipay.jpg" width="220" alt="支付宝收款码" /><br /><sub><b>支付宝</b></sub></td>
  </tr>
</table>
