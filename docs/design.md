# 情侣 APP「贰」设计文档（v1 定稿）

> 以下是 grill-me 访谈中确定的全部决定，作为后续开发的依据。
> - **APP 名称**：贰
> - **包名**：`com.er.forever`
> - **项目路径**：`E:\Project\Android\couple-app`

## 1. 决定汇总

| # | 主题 | 决定 |
|---|---|---|
| 1 | 后端 | **PocketBase**（单个二进制文件，SQLite），JS hooks 写服务端逻辑 |
| 2 | 服务器 | 2 核 2G、已备案域名，宿主机 Nginx 反向代理并配置 HTTPS |
| 3 | 图片存储 | **腾讯云 COS** + CDN，PocketBase 只存图片的 key |
| 4 | 图片权限 | 公共读桶 + UUID 随机文件名（关闭目录列举）；上传用 hook 签发的预签名 PUT URL |
| 5 | 账号 | 邮箱+密码注册 → 6 位邀请码配对成 couple → 所有数据都归属于 `couple_id` |
| 6 | 推送 | **极光推送 JPush**（免费版）+ 小米厂商通道，由 PocketBase hook 触发 |
| 7 | 同步 | **在线优先 + 只读缓存**：Room 缓存浏览数据，离线时不能新增或修改；前台用 SSE 实时刷新 |
| 8 | 积分获取 | 自己打卡（可配照片）→ 对方确认（可以点赞或额外奖励分）→ 入账；24 小时未处理自动入账 |
| 9 | 积分消费 | 共同维护的奖励商店，奖励标明履行人 → 兑换成券 → 券包 → 使用 → 履行方点“已兑现”；券可设有效期 |
| 10 | 地图 | 高德 3D 地图 SDK + 搜索 SDK；加图钉时搜索 POI 或长按地图放置；按 adcode 点亮城市 |
| 11 | 底栏 | 首页 \| 日记 \| 地图 \| 家 \| 我的（相册是聚合视图；“家”里有待办、家务、商店、券包） |
| 12 | 日记 | 共享时间线 + 私密日记，配心情、天气、九宫格图片，可评论和表情回应，可关联图钉 |
| 13 | 首页 | 天数大卡片、纪念日倒计时（支持农历）、Glance 小组件、今日心情、最近动态 |
| 14 | 风格 | 雾粉高级风，固定配色（关闭动态取色），支持深色模式 |
| 15 | 分发 | 自己分发 APK + APP 内检查更新（`app_versions` 表） |
| 16 | 开发顺序 | v0.1 → v0.6，见第 6 节 |

## 2. 系统架构

```mermaid
flowchart LR
    A["手机 A"] -- "REST + SSE (HTTPS)" --> C["Nginx"]
    B["手机 B"] -- "REST + SSE (HTTPS)" --> C
    C --> P["PocketBase<br/>SQLite + JS hooks"]
    A -- "预签名 PUT 上传" --> O["COS/OSS 公共读桶"]
    B -- "预签名 PUT 上传" --> O
    O --> CDN["CDN"] --> A & B
    P -- "JPush REST API" --> J["极光推送 JPush"] --> A & B
    P -- "cron: 自动入账 / 券过期 / 纪念日提醒" --> P
```

## 3. Android 技术栈

| 层 | 选型 |
|---|---|
| UI | Kotlin + Jetpack Compose + Material 3，Navigation Compose |
| 架构 | MVVM + 单向数据流（UiState），Hilt 依赖注入，单模块按功能分包（`feature/home`、`feature/diary`……） |
| 网络 | Retrofit + OkHttp + kotlinx.serialization；okhttp-sse 订阅 PocketBase Realtime |
| 缓存 | Room（只读缓存：网络 → Room → UI），DataStore 存 token 和设置 |
| 图片 | Coil 3；上传前用 `Bitmap` 压缩到长边 2048、质量 85，缩略图用 COS/OSS 的图片处理参数生成 |
| 其他 | Jetpack Glance（小组件）、lunar-java（农历）、高德地图 SDK、JPush SDK（含小米厂商通道）、和风天气（由服务端代理调用，避免 key 泄露） |

## 4. 视觉规范

| Token | 浅色 | 深色 |
|---|---|---|
| primary | `#E8A0A8` 雾玫瑰粉 | `#E8A0A8` |
| primaryDark / accent | `#B5666E` 豆沙色 | `#F2C4C9` |
| background | `#FFF8F6` 暖白 | `#2A1A1D` 深酒红 |
| surface | `#FFFFFF` | `#3A2428` |
| onBackground | `#3D2C2E` | `#F5E6E8` |

- 字体：标题用思源宋体（子集化），正文用系统无衬线体
- 圆角 20–28dp，阴影弱（只用 tonal elevation），页面边距 20dp，多留白

## 5. 数据模型（PocketBase collections）

> 除 `users` 外，所有表都有 `couple` 字段。通用规则：`@request.auth.couple = couple`

| Collection | 主要字段 | 特殊规则 |
|---|---|---|
| `users`（auth） | nickname, avatar, couple, birthday, birthday_lunar | — |
| `couples` | user_a, user_b, invite_code, invite_expires, start_date | 配对由自定义路由 `/api/couple/join` 完成 |
| `anniversaries` | title, date, is_lunar, yearly | — |
| `moods` | user, date, mood, note | 每人每天一条（唯一索引 user+date） |
| `diaries` | author, content, mood, weather, images(json), visibility(`couple`/`private`), pin | list 规则：`couple = @request.auth.couple && (visibility = 'couple' \|\| author = @request.auth.id)` |
| `diary_comments` | diary, author, content | — |
| `diary_reactions` | diary, user, emoji | — |
| `todos` | title, assignee, due, done, done_by, chore_template（可选，完成时自动生成打卡） | — |
| `chore_templates` | name, icon, points | — |
| `chore_logs` | user, template, photo, status(`pending`/`confirmed`/`auto`/`rejected`), bonus, confirmed_by | 确认只能由对方操作（hook 校验） |
| `points_ledger` | user, delta, reason, ref_type, ref_id | **create/update/delete 规则都设为 null**，只能由 hooks 写入 |
| `rewards` | name, icon, cost, performer, valid_days, active | — |
| `coupons` | owner, reward, status(`unused`/`requested`/`fulfilled`/`expired`), expires_at | 由兑换路由在事务中“校验余额 → 写 ledger → 建券” |
| `pins` | category(`food`/`travel`), poi_id, name, address, lat, lng, adcode, city_code, city, rating, review, images(json), visited_at | 点亮城市 = `SELECT DISTINCT city_code` |
| `push_devices` | user, registration_id, brand | — |
| `app_versions` | version_code, version_name, apk_url, changelog, force | 公开可读 |

**服务端 hooks 清单**
- `POST /api/couple/invite`、`/api/couple/join`：生成邀请码、配对
- `POST /api/upload/sign`：返回 COS/OSS 预签名 PUT URL 和对象 key（`{couple}/{yyyy}/{uuid}.jpg`）
- `POST /api/chore/confirm`、`/api/reward/redeem`、`/api/coupon/use`、`/api/coupon/fulfill`：都放在 `$app.runInTransaction` 里执行
- `GET /api/weather`：代理和风天气，并缓存 30 分钟
- `cronAdd`：每 10 分钟把超过 24 小时的打卡自动入账；每天 0 点处理券过期，9 点推送纪念日提醒
- `onRecordAfterCreateSuccess`：新日记、评论、打卡、“兑现请求”时推送给对方

## 6. 开发路线

| 版本 | 内容 | 可以并行做的事 |
|---|---|---|
| **v0.1** | 服务器部署 PocketBase + Nginx 反代 + 每日备份；Android 工程骨架、主题、底栏、登录注册、邀请码配对 | 申请极光账号与小米厂商通道、高德 key、腾讯云 COS 桶 |
| **v0.2** | 首页：天数卡片、纪念日（含农历）、心情打卡、Glance 小组件 | — |
| **v0.3** | 图片上传（签名 + 压缩）、日记时间线、评论和回应、私密日记、相册聚合 | — |
| **v0.4** | “家”：待办、家务打卡和确认、积分账本、商店、券包 | — |
| **v0.5** | 地图：POI 搜索、图钉详情（照片和评价）、点亮城市、日记关联图钉 | — |
| **v0.6** | 推送接入、APP 内更新、最近动态、细节打磨 | — |

**第二版候选**：今日一问、抽奖盲盒、时光胶囊、去年今天、“想你了”按钮、EXIF 自动定位。

## 7. 风险和注意事项

> [!WARNING]
> - **厂商推送**：部分品牌要求 APP 上架应用商店才能开通推送通道。开不了的话，退而求其次：开启自启动和后台白名单，靠极光自己的长连接收推送。
> - **高德隐私合规**：初始化前必须先弹出隐私协议，并调用 `updatePrivacyShow` 和 `updatePrivacyAgree`，否则地图白屏。
> - **公共读桶**：图片链接一旦泄露就能被别人打开。要关闭桶的 List 权限，文件名用 UUID。
> - **签名密钥**：release keystore 丢了，以后就无法覆盖升级，必须离线备份。
> - **备份**：每天定时打包 `pb_data` 目录并上传到 COS，保留 30 天。
