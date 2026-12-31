import { Download, RefreshCw } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import {
  parseChangelogLines,
  type AppVersionRecord,
  type VersionFetchStatus,
} from "@/hooks/useAppVersions";

interface DocsChangelogBlockProps {
  status: VersionFetchStatus;
  items: AppVersionRecord[];
  errorMessage: string;
  isWeChat: boolean;
  onReload: () => void;
  onOpenWxGuide: () => void;
}

export function DocsChangelogBlock({
  status,
  items,
  errorMessage,
  isWeChat,
  onReload,
  onOpenWxGuide,
}: DocsChangelogBlockProps) {
  return (
    <div className="mb-8 space-y-4">
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-xl font-semibold tracking-tight text-foreground sm:text-2xl">
          Android 版本发布时间线
        </h2>
        <Badge variant="outline">实时同步服务端</Badge>
      </div>

      {status === "loading" && (
        <Card className="space-y-3 p-5">
          <Skeleton className="h-5 w-44" />
          <Skeleton className="h-4 w-full" />
          <Skeleton className="h-4 w-4/5" />
        </Card>
      )}

      {status === "empty" && (
        <Card className="p-6 text-center text-sm text-muted-foreground">
          服务端 app_versions 表中还没有版本记录。
        </Card>
      )}

      {status === "error" && (
        <Card className="flex flex-col items-center gap-3 p-6 text-center">
          <p className="text-sm text-muted-foreground">{errorMessage}</p>
          <Button variant="secondary" size="sm" onClick={onReload}>
            <RefreshCw className="size-3.5" />
            重新加载
          </Button>
        </Card>
      )}

      {status === "ready" && (
        <div className="space-y-3.5">
          {items.map((item, idx) => {
            const dateStr = item.created
              ? String(item.created).slice(0, 10)
              : "";
            const lines = parseChangelogLines(item.changelog);
            const isLatest = idx === 0;

            return (
              <Card key={item.id} className="p-5">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-lg font-semibold tabular-nums text-foreground">
                      v{item.version_name || "0.0.0"}
                    </span>
                    <Badge variant="secondary">
                      Build {item.version_code || 0}
                    </Badge>
                    {isLatest && <Badge variant="default">最新版本</Badge>}
                    {item.force && <Badge variant="accent">建议更新</Badge>}
                    {dateStr && (
                      <span className="text-xs text-muted-foreground">
                        {dateStr}
                      </span>
                    )}
                  </div>

                  {item.apk_url && (
                    <Button variant="secondary" size="sm" asChild>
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
                        下载 APK
                      </a>
                    </Button>
                  )}
                </div>

                <ul className="mt-3 space-y-1.5">
                  {lines.map((line, i) => (
                    <li
                      key={i}
                      className="relative pl-4 text-sm leading-relaxed text-foreground/90"
                    >
                      <span
                        aria-hidden="true"
                        className="absolute left-0 top-2.5 size-1.5 rounded-full bg-primary"
                      />
                      {line}
                    </li>
                  ))}
                </ul>
              </Card>
            );
          })}
        </div>
      )}
    </div>
  );
}
