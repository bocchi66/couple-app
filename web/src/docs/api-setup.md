所有服务端第三方能力均通过 `server/.env` 配置，按实际使用需求填写即可。

## 对象存储（必填其一）

应用内的日记配图、足迹照片、头像与打卡图片均通过预签名 URL 直传云端对象存储。通过 `STORAGE_PROVIDER` 选择服务商：

| 服务商 | `STORAGE_PROVIDER` | 必填环境变量 |
|---|---|---|
| 腾讯云 COS（默认） | `tencent` | `COS_SECRET_ID`、`COS_SECRET_KEY`、`COS_BUCKET`、`COS_REGION`、`COS_CDN_DOMAIN` |
| 阿里云 OSS | `aliyun` | `OSS_ACCESS_KEY_ID`、`OSS_ACCESS_KEY_SECRET`、`OSS_BUCKET`、`OSS_ENDPOINT`、`OSS_CDN_DOMAIN` |
| 七牛云 Kodo | `qiniu` | `QINIU_ACCESS_KEY`、`QINIU_SECRET_KEY`、`QINIU_BUCKET`、`QINIU_REGION`、`QINIU_PUBLIC_DOMAIN`、`QINIU_S3_ENDPOINT` |

> 注意：请在对应云厂商控制台为存储桶配置 **CORS 跨域规则**（允许 `PUT`、`GET` 方法），并确保用于签名直传的子账号密钥具备对象读写权限。

## 高德地图 Web 服务 API

用于地图页关键词 POI 搜索与逆地理编码（由 PocketBase 后端统一代理请求）：

- `AMAP_WEB_KEY`：在高德开放平台创建应用并添加「Web 服务」类型 Key。
- `AMAP_WEB_SECRET`：如果高德控制台开启了数字签名校验，则填写对应的签名密钥；未开启可留空。

## 极光推送 JPush（Android 后台消息提醒）

用于 Android 端在后台时接收互动、打卡、纪念日等通知推送：

- `JPUSH_APP_KEY`：极光控制台创建应用后获得的 AppKey。
- `JPUSH_MASTER_SECRET`：对应应用的 Master Secret。

## 微信小程序配置（使用小程序端时填写）

- `WX_APP_ID` / `WX_APP_SECRET`：微信公众平台小程序开发设置中的 AppID 与 AppSecret。
- `WX_SUBSCRIBE_MINIPROGRAM_STATE`：订阅消息跳转版本，可选 `developer`（开发版）、`trial`（体验版）、`formal`（正式版，默认）。
- `WX_SUBSCRIBE_TODO_TPL_ID`：共同待办一次性订阅消息模板 ID。
- `WX_SUBSCRIBE_ANNIVERSARY_TPL_ID`：纪念日一次性订阅消息模板 ID。
- 如需自定义模板字段映射，可参考 `server/.env.example` 中的 `WX_SUBSCRIBE_TODO_KEYS` 与 `WX_SUBSCRIBE_ANNIVERSARY_KEYS` 注释示例。
