import { useState } from "react";
import {
  BookOpen,
  Download,
  ExternalLink,
  Maximize2,
  RefreshCw,
} from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { FEATURE_SCREENS, MIRROR_LINKS, SITE_INFO } from "@/data/site";
import type {
  AppVersionRecord,
  VersionFetchStatus,
} from "@/hooks/useAppVersions";
import { cn } from "@/lib/utils";

interface HeroSectionProps {
  status: VersionFetchStatus;
  latest: AppVersionRecord | null;
  isWeChat: boolean;
  onReload: () => void;
  onOpenWxGuide: () => void;
  onOpenDocs: () => void;
}

export function HeroSection({
  status,
  latest,
  isWeChat,
  onReload,
  onOpenWxGuide,
  onOpenDocs,
}: HeroSectionProps) {
  const [activeScreenIdx, setActiveScreenIdx] = useState(0);
  const [zoomOpen, setZoomOpen] = useState(false);

  const activeScreen = FEATURE_SCREENS[activeScreenIdx] ?? FEATURE_SCREENS[0];
  const vName = latest?.version_name || "0.0.0";
  const vCode = latest?.version_code || 0;
  const createdDate = latest?.created ? String(latest.created).slice(0, 10) : "";
  const apkUrl = String(latest?.apk_url || "").trim();

  return (
    <section
      id="download"
      className="relative grid items-center gap-12 pt-4 pb-6 lg:grid-cols-12 lg:gap-12 lg:py-10"
    >
      {/* Mesh Gradient Ambient Glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -top-28 left-1/2 -z-10 h-[520px] w-[860px] -translate-x-1/2"
      >
        <div className="absolute left-6 top-8 size-80 rounded-full bg-[#F6C8D0]/45 blur-[110px] dark:bg-[#8E3F4B]/22" />
        <div className="absolute right-8 top-4 size-72 rounded-full bg-[#FADAC6]/45 blur-[110px] dark:bg-[#7B5237]/16" />
        <div className="absolute bottom-6 left-1/3 size-64 rounded-full bg-[#F6E7CA]/40 blur-[100px] dark:bg-[#5E4735]/14" />
      </div>

      {/* Left Open-Canvas Editorial Column */}
      <div className="flex flex-col items-center text-center lg:col-span-7 lg:items-start lg:text-left">
        <div className="animate-fade-up flex flex-wrap items-center justify-center gap-2 lg:justify-start">
          {status === "loading" && (
            <Badge variant="outline">正在获取最新版本...</Badge>
          )}
          {status === "empty" && (
            <Badge variant="outline">暂无已发布版本</Badge>
          )}
          {status === "error" && (
            <Badge variant="outline">版本信息读取失败</Badge>
          )}
          {status === "ready" && latest && (
            <>
              <Badge variant="secondary">
                v{vName} · Build {vCode}
              </Badge>
              {latest.force && <Badge variant="accent">建议更新</Badge>}
              {createdDate && (
                <Badge variant="outline">发布于 {createdDate}</Badge>
              )}
            </>
          )}
        </div>

        <h1 className="animate-fade-up delay-100 mt-5 text-5xl font-bold tracking-tight leading-[1.08] text-foreground sm:text-6xl">
          {SITE_INFO.name}
        </h1>

        <p className="animate-fade-up delay-100 mt-3 text-lg font-medium tracking-tight text-accent-foreground sm:text-xl">
          {SITE_INFO.subtitle}
        </p>

        <p className="animate-fade-up delay-200 mt-4 max-w-xl text-sm leading-relaxed text-muted-foreground sm:text-base">
          {SITE_INFO.tagline}
        </p>

        <div className="animate-fade-up delay-300 mt-8 flex w-full flex-col items-center gap-3.5 lg:items-start">
          <div className="flex w-full flex-col gap-3 sm:w-fit sm:min-w-[300px]">
            {status === "error" ? (
              <Button size="lg" className="w-full" onClick={onReload}>
                <RefreshCw className="size-4" />
                重新加载版本信息
              </Button>
            ) : status === "ready" && apkUrl ? (
              <Button size="lg" className="w-full" asChild>
                <a
                  href={apkUrl}
                  rel="noopener"
                  onClick={(e) => {
                    if (isWeChat) {
                      e.preventDefault();
                      onOpenWxGuide();
                    }
                  }}
                >
                  <Download className="size-4" />
                  {isWeChat
                    ? "点击查看下载方式（GitHub 下载源）"
                    : `下载 Android 版 (v${vName}) · GitHub 下载源`}
                </a>
              </Button>
            ) : (
              <Button size="lg" className="w-full" disabled>
                <Download className="size-4" />
                {status === "loading"
                  ? "加载版本信息中..."
                  : status === "empty"
                    ? "暂未提供下载"
                    : "未配置 APK 下载链接"}
              </Button>
            )}

            <Button variant="outline" size="lg" className="w-full" asChild>
              <a
                href="#/docs/server-selection"
                onClick={(e) => {
                  e.preventDefault();
                  onOpenDocs();
                }}
              >
                <BookOpen className="size-4" />
                开始部署
              </a>
            </Button>

            {/* Mirror Download Row */}
            <div className="grid w-full grid-cols-2 gap-3">
              {MIRROR_LINKS.map((mirror) => (
                <Button
                  key={mirror.label}
                  variant="secondary"
                  className="h-11 w-full rounded-2xl px-4 text-sm font-medium text-muted-foreground hover:text-foreground"
                  asChild
                >
                  <a
                    href={mirror.url}
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    <span>{mirror.label}</span>
                    <ExternalLink className="size-3.5 opacity-70" />
                  </a>
                </Button>
              ))}
            </div>
          </div>
        </div>
      </div>

      {/* Right Titanium Phone Mockup + Segmented Control */}
      <div className="animate-fade-up delay-200 flex flex-col items-center lg:col-span-5">
        <div className="animate-gentle-float relative w-full max-w-[276px]">
          {/* Metallic Titanium Outer Rim */}
          <div className="rounded-[2.85rem] bg-gradient-to-b from-black/15 via-black/5 to-black/15 p-[3px] shadow-[0_28px_65px_-14px_rgba(29,29,31,0.18),0_12px_28px_-10px_rgba(196,104,117,0.14)] dark:from-white/20 dark:via-white/5 dark:to-white/15 dark:shadow-[0_30px_70px_-14px_rgba(0,0,0,0.65)]">
            <div className="rounded-[2.7rem] bg-[#1C1C1E] p-2">
              <button
                type="button"
                onClick={() => setZoomOpen(true)}
                className="group relative block w-full overflow-hidden rounded-[2.2rem] bg-black cursor-pointer"
                aria-label={`放大查看 ${activeScreen.title}`}
              >
                <span
                  aria-hidden="true"
                  className="pointer-events-none absolute left-1/2 top-2.5 z-10 h-4 w-20 -translate-x-1/2 rounded-full bg-black/80"
                />
                <img
                  src={activeScreen.src}
                  alt={activeScreen.title}
                  className="aspect-[9/19.5] w-full object-cover transition-transform duration-300 group-hover:scale-[1.015]"
                />
                <span className="absolute bottom-3 right-3 flex size-8 items-center justify-center rounded-full bg-black/50 text-white opacity-0 backdrop-blur-md transition-opacity group-hover:opacity-100">
                  <Maximize2 className="size-3.5" />
                </span>
              </button>
            </div>
          </div>
        </div>

        {/* Frosted Segmented Control */}
        <div
          role="tablist"
          aria-label="应用界面预览切换"
          className="mt-5 inline-flex items-center gap-1 rounded-full border border-border bg-card/85 p-1 backdrop-blur-md shadow-xs"
        >
          {FEATURE_SCREENS.map((screen, idx) => {
            const active = idx === activeScreenIdx;
            return (
              <button
                key={screen.id}
                type="button"
                role="tab"
                aria-selected={active}
                onClick={() => setActiveScreenIdx(idx)}
                className={cn(
                  "rounded-full px-3.5 py-1.5 text-xs font-medium transition-all duration-200 cursor-pointer",
                  active
                    ? "bg-primary text-primary-foreground shadow-xs"
                    : "text-muted-foreground hover:text-foreground"
                )}
              >
                {screen.label}
              </button>
            );
          })}
        </div>
      </div>

      <Dialog open={zoomOpen} onOpenChange={setZoomOpen}>
        <DialogContent className="max-w-md p-5">
          <DialogHeader className="pr-6">
            <DialogTitle>{activeScreen.title}</DialogTitle>
            <DialogDescription>{activeScreen.description}</DialogDescription>
          </DialogHeader>
          <div className="mx-auto w-full max-w-[280px] overflow-hidden rounded-[22px] border border-border bg-secondary">
            <img
              src={activeScreen.src}
              alt={activeScreen.title}
              className="block h-auto w-full"
            />
          </div>
        </DialogContent>
      </Dialog>
    </section>
  );
}
