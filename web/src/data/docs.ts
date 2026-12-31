import apiSetupMd from "@/docs/api-setup.md?raw";
import changelogMd from "@/docs/changelog.md?raw";
import communityMd from "@/docs/community.md?raw";
import deployMd from "@/docs/deploy.md?raw";
import faqMd from "@/docs/faq.md?raw";
import serverSelectionMd from "@/docs/server-selection.md?raw";
import sponsorMd from "@/docs/sponsor.md?raw";

export type DocEmbedType = "community" | "sponsor" | "changelog";

export interface DocItem {
  slug: string;
  title: string;
  group: string;
  summary: string;
  content: string;
  embed?: DocEmbedType;
}

export interface DocGroup {
  id: string;
  title: string;
  items: DocItem[];
}

export interface TocHeading {
  id: string;
  text: string;
  level: 2 | 3;
}

export function slugifyHeading(text: string): string {
  return text
    .trim()
    .toLowerCase()
    .replace(/[`*_~()[\]{}]/g, "")
    .replace(/\s+/g, "-")
    .replace(/[^\p{L}\p{N}-]/gu, "")
    .replace(/-+/g, "-")
    .replace(/^-|-$/g, "");
}

export function extractToc(markdown: string): TocHeading[] {
  const headings: TocHeading[] = [];
  const counts = new Map<string, number>();
  const lines = markdown.split(/\r?\n/);
  let inCodeFence = false;

  for (const line of lines) {
    if (/^\s*```/.test(line)) {
      inCodeFence = !inCodeFence;
      continue;
    }
    if (inCodeFence) continue;

    const match = /^(#{2,3})\s+(.+?)\s*$/.exec(line);
    if (!match) continue;
    const level = match[1].length as 2 | 3;
    const text = match[2].replace(/`/g, "").trim();
    const base = slugifyHeading(text) || "section";
    const seen = counts.get(base) ?? 0;
    counts.set(base, seen + 1);
    const id = seen === 0 ? base : `${base}-${seen}`;
    headings.push({ id, text, level });
  }

  return headings;
}

export const DOC_GROUPS: DocGroup[] = [
  {
    id: "deploy-guide",
    title: "部署指南",
    items: [
      {
        slug: "server-selection",
        title: "服务器选择",
        group: "部署指南",
        summary: "云服务器配置推荐、域名备案与防火墙端口规划",
        content: serverSelectionMd,
      },
      {
        slug: "deploy",
        title: "部署安装",
        group: "部署指南",
        summary: "Docker 启动 PocketBase、Nginx/宝塔反向代理及每日备份",
        content: deployMd,
      },
      {
        slug: "api-setup",
        title: "API 与密钥申请",
        group: "部署指南",
        summary: "对象存储、高德地图、极光推送与微信小程序环境变量说明",
        content: apiSetupMd,
      },
    ],
  },
  {
    id: "faq-support",
    title: "常见问题与支持",
    items: [
      {
        slug: "faq",
        title: "部署常见问题",
        group: "常见问题与支持",
        summary: "SSE 实时刷新、HTTPS、图片上传及双端互通排障指南",
        content: faqMd,
      },
      {
        slug: "community",
        title: "交流群与反馈",
        group: "常见问题与支持",
        summary: "微信交流群、抖音交流群二维码与问题反馈方式",
        content: communityMd,
        embed: "community",
      },
      {
        slug: "sponsor",
        title: "打赏支持",
        group: "常见问题与支持",
        summary: "如果你喜欢「我们俩」，欢迎请作者喝杯咖啡",
        content: sponsorMd,
        embed: "sponsor",
      },
    ],
  },
  {
    id: "releases",
    title: "版本动态",
    items: [
      {
        slug: "changelog",
        title: "更新日志",
        group: "版本动态",
        summary: "Android 版本历史时间线与小程序、服务端补充更新记录",
        content: changelogMd,
        embed: "changelog",
      },
    ],
  },
];

export const ALL_DOCS: DocItem[] = DOC_GROUPS.flatMap((group) => group.items);

export function getDocBySlug(slug: string): DocItem {
  return ALL_DOCS.find((doc) => doc.slug === slug) ?? ALL_DOCS[0];
}
