export interface QrItem {
  id: string;
  title: string;
  subtitle: string;
  src: string;
  alt: string;
  tip: string;
  square?: boolean;
}

export interface FeatureScreen {
  id: string;
  label: string;
  title: string;
  description: string;
  src: string;
}

export interface RelatedLink {
  title: string;
  url: string;
  actionText: string;
  description: string;
  internal?: boolean;
}

export const SITE_INFO = {
  name: "我们俩",
  subtitle: "只属于两个人的小世界",
  tagline: "纯净、无广告、私有部署的情侣日常记录与生活协作应用（Android APP + 微信小程序）",
  footerTip: "仅限 Android 客户端 · 安装时若系统提示「未知来源应用」，允许安装即可直接覆盖升级。",
};

export const MIRROR_LINKS = [
  {
    label: "百度网盘下载",
    url: "https://pan.baidu.com/s/1QSd1mohTi6lYJxgi94etNQ?pwd=2333",
  },
  {
    label: "夸克网盘下载",
    url: "https://pan.quark.cn/s/7a4ab00294f4?pwd=5NjA",
  },
];

export const RELATED_LINKS: RelatedLink[] = [
  {
    title: "站内部署与使用文档",
    url: "#/docs/deploy",
    actionText: "阅读",
    description: "服务器选择、部署安装、API 申请、FAQ 与打赏支持",
    internal: true,
  },
  {
    title: "GitHub 开源地址",
    url: "https://github.com/bocchi66/couple-app",
    actionText: "前往",
    description: "查看源码、Release 与项目文档",
  },
  {
    title: "服务端部署教程（小黑盒）",
    url: "https://www.xiaoheihe.cn/app/bbs/link/198940505",
    actionText: "查看",
    description: "PocketBase 私有化服务端图文部署指南",
  },
];

export const QR_ITEMS: QrItem[] = [
  {
    id: "miniprogram",
    title: "微信小程序",
    subtitle: "无需安装 · 微信扫码",
    src: "./images/qrcodes/minicode.png",
    alt: "我们俩微信小程序码",
    tip: "微信扫一扫或搜索“我们俩OvO”，即可体验「我们俩」小程序版",
    square: true,
  },
  {
    id: "group-wx",
    title: "微信交流群",
    subtitle: "使用交流 · 问题反馈",
    src: "./images/qrcodes/group-wx.png",
    alt: "我们俩微信交流群二维码",
    tip: "微信扫一扫或长按识别，加入「我们俩」微信交流群",
    square: false,
  },
  {
    id: "group-douyin",
    title: "抖音交流群",
    subtitle: "使用交流 · 问题反馈",
    src: "./images/qrcodes/group-douyin.png",
    alt: "我们俩抖音交流群二维码",
    tip: "抖音扫一扫或保存图片识别，加入「我们俩」抖音交流群",
    square: false,
  },
];

export const FEATURE_SCREENS: FeatureScreen[] = [
  {
    id: "home",
    label: "首页",
    title: "首页 · 天数与纪念日",
    description: "在一起计时卡片、公农历纪念日倒计时、今日心情与最近动态一目了然。",
    src: "./images/screenshots/home.webp",
  },
  {
    id: "diary",
    label: "日记",
    title: "日记 · 时光与相册",
    description: "支持共享与私密日记、高清配图、表情回应，并与地图足迹联动。",
    src: "./images/screenshots/diary.webp",
  },
  {
    id: "map",
    label: "地图",
    title: "地图 · 美食旅行足迹",
    description: "全国视图点亮城市足迹，支持前台实时位置共享与 POI 搜索选点。",
    src: "./images/screenshots/map.webp",
  },
  {
    id: "todo",
    label: "待办",
    title: "家 · 共同待办与奖励",
    description: "指派负责人、家务拍照打卡、积分账本与心愿券包，让协作更有仪式感。",
    src: "./images/screenshots/home-todo.webp",
  },
  {
    id: "theme",
    label: "装扮",
    title: "我的 · 个性化装扮",
    description: "多套主题色、浅色/深色模式、卡片样式及首页模块布局自由定制。",
    src: "./images/screenshots/theme.webp",
  },
];
