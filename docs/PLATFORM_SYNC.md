# 双端功能同步清单与协作规范（Android & 微信小程序）

> 本文档是 `android/` 与 `miniprogram/` 双端协作的单一事实来源（Single Source of Truth）。无论在哪个对话窗口开发，改动跨端逻辑或接口时都应先核对并更新本文档。

---

## 1. 多窗口开发与同步原则

1. **分窗口、同仓库**
   - Android 迭代与微信小程序开发分别使用独立对话窗口，但始终打开同一个仓库根目录 `E:\Project\Android\couple-app`。
   - 新窗口启动时先读 `docs/PLATFORM_SYNC.md`（以及 `docs/MINIPROGRAM_PLAN.md`），无需依赖其他窗口的聊天历史。

2. **业务逻辑优先下沉后端（瘦客户端原则）**
   - 计算型、状态流转型逻辑（如解绑自动恢复历史 `couples`、家务打卡撤回校验、积分扣减、预签名直传）尽量写在 `server/pb_hooks/`。
   - 这样修改规则时只改一次后端，Android 与小程序自动同步生效，减少双端重复实现。

3. **后端接口严格向后兼容**
   - 微信小程序每次发布需要经历 **1~3 天微信审核**，且用户侧可能存在旧版本缓存。
   - 修改 `server/` API 时必须遵守**增量兼容原则**：
     - 允许新增可选字段或新增接口；
     - 禁止直接删除、重命名旧字段，或破坏性改变已有接口的请求/响应结构；
     - 确实需要变更时，先双字段/双路径兼容，等双端全部上线新版本后再清理旧逻辑。

4. **混合迭代节奏**
   - **小改动 / 后端接口变动**：在当前窗口修改后端时，顺手评估并同步更新双端（或立即在本文件的「待同步队列」登记）。
   - **大功能迭代**：Android 先行落地并验证，完成后将变更项登记到「待同步队列」；随后在小程序窗口按批次对照 `android/` 源码与队列一次性补齐。

---

## 2. 基线功能对齐矩阵（以 Android v1.1.0 为基线）

| 模块 | 核心功能点 | Android 状态 | 小程序状态 | 平台差异 / 备注 |
| :--- | :--- | :--- | :--- | :--- |
| 认证与配对 | 登录/注册、邀请码配对、未绑定仅改资料模式 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序增加 `wx.login` 一键登录与邮箱账号绑定 |
| 解绑与恢复 | 软解绑、重新绑定自动恢复历史数据、伴侣解绑自动退回 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 复用 `/api/couple/unbind`、`/api/couple/join`、`/api/couple/me` |
| 首页与装扮 | 在一起计时、农历/公历纪念日、心情日历、顶栏/背景/主题自定义 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序用 `lunar-javascript` 计算农历 |
| 日记与相册 | 日记增删改、关联足迹跳转地图、统一照片墙（日记+足迹+筛选） | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 统一使用 Emoji 选择器组件 |
| 地图与位置 | 默认全国视图、足迹 Pin 点、POI 搜索、双方实时位置与距离栏 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序用 `<map>` + `wx.getLocation` + 后端 POI 代理 |
| 家（四合一） | 待办/家务/商店/券包滑动切换、全 Tab 搜索、待办过期/编辑/折叠清理、家务撤回/删前确认 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序用 `<swiper>` 实现左右滑动切换 |
| 我的与系统 | 资料修改、改密、数据备份恢复、GitHub 地址、赞助二维码 | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序无 APK 检查更新与本地图片缓存清理 |
| 对象存储上传 | 预签名 `PUT` 直传（支持腾讯云 COS / 阿里云 OSS / 七牛云 Kodo） | v1.1.0 已完成 | 已完成（对齐 v1.1.0） | 小程序读取 `ArrayBuffer` 后走 `uni.request` `PUT` 直传；服务端 `storage_cleanup.pb.js` 自动清理已删/替换的孤立图片与实况视频 |

---

## 3. 待同步队列（Pending Sync Queue）

> **使用约定**：每当 Android 端或 `server/` 合并新功能/新版本时，在此追加一条记录；小程序窗口完成同步并真机验证后，将对应条目勾选为 `[x]` 并移入已同步记录。

### 基线待同步（目标：对齐 Android v1.1.0）
- [x] **Phase 1**：`server/` 微信登录 schema/hooks + `miniprogram/` 工程脚手架与预签名上传封装
- [x] **Phase 2**：认证、邮箱绑定、配对、未绑定模式、解绑与自动恢复
- [x] **Phase 3**：首页计时、农历纪念日、心情日历、动态流、个性化设置
- [x] **Phase 4**：日记编辑/关联地点跳转、照片墙聚合与筛选、Emoji 选择器
- [x] **Phase 5**：地图全国视图、POI 搜索与打点、实时位置上报与双人距离栏
- [x] **Phase 6**：家（4 Tab 滑动 + 搜索 + 待办/家务/商店/券包完整交互）、我的页面、内容安全检测与提审

### 后续版本增量登记（v1.5.0）
- [ ] **[Android v1.5.0] 伴侣信息与铭牌同步、`app_config` 体验提示开关、恋爱清单自定义主题分类与底栏改名「点滴」**（日期：2026-12-31）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000037_profile_partner_trial_and_bucket_cats.js`：
      - `app_config` 新增 `trial_notice_enabled`（BoolField），支持在 PocketBase 后台实时控制免费体验倒计时开关（同时兼容 `.env` 的 `ER_TRIAL_NOTICE_ENABLED`）
      - `users` 新增 `equipped_badge`、`pro_badge_style`（并兜底确保 `created` 字段存在），用于双方互相展示真实佩戴的铭牌及流光样式
      - `couples` 新增 `bucket_categories`（JSONField），用于双人云端同步恋爱清单自定义主题分类
    - 更新 `couple.pb.js`：`/api/couple/me`、`/api/couple/join`、`/api/couple/pair-bot`、`/api/couple/update-bot` 返回完整伴侣 Pro/铭牌/样式字段，`/api/couple/me` 返回 `self_equipped_badge`、`self_pro_badge_style` 并对 `self_created` 做 `updated` 兜底；`POST /api/couple/custom-tags` 新增可选 `bucket_categories` 参数（最多 12 个）
  - **Android 参考文件**：`UserEntity.kt`、`CoupleEntity.kt`、`ErDatabase.kt`（v22）、`AuthDtos.kt`、`AuthRepository.kt`、`ProfileViewModel.kt`、`ProfileScreen.kt`（新增伴侣信息卡片）、`EmojiPickerField.kt`（扩展至 6 类 180+ 常用 Emoji）、`PersonalizationConfig.kt`、`BucketModels.kt`、`BucketViewModel.kt`、`BucketListSection.kt`、`DiaryScreen.kt`、`AppStrings.kt`（底栏「日记」改名为「点滴」/ `Notes` / `日々`）
  - **小程序待办要点**：如同步伴侣信息卡片与恋爱清单自定义分类，可直接读取 `partner.equipped_badge` / `partner.pro_badge_style` 与 `couple.bucket_categories`（空数组时回退默认 4 个主题）

- [ ] **[Android v1.5.0] 管理员实时在线用户监控（`monitor.html` + 双保险活跃追踪）**（日期：2026-12-31）
  - **涉及端**：Android / Server / MiniProgram（可选心跳增强）
  - **后端接口变化**：
    - 新增迁移 `1700000036_user_presence.js`：`users` 新增 `last_active_at`（DateField）与索引 `idx_users_last_active_at`
    - 新增 `presence_helper.js` 与 `presence.pb.js`：全局请求被动追踪（对真实登录用户 45 秒节流直写 SQL）、防客户端篡改 `last_active_at`、主动心跳接口 `POST /api/presence/heartbeat`（25 秒节流）与超管统计接口 `GET /api/admin/online-stats?window=5`（自动排除人机账号）
    - 新增管理员监控页面 `server/pb_public/monitor.html`：使用 PocketBase 超级管理员账号登录查看当前在线、今日活跃（DAU）、总用户数、今日新增与已配对情侣数（每 15 秒自动刷新）
  - **Android 参考文件**：`PocketBaseApi.kt`（`sendPresenceHeartbeat`）、`AuthRepository.kt`、`AppViewModel.kt`、`ErApp.kt`（进入前台每 60 秒上报心跳）
  - **小程序待办要点**：服务端已对所有已登录 API 请求自动计数，老版本小程序免更新即可统计；后续可按需在 `App.onShow` 中补充 60 秒前台心跳调用 `POST /api/presence/heartbeat`

- [ ] **[Android v1.5.0] 恋爱清单（我们的目标与成就打卡）**（日期：2026-12-31）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000035_bucket_items.js`：新增情侣空间维度集合 `bucket_items`（`title`、`description`、`category`、`icon`、`done`、`done_at`、`done_note`、`done_by`、`images`、`created_by`）
    - 更新 `storage_helper.js` & `storage_cleanup.pb.js`：删改清单时自动清理孤立纪念图片
    - 更新 `v06_push_and_activity.pb.js`：达成清单时写入 `/api/activity/recent` 首页动态（`target_tab: "diary_bucket"`），并推送给伴侣（`diary_bucket`）；待办动态 `target_tab` 同步对齐 `diary_todo`
    - 更新 `backup.pb.js`：在日记模块备份导出/导入中同步包含 `bucket_items`
  - **Android 参考文件**：`BucketItemEntity.kt`、`BucketDao.kt`、`ErDatabase.kt`（v21）、`BucketDtos.kt`、`PocketBaseApi.kt`、`BucketRepository.kt`、`BucketModels.kt`（28 项精选模板库）、`BucketViewModel.kt`、`BucketListSection.kt`、`DiaryScreen.kt`（`日记 | 待办 | 清单` 三 Tab）、`AlbumScreen.kt`（新增「清单」来源）、`HomeViewModel.kt` & `HomeScreen.kt`（新增「恋爱清单」首页概览卡片）、`MainScreen.kt`（支持 `diary_bucket` 路由跳转）
  - **小程序待办要点**：可在日记页或首页新增「恋爱清单」入口，复用 `bucket_items` 集合与 `/api/upload/sign` 纪念照上传

- [ ] **[Android v1.5.0] 远程控制默认服务器地址（`app_config`）与液态玻璃 Toast 遮挡修复**（日期：2026-12-31）
  - **涉及端**：Android / Server
  - **后端接口变化**：
    - 新增迁移 `1700000034_app_config.js`：新增公共只读配置表 `app_config`（`key`、`default_server_url`、`remark`），默认预置 `key="default"` 记录，可在 PocketBase 后台配置官方默认服务器地址
  - **Android 参考文件**：`build.gradle.kts`（v1.5.0 / versionCode 12）、`SessionManager.kt`、`AuthRepository.kt`、`AppViewModel.kt`、`AuthViewModel.kt`、`AuthScreen.kt`；以及 `HomeScreen.kt` / `DiaryScreen.kt` / `HouseScreen.kt` / `MapScreen.kt` / `ProfileScreen.kt` / `PersonalizationScreen.kt` 的 `SnackbarHost` 底部避让修复

### 后续版本增量登记（v1.4.0）
- [ ] **[Android v1.4.0] 写日记支持录制/播放语音（最长 3 分钟，支持纯语音日记）**（日期：2026-12-31）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000033_diary_voice.js`：`diaries` 集合新增 `voice_url`（TextField）与 `voice_duration`（NumberField，单位秒）
    - 更新 `upload.pb.js`：预签名接口 `/api/upload/sign` 支持 `m4a` / `aac` / `mp3` 音频直传
    - 更新 `storage_helper.js` & `storage_cleanup.pb.js`：删改日记时自动清理旧/孤立语音文件
    - 更新 `backup.pb.js`：导出/导入 `diaries.voice_url` 与 `diaries.voice_duration`
  - **Android 参考文件**：`AndroidManifest.xml`（`RECORD_AUDIO`）、`DiaryVoiceHelper.kt`、`DiaryEntity.kt`、`ErDatabase.kt`（v20）、`DiaryDtos.kt`、`DiaryRepository.kt`、`DiaryViewModel.kt`、`DiaryScreen.kt`
  - **小程序待办要点**：如需同步，可在写日记页接入 `wx.getRecorderManager()` 录制 `.m4a` 并调用 `/api/upload/sign`（`ext: "m4a"`）直传，日记卡片使用 `wx.createInnerAudioContext()` 播放

- [ ] **[Android v1.4.0] 免费体验剩余天数倒计时标签与赞赏引导弹窗（官方服务器开关控制）**（日期：2026-12-31）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - `server/.env.example` 新增 `ER_TRIAL_NOTICE_ENABLED=false`（仅官方服务器 `.env` 设为 `true` 开启，开源默认关闭）
    - 更新 `couple.pb.js`：`GET /api/couple/me` 响应新增 `self_created`（注册时间）与 `trial_notice_enabled`（是否展示免费体验提示，向后兼容）
  - **Android 参考文件**：`UserEntity.kt`、`ErDatabase.kt`（v19）、`AuthDtos.kt`、`SessionManager.kt`、`AuthRepository.kt`、`ProfileViewModel.kt`、`ProfileScreen.kt`
  - **小程序待办要点**：如在官方服务器开启 `ER_TRIAL_NOTICE_ENABLED=true`，可在「我的」页对 `!self_is_pro && !self_badge_text` 的用户根据 `self_created` 展示 `30 - 已注册天数` 倒计时胶囊与对应赞赏提示弹窗

- [ ] **[Android v1.4.0] 服务端赞赏记录（`sponsors`）、自定义铭牌文案与 Pro 铭牌样式、个人资料头像修改优化**（日期：2026-12-30）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000030_sponsors_and_pro.js`：新增管理员维护的 `sponsors` 集合（`nickname`、`sponsor_date`、`order_no`、`amount`、`email`、`note`），并在 `users` 新增只读同步字段 `is_pro`（BoolField，禁止普通客户端篡改）
    - 新增迁移 `1700000031_custom_badge_text.js` & `1700000032_badge_text_multi_length.js`：`sponsors` 与 `users` 新增可选字段 `badge_text`（`TextField`，最多 200 字符，支持用逗号或换行分隔发放多个自定义铭牌，留空默认显示 `PRO`；支持从 `sponsors` 合并同步或直接在 `users` 表给特定用户单独配置）
    - 新增 `sponsor_helper.js` 与 `sponsor.pb.js`：监听 `sponsors` 增删改及 `users` 注册，按邮箱自动合并同步 `users.is_pro` 与 `users.badge_text`（仅记录标记，不自动删号）
    - 更新 `couple.pb.js`：`GET /api/couple/me` 响应新增 `self_is_pro` 与 `self_badge_text`（向后兼容）
  - **Android 参考文件**：`UserEntity.kt`、`ErDatabase.kt`（v18）、`AuthDtos.kt`、`AuthRepository.kt`、`SessionManager.kt`（本地保存 `proBadgeStyle` 与 `equippedBadge`）、`ProBadge.kt`（6 款金属流光铭牌样式）、`ProfileViewModel.kt`、`ProfileScreen.kt`（支持在「PRO」、已发放特殊铭牌及「暂不佩戴」间切换，Pro 用户默认优先佩戴 `PRO`）
  - **小程序待办要点**：后续如需在「我的」页展示铭牌，直接读取 `/api/couple/me` 返回的 `self_is_pro` 与 `self_badge_text`（按逗号/换行拆分为可选铭牌列表，默认优先佩戴 `PRO`）

- [x] **[Android v1.4.0] 全局 UTC+8 时区显示修复（家务打卡记录等）与服务端定时任务时区对齐**（日期：2026-12-23）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - `server/pb_hooks/` 定时任务调整为 `0 1 * * *`（对应北京时间 UTC+8 09:00）
    - `Dockerfile` 与 `docker-compose.yml` 新增 `TZ=Asia/Shanghai`
  - **Android 参考文件**：`DateCalculator.kt`（`formatUtcToLocalDateTime` / `formatUtcToLocalDate`）、`HouseScreen.kt`、`HomeScreen.kt`、`ProfileViewModel.kt`、`DiaryRepository.kt`、`DiaryViewModel.kt`
  - **小程序实现说明**：`utils/date.ts` 新增 `parseUtcDate` / `formatUtcToLocalDateTime` / `formatUtcToLocalDate` / `formatUtcToLocalTime`，修复家务打卡记录、券包到期日、积分流水、日记、公告、足迹与相对时间的 UTC+8 本地时区显示

- [x] **[Android v1.4.0] 首页在一起卡片 4 套排版样式与细节优化**（日期：2026-12-23）
  - **涉及端**：Android / MiniProgram（本地视觉样式，暂不跨端同步）
  - **后端接口变化**：无（纯本地 `heroCardLayout` 与统计日记数、足迹数、已完成待办数，支持点击快捷跳转）
  - **详情**：
    - 提供 4 套样式（经典居中 / 双人画报 / 杂志大数字 / 紧凑横幅）
    - 「我的 - 个性化设置」入口文案统一为「自定义首页天数卡片」
  - **小程序实现说明**：`stores/theme.ts` 新增 `heroCardLayout`（4 套排版），`personalize/index.vue` 支持切换排版，`home/index.vue` 支持统计跳转（含跳转至日记待办 Tab）

- [x] **[Android v1.4.0] 待办移至日记页、起止时间（HH:mm）、待办/心情日历可展开收起与过渡动画**（日期：2026-12-24）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000021_todo_end_time.js`：`todos` 新增 `end_time`（TextField，向后兼容），配合 `due`（`YYYY-MM-DD HH:mm`）支持精确到分的起止时间段
    - 更新 `backup.pb.js`：导出/导入 `todos.end_time`
  - **详情**：
    - 「待办」移入日记页（顶栏双 Tab `日记 | 待办`），「家」精简为 3 Tab（`家务 / 商店 / 券包`）
    - 待办页支持 `日程 / 未完成 / 已完成` 子菜单，新增/编辑待办支持 `HH:mm` 起止时间选择器
    - 待办日历与首页心情日历均支持默认单行周视图 ↔ 下拉/点击底部把手展开完整月视图
  - **小程序实现说明**：移除原隐藏日记开关（日记与待办永久默认显示）；新增 `DiaryTodoSection.vue` 集成日程周/月日历与起止时间，`house/index.vue` 精简为 3 Tab，`home/index.vue` 心情日历支持周/月折叠展开

- [x] **[Android v1.4.0] 地图首次自动缩放、日记自动跳转最新与多图滑动预览、评论防连点/回复指定用户/删评确认**（日期：2026-12-24）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000022_diary_comment_reply.js`：`diary_comments` 新增可选 `reply_to_name`（TextField，向后兼容）
    - 更新 `backup.pb.js`：导出/导入 `diary_comments.reply_to_name`
  - **小程序实现说明**：
    - `map/index.vue` 首次进入按双方有效定位自动缩放（< 500m 居中 15 级，否则 `includePoints`）
    - `diary/index.vue` & `diary-edit/index.vue` 发布后及首次进入自动定位到最新日记；`LivePhotoModal.vue` 支持多图滑动与长按识别；评论防连点、点击评论回复指定用户（`A 回复 B：内容`）及删评弹窗确认

### 后续版本增量登记（v1.3.0）

- [x] **[Android v1.3.0] 公告置顶与多图滑动、日记置顶、商店下架确认、Toast 切换修复、ZIP 媒体备份**（日期：2026-12-22）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增迁移 `1700000019_v13_features_schema.js`（均向后兼容）：
      - `announcements` 新增 `pinned`（BoolField）和 `images`（FileField，`maxSelect: 9`），保留原有 `image` / `image_url`
      - `diaries` 新增 `pinned`（BoolField）
    - 新增迁移 `1700000020_announcements_multi_url_and_order.js`：`announcements.image_url` 扩展为支持多行/逗号分隔多图的 TextField
    - 更新 `backup.pb.js`：导出/导入增加 `diaries.pinned` 与 `diary_comments.images`
  - **Android 参考文件**：`HomeScreen.kt`、`HomeRepository.kt`、`DiaryScreen.kt`、`DiaryViewModel.kt`、`DiaryDao.kt`、`HouseScreen.kt`、`BackupZipHelper.kt`、`ProfileViewModel.kt`、`ProfileScreen.kt`
  - **小程序实现说明**：
    - 公告按 `-pinned,-created` 排序，置顶公告在未读顶栏常驻展示并带「置顶」徽标（已读后不再重复自动弹窗），详情支持多图 `<swiper>` 滑动与 `previewImage` 大图浏览
    - 写/改日记支持「置顶这篇日记」开关，日记列表优先置顶排序并显示「置顶」徽标
    - 商店「下架」增加二次确认弹窗
    - 数据备份支持「仅图片链接 (.json)」与「包含图片 (.zip)」两种导出模式（基于 `fflate` 打包，支持 `wx.shareFileMessage` 发送与 `wx.chooseMessageFile` 导入并自动重传媒体，兼容 Android ZIP 格式）

### 后续版本增量登记（v1.2.x）
- [x] **[Android v1.2.x] 液态玻璃质感（Liquid Glass）**（日期：2026-12-20）
  - **涉及端**：Android / MiniProgram（本地视觉样式，暂不跨端同步）
  - **后端接口变化**：无
  - **小程序实现说明**：保留微信原生 TabBar，将半透明磨砂（`backdrop-filter`）、高光描边与可调模糊度/透光度应用于全局卡片、胶囊、图标按钮与悬浮按钮

- [x] **[Android v1.2.x] 自定义 APP 全局背景（仅本地保存）**（日期：2026-12-20）
  - **涉及端**：Android / MiniProgram（本地个性化，暂不跨端同步）
  - **后端接口变化**：无
  - **小程序实现说明**：支持默认纯色、方格纸、点阵纸、相册自定义图片（保存至本地文件目录）及柔和度/蒙层滑块；为控制主包体积不超 2MB，小程序端不内置 3 张预设背景图

- [x] **[Android v1.2.x] 纪念日分类（全部 / 即将到来 / 里程碑 / 已过去）、手动设为里程碑与首次初始化里程碑**（日期：2026-12-20）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：`anniversaries` 集合新增向后兼容字段 `is_milestone`（布尔，默认 `false`），`couples` 集合新增 `milestones_seeded`（布尔，默认 `false`）；新增迁移脚本 `1700000016_anniversary_milestone.js`、`1700000018_couple_milestones_seeded.js`，`couple.pb.js`（配合 `milestone_helper.js`）仅在首次设置 `start_date` 时将初始周年与整千天里程碑作为真实记录写入 `anniversaries`，后续不再自动生成
  - **小程序实现说明**：首页纪念日增加 4 个分类筛选标签（全部 / 即将到来 / 里程碑 / 已过去），添加/编辑支持「设为里程碑」开关，所有里程碑均直接读取后端记录；同步修复每日心情卡片长文本截断溢出问题

- [x] **[Android v1.2.x] 多语言切换（跟随系统 / 简体中文 / English / 日本語）**（日期：2026-12-16）
  - **涉及端**：Android / MiniProgram
  - **后端接口变化**：无（纯客户端本地化与品牌名 `我们俩` / `Us Two` / `ふたり`）
  - **Android 参考文件**：`core/i18n/AppLanguage.kt`、`core/i18n/AppStrings.kt`、`core/i18n/LanguagePickerDialog.kt`
  - **小程序待办要点**：如后续小程序需国际化，可按同款词典结构同步

### 后续版本增量登记（v1.2.0）
- [x] **[Android v1.2.0] 系统公告、日记日期时分与评论图片、实况照片、相册跳转、人机伴侣**（日期：2026-12-14）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：
    - 新增 `announcements` 集合（`title`、`content`、`image`、`image_url`、`published`），客户端只读拉取 `published=true`
    - 扩展 `diary_comments`：`content` 改为非必填，新增 `images` JSON 数组字段
    - 扩展 `users.is_bot` 与 `couples.is_bot_partner`，新增 `POST /api/couple/pair-bot`、`POST /api/couple/update-bot`、`GET /api/couple/me` 返回 `is_bot_partner`（均向后兼容）
  - **Android 参考文件**：`HomeScreen.kt`、`DiaryScreen.kt`、`AlbumScreen.kt`、`PairingScreen.kt`、`ProfileScreen.kt`、`MotionPhotoUtils.kt`、`LivePhotoViewer.kt`
  - **小程序待办要点**：
    - 首页右上角通知按钮、未读/历史公告弹窗、启动自动弹出最新未读公告与已读标记
    - 写日记支持选日期（默认今天）并精确到 `HH:mm`；评论支持加图（最多 3 张）与预览
    - 照片墙点击底部内容跳转对应日记或地图 Pin
    - 支持人机伴侣配对并在设置中修改人机头像与昵称（实况照片按微信小程序平台能力适配）

### 后续版本增量登记模板（v1.2+ 示例，新增时复制使用）
```markdown
- [ ] **[Android v1.2.0] 功能名称**（日期：YYYY-MM-DD）
  - **涉及端**：Android / Server / MiniProgram
  - **后端接口变化**：无 / 新增 `POST /api/...`（向后兼容）
  - **Android 参考文件**：`android/app/src/main/java/...`
  - **小程序待办要点**：简要描述 UI 与交互要求
```

---

## 4. 已知平台差异速查

| 能力项 | Android 端实现 | 微信小程序端实现 | 注意事项 |
| :--- | :--- | :--- | :--- |
| 空间绑定 | 6 位邀请码生成与输入 | 微信好友转发卡片一键关联 + 6 位邀请码配对 | 小程序由服务端 `show_friend_pairing` 控制显隐（默认关闭），避免审核期触发微信 2.1 类目误判 |
| 消息推送 | 后台保活 + 本地/推送通知 + 自启动权限引导 | 一次性订阅消息（服务端下发） | 小程序需在关键点击操作时调用 `wx.requestSubscribeMessage` 收集授权 |
| 本地缓存与离线 | Room 本地数据库 + 离线图片缓存清理 | `uni.setStorageSync` 轻量缓存 | 切后台恢复时主动拉取 `/api/couple/me` 校验绑定状态 |
| 应用更新 | `UpdateDialog` 检查更新 + 手动下载链接 | 微信客户端自动更新（`UpdateManager` 检测新版本提示重启） | 小程序无需自建下载页与服务器设置弹窗 |
| 定位与地图 | `LocationManager` + 坐标转换 + 高德 3D 地图 SDK | `wx.getLocation(type: 'gcj02')` + 原生 `<map>` | 微信返回的 `gcj02` 坐标与高德坐标系一致，可直接与 Android 端互通 |
| 文件直传 | OkHttp `PUT` 到预签名 URL | 读取临时文件为 `ArrayBuffer` 后 `uni.request` `PUT` | 需将对象存储域名加入微信后台 `request` 合法域名列表 |
| 内容合规 | 个人/自用安装包无平台内容审核 | 微信过审要求接入文本/图片安全检测与功能远程开关 | 服务端提供 `msgSecCheck` 代理及 `miniprogram_config` 开关（免登录 `/api/wechat/public-config`）：`show_diary` 控制底栏与各处日记入口显隐、`diary_unavailable` 控制 `diary`/`diary-edit` 页内容是否显示「功能暂未开放」、`show_partner_card` 控制「我的」页伴侣关系卡片显隐（默认关闭）、`show_friend_pairing` 控制关联页微信好友快捷关联、待接受邀请与 6 位邀请码配对卡片显隐（默认关闭）、`show_solo_pairing` 控制关联页单人体验模式卡片显隐（默认关闭；关闭时显示「开始使用」一键初始化入口）、`show_map` 控制底栏与各处地图/足迹入口显隐（默认关闭）、`show_album` 控制我们的相册入口显隐（默认关闭）、`show_sponsor` 控制支持作者入口显隐（默认关闭）、`show_home` 控制首页 Tab 显隐（默认关闭；关闭时自动跳转至默认可用 Tab）、`show_house` 控制家 Tab 显隐（默认关闭） |
