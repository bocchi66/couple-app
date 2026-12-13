# 「我们俩」微信小程序开发规划与交接文档

> 本文档用于在全新对话窗口中快速接手 `miniprogram/` 的开发。请在新窗口中打开仓库根目录 `E:\Project\Android\couple-app`，并让 AI 先阅读本文档与 `docs/PLATFORM_SYNC.md`。

---

## 1. 总体定位与技术栈

- **产品名称**：我们俩（情侣空间，与 Android 端 v1.1.0 数据互通）
- **发布主体**：个人主体公开上线
- **代码位置**：Monorepo 架构，位于仓库根目录下的 `miniprogram/`
- **后端复用**：直接共用现有 `server/`（PocketBase v0.25.9 + `pb_hooks/` + `pb_migrations/`，已支持 `STORAGE_PROVIDER=tencent|aliyun|qiniu` 多云对象存储）
- **前端框架**：`uni-app`（Vue 3 + TypeScript + Vite）
- **登录体系**：微信小程序一键登录（`wx.login` 获取 `code` 换取 `users.wx_openid`），并支持绑定/关联已有邮箱账号，确保与 Android 端同一对情侣数据无缝互通
- **一期目标**：功能全量对齐 Android **v1.1.0**（含未绑定浏览、解绑与自动恢复历史数据、实时位置与全国地图、日记编辑与足迹跳转、照片墙聚合、家务/待办/商店/券包完整能力）

---

## 2. 开发前准备清单（人工配置项）

在正式提审上线前，需在微信公众平台与云服务侧完成以下准备：

1. **小程序注册与 ICP 备案**
   - 注册个人主体微信小程序，获取 `AppID` 与 `AppSecret`（配置到 `server/.env`）。
   - 完成工信部小程序 ICP 备案（通常需数天至两周，建议尽早发起）。
2. **服务类目选择（规避个人主体审核风险）**
   - 选择 **工具 -> 备忘录 / 日历 / 生活服务** 等个人主体允许的类目。
   - **避免**选择社交、论坛、社区/UGC 类目，否则个人主体无法通过审核；文案与功能聚焦“双人私人备忘/生活记录”。
3. **用户隐私保护指引与位置权限申请**
   - 在微信公众平台完善《小程序用户隐私保护指引》，声明收集的信息类型（微信登录信息、位置信息、相册/文件上传等）。
   - 在小程序后台「开发管理 -> 接口设置」申请开通 `wx.getLocation`（用于实时位置与足迹定位）。
4. **HTTPS 合法域名白名单**
   - 在微信公众平台「开发管理 -> 开发设置 -> 服务器域名」配置：
     - `request` 合法域名：PocketBase 服务端 HTTPS 域名、以及直传预签名 `PUT` 对应的对象存储域名（COS / OSS / 七牛 S3）。
     - `uploadFile` / `downloadFile` 合法域名：对应的对象存储域名与 PocketBase 域名。
5. **地图与 POI 搜索 WebAPI Key**
   - 准备高德地图或腾讯位置服务的 WebAPI Key，配置在 `server/.env` 中，由后端 `wechat.pb.js` 代理 POI 搜索（避免前端暴露 Key，也避免微信小程序域外域名限制）。
6. **订阅消息模板（替代 Android 后台常驻推送）**
   - 在微信公众平台申请一次性订阅消息模板（如：新日记提醒、待办截止/打卡提醒、对方心情更新提醒），获取模板 ID 后写入 `server/.env`。

---

## 3. 六阶段开发路线图

### Phase 1：后端扩展与小程序工程初始化
- **后端迁移**：新增 `server/pb_migrations/1700000014_wechat_miniapp_schema.js`，为 `users` 集合新增 `wx_openid` 字段（唯一索引/可空）。
- **后端接口**：新增 `server/pb_hooks/wechat.pb.js`：
  - `POST /api/wechat/login`：接收 `wx.login` 的 `code`，换取 `openid` 并签发 PocketBase JWT（未注册时自动创建或返回待绑定状态）。
  - `POST /api/wechat/bind-email`：将当前微信账号与已有邮箱账号绑定，或为微信账号补充邮箱密码。
  - `GET /api/wechat/poi-search`：代理高德/腾讯 POI 搜索接口。
  - `POST /api/wechat/msg-sec-check`（及发帖/写日记前校验）：调用微信 `msgSecCheck` 内容安全接口（个人主体过审必备）。
  - 订阅消息发送封装：在关键事件（如对方打卡、发布日记）时触发微信订阅消息。
- **前端工程**：在 `miniprogram/` 初始化 `uni-app`（Vue 3 + TypeScript + Vite）项目，封装：
  - PocketBase REST 请求客户端（自动携带 `Authorization` Token、统一错误映射）。
  - 预签名 `PUT` 直传工具（读取文件 `ArrayBuffer` 后通过 `uni.request({ method: 'PUT', data: arrayBuffer })` 上传至 COS/OSS/七牛，完全复用 `/api/upload/sign`）。

### Phase 2：认证、配对与解绑恢复闭环
- 微信一键登录页 + 邮箱登录切换 + 邮箱账号绑定弹窗。
- 未绑定引导状态：支持暂不绑定邀请码进入小程序（仅开放修改个人信息，与 Android v1.0 一致）。
- 创建/输入邀请码配对，展示在一起日期设置。
- 软解绑（`POST /api/couple/unbind`）与重新绑定自动恢复历史数据（复用 `POST /api/couple/join` 后端逻辑）。
- 伴侣解绑状态同步检测（进入页面/切回前台检查 `/api/couple/me`，对方解绑后自动退回待绑定界面）。

### Phase 3：首页与个性化设置
- 首页在一起天数实时计时器（严格对齐 `YYYY-MM-DD` 日期解析，避免时区偏移变成当天日期）。
- 纪念日管理（引入 `lunar-javascript` 支持农历/公历纪念日倒计时）。
- 每日心情日历、近期动态流。
- 个性化设置：首页顶栏文字、天数卡片背景图、主题外观切换。

### Phase 4：日记与照片墙
- 日记列表、新建、编辑、删除；统一复用 Emoji 选择器组件。
- 日记关联足迹地点，点击可跳转至地图 Tab 并定位到对应 Pin 点。
- 照片墙：聚合展示日记照片与地图足迹照片，支持按来源筛选（全部 / 日记 / 足迹）与大图预览。

### Phase 5：地图与实时位置
- 基于原生 `<map>` 组件实现全国默认视图（不自动放大到单个地点）。
- 足迹 Pin 点展示、点击查看详情与照片、通过后端代理搜索 POI 并添加足迹。
- 实时位置：通过 `wx.getLocation` 上报自身位置、拉取伴侣位置、渲染双方头像 Marker 及距离状态栏。

### Phase 6：家（待办/家务/商店/券包）、我的与过审合规
- **家页面**：使用 `<swiper>` 实现「待办 / 家务 / 商店 / 券包」4 个 Tab 左右滑动切换，全 Tab 支持关键词搜索。
  - **待办**：新建（截止日期可选今天，关联家务完整列表）、编辑、删除二次确认、已过期标记、已完成一键折叠与一键清理。
  - **家务**：打卡记录支持“撤回”（`POST /api/chore/withdraw`）与对方确认，家务项删除二次确认。
  - **商店与券包**：积分兑换、券包核销与搜索。
- **我的页面**：个人资料编辑、修改密码、数据备份与恢复、GitHub 项目地址展示、赞助二维码弹窗（对应 `docs/qrcode/`）。
- **合规与提审**：接入文本/图片内容安全检测（`msgSecCheck`），补全隐私弹窗与位置授权拒绝兜底提示，真机体验版全流程走查后提交微信审核。

---

## 4. 新窗口开工提示词模板

打开新对话窗口（工作区指向 `E:\Project\Android\couple-app`）后，可直接发送以下内容：

> 请先阅读 `docs/MINIPROGRAM_PLAN.md` 和 `docs/PLATFORM_SYNC.md`，确认技术方案与双端同步规范。然后我们开始执行 **Phase 1**：搭建 `miniprogram/` 的 uni-app（Vue 3 + TypeScript + Vite）基础工程，并完成 `server/` 的微信登录迁移与钩子接口。
