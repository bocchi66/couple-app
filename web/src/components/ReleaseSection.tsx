import { useState } from "react";
import {
  ChevronDown,
  Download,
  ExternalLink,
  Info,
  RefreshCw,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Collapsible,
  CollapsibleContent,
  CollapsibleTrigger,
} from "@/components/ui/collapsible";
import { Separator } from "@/components/ui/separator";
import { Skeleton } from "@/components/ui/skeleton";
import { RELATED_LINKS, SITE_INFO } from "@/data/site";
import {
  parseChangelogLines,
  type AppVersionRecord,
  type VersionFetchStatus,
} from "@/hooks/useAppVersions";
import { cn } from "@/lib/utils";

interface ReleaseSectionProps {
  status: VersionFetchStatus;
  items: AppVersionRecord[];
  latest: AppVersionRecord | null;
  errorMessage: string;
  isWeChat: boolean;
  onReload: () => void;
  onOpenWxGuide: () => void;
}

export function ReleaseSection({
  status,
  items,
  latest,
  errorMessage,
  isWeChat,
  onReload,
  onOpenWxGuide,
}: ReleaseSectionProps) {
  const [historyOpen, setHistoryOpen] = useState(false);

  const createdDate = latest?.created ? String(latest.created).slice(0, 10) : "";
  const changelogLines = parseChangelogLines(latest?.changelog);
  const olderVersions = items.slice(1);

  return (
    <section id="releases" className="grid gap-5 lg:grid-cols-12">
      <div className="space-y-5 lg:col-span-7">
        <Card>
          <CardHeader className="pb-3">
            <div className="flex items-center justify-between gap-2">
              <CardTitle>更新日志</CardTitle>
              {status === "ready" && createdDate && (
                <span className="text-xs font-medium tabular-nums text-muted-foreground">
                  发布于 {createdDate}
                </span>
              )}
            </div>
          </CardHeader>
          <CardContent>
            {status === "loading" && (
              <div className="space-y-2.5">
                <Skeleton className="h-4 w-full" />
                <Skeleton className="h-4 w-5/6" />
                <Skeleton className="h-4 w-2/3" />
              </div>
            )}

            {status === "empty" && (
              <div className="py-4 text-center text-sm text-muted-foreground">
                服务端 app_versions 表中还没有版本记录。
              </div>
            )}

            {status === "error" && (
              <div className="flex flex-col items-center gap-3 py-4 text-center">
                <p className="text-sm text-muted-foreground">{errorMessage}</p>
                <Button variant="secondary" size="sm" onClick={onReload}>
                  <RefreshCw className="size-3.5" />
                  重试
                </Button>
              </div>
            )}

            {status === "ready" && (
              <ul className="space-y-2">
                {changelogLines.map((line, i) => (
                  <li
                    key={i}
                    className="relative pl-4 text-sm leading-relaxed text-foreground break-words"
                  >
                    <span
                      aria-hidden="true"
                      className="absolute left-0 top-2.5 size-1.5 rounded-full bg-primary"
                    />
                    {line}
                  </li>
                ))}
              </ul>
            )}
          </CardContent>
        </Card>

        {olderVersions.length > 0 && (
          <Card>
            <Collapsible open={historyOpen} onOpenChange={setHistoryOpen}>
              <CollapsibleTrigger asChild>
                <button
                  type="button"
                  className="flex w-full items-center justify-between p-6 text-left cursor-pointer"
                >
                  <span className="text-lg font-semibold tracking-tight text-foreground">
                    历史版本
                  </span>
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-muted-foreground">
                    {historyOpen ? "收起" : `展开 (${olderVersions.length})`}
                    <ChevronDown
                      className={cn(
                        "size-4 transition-transform duration-200",
                        historyOpen && "rotate-180"
                      )}
                    />
                  </span>
                </button>
              </CollapsibleTrigger>

              <CollapsibleContent>
                <div className="px-6 pb-6">
                  <Separator className="mb-4" />
                  <div className="space-y-4">
                    {olderVersions.map((item) => {
                      const dateStr = item.created
                        ? ` · ${String(item.created).slice(0, 10)}`
                        : "";
                      return (
                        <div
                          key={item.id}
                          className="flex items-start justify-between gap-3"
                        >
                          <div className="min-w-0 flex-1">
                            <div className="text-sm font-semibold tabular-nums text-foreground">
                              v{item.version_name || "?"} (Build{" "}
                              {item.version_code || 0}){dateStr}
                            </div>
                            <div className="mt-1 whitespace-pre-line text-xs leading-relaxed text-muted-foreground">
                              {String(item.changelog || "").trim() ||
                                "常规更新"}
                            </div>
                          </div>
                          {item.apk_url && (
                            <Button
                              variant="secondary"
                              size="sm"
                              asChild
                              className="shrink-0"
                            >
                              <a
                                href={item.apk_url}
                                rel="noopener"
                                onClick={(e) => {
                                  if (isWeChat) {
                                    e.preventDefault();
                                    onOpenWxGuide();
                                  }
                                }}
                              >
                                <Download className="size-3.5" />
                                下载
                              </a>
                            </Button>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              </CollapsibleContent>
            </Collapsible>
          </Card>
        )}
      </div>

      <div className="space-y-5 lg:col-span-5">
        <Card>
          <CardHeader className="pb-3">
            <CardTitle>相关链接</CardTitle>
          </CardHeader>
          <CardContent className="space-y-2.5">
            {RELATED_LINKS.map((link) => (
              <a
                key={link.url}
                href={link.url}
                target={link.internal ? undefined : "_blank"}
                rel={link.internal ? undefined : "noopener noreferrer"}
                className="flex items-center justify-between gap-3 rounded-2xl border border-border bg-secondary/70 p-3.5 transition-colors hover:bg-accent"
              >
                <div className="min-w-0 flex-1">
                  <div className="text-sm font-semibold text-foreground">
                    {link.title}
                  </div>
                  <div className="mt-0.5 truncate text-xs text-muted-foreground">
                    {link.description}
                  </div>
                </div>
                <span className="inline-flex shrink-0 items-center gap-1 text-xs font-semibold text-accent-foreground">
                  {link.actionText}
                  <ExternalLink className="size-3.5" />
                </span>
              </a>
            ))}
          </CardContent>
        </Card>

        <Card className="bg-secondary/50 p-4">
          <div className="flex items-start gap-2.5 text-xs leading-relaxed text-muted-foreground">
            <Info className="mt-0.5 size-4 shrink-0 text-accent-foreground" />
            <p>{SITE_INFO.footerTip}</p>
          </div>
        </Card>
      </div>
    </section>
  );
}
