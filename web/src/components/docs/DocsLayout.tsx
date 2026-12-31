import { useMemo, useState } from "react";
import {
  ArrowLeft,
  ChevronLeft,
  ChevronRight,
  Menu,
  Search,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Separator } from "@/components/ui/separator";
import { DocsChangelogBlock } from "@/components/docs/DocsChangelogBlock";
import { DocsQrEmbed } from "@/components/docs/DocsQrEmbed";
import { MarkdownContent } from "@/components/docs/MarkdownContent";
import {
  ALL_DOCS,
  DOC_GROUPS,
  extractToc,
  getDocBySlug,
} from "@/data/docs";
import type {
  AppVersionRecord,
  VersionFetchStatus,
} from "@/hooks/useAppVersions";
import { cn } from "@/lib/utils";

interface DocsLayoutProps {
  slug: string;
  onSelectDoc: (slug: string) => void;
  onBackHome: () => void;
  versionStatus: VersionFetchStatus;
  versionItems: AppVersionRecord[];
  versionError: string;
  isWeChat: boolean;
  onReloadVersions: () => void;
  onOpenWxGuide: () => void;
}

function SidebarNav({
  activeSlug,
  query,
  onQueryChange,
  onSelectDoc,
  onBackHome,
}: {
  activeSlug: string;
  query: string;
  onQueryChange: (q: string) => void;
  onSelectDoc: (slug: string) => void;
  onBackHome: () => void;
}) {
  const normalized = query.trim().toLowerCase();

  const filteredGroups = useMemo(() => {
    if (!normalized) return DOC_GROUPS;
    return DOC_GROUPS.map((group) => ({
      ...group,
      items: group.items.filter(
        (item) =>
          item.title.toLowerCase().includes(normalized) ||
          item.summary.toLowerCase().includes(normalized) ||
          item.content.toLowerCase().includes(normalized)
      ),
    })).filter((group) => group.items.length > 0);
  }, [normalized]);

  return (
    <div className="flex flex-col gap-4">
      <Button
        variant="outline"
        size="sm"
        className="w-full justify-start"
        onClick={onBackHome}
      >
        <ArrowLeft className="size-4" />
        返回下载首页
      </Button>

      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
        <input
          type="search"
          value={query}
          onChange={(e) => onQueryChange(e.target.value)}
          placeholder="搜索文档标题或内容..."
          aria-label="搜索文档"
          className="h-9 w-full rounded-xl border border-border bg-card pl-9 pr-3 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring"
        />
      </div>

      <nav aria-label="文档目录" className="space-y-5">
        {filteredGroups.length === 0 ? (
          <p className="px-2 text-xs text-muted-foreground">
            未找到匹配「{query}」的文档
          </p>
        ) : (
          filteredGroups.map((group) => (
            <div key={group.id} className="space-y-1.5">
              <div className="px-2.5 text-xs font-semibold tracking-wider text-muted-foreground">
                {group.title}
              </div>
              <div className="space-y-0.5">
                {group.items.map((item) => {
                  const active = item.slug === activeSlug;
                  return (
                    <button
                      key={item.slug}
                      type="button"
                      onClick={() => onSelectDoc(item.slug)}
                      className={cn(
                        "flex w-full items-center rounded-xl px-3 py-2 text-left text-sm transition-colors cursor-pointer",
                        active
                          ? "bg-accent font-semibold text-accent-foreground"
                          : "text-foreground/80 hover:bg-secondary hover:text-foreground"
                      )}
                    >
                      {item.title}
                    </button>
                  );
                })}
              </div>
            </div>
          ))
        )}
      </nav>
    </div>
  );
}

export function DocsLayout({
  slug,
  onSelectDoc,
  onBackHome,
  versionStatus,
  versionItems,
  versionError,
  isWeChat,
  onReloadVersions,
  onOpenWxGuide,
}: DocsLayoutProps) {
  const [query, setQuery] = useState("");
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const doc = getDocBySlug(slug);
  const toc = useMemo(() => extractToc(doc.content), [doc.content]);

  const currentIdx = ALL_DOCS.findIndex((item) => item.slug === doc.slug);
  const prevDoc = currentIdx > 0 ? ALL_DOCS[currentIdx - 1] : null;
  const nextDoc =
    currentIdx >= 0 && currentIdx < ALL_DOCS.length - 1
      ? ALL_DOCS[currentIdx + 1]
      : null;

  const handleSelect = (nextSlug: string) => {
    setMobileMenuOpen(false);
    onSelectDoc(nextSlug);
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 pb-16 sm:px-6 sm:py-8">
      <div className="mb-4 flex items-center justify-between gap-2 lg:hidden">
        <Button
          variant="outline"
          size="sm"
          onClick={() => setMobileMenuOpen(true)}
        >
          <Menu className="size-4" />
          文档目录
        </Button>
        <Button variant="ghost" size="sm" onClick={onBackHome}>
          <ArrowLeft className="size-4" />
          返回首页
        </Button>
      </div>

      <div className="grid gap-8 lg:grid-cols-[240px_minmax(0,1fr)] xl:grid-cols-[240px_minmax(0,1fr)_210px]">
        <aside className="hidden lg:block">
          <div className="sticky top-20 max-h-[calc(100vh-6rem)] overflow-y-auto pr-1">
            <SidebarNav
              activeSlug={doc.slug}
              query={query}
              onQueryChange={setQuery}
              onSelectDoc={handleSelect}
              onBackHome={onBackHome}
            />
          </div>
        </aside>

        <article className="min-w-0">
          <Card className="p-5 sm:p-8">
            <header className="mb-6 space-y-2 border-b border-border pb-5">
              <div className="text-xs font-medium text-accent-foreground">
                {doc.group}
              </div>
              <h1 className="text-2xl font-bold tracking-tight text-foreground sm:text-3xl">
                {doc.title}
              </h1>
              <p className="text-sm text-muted-foreground">{doc.summary}</p>
            </header>

            {doc.embed === "changelog" && (
              <DocsChangelogBlock
                status={versionStatus}
                items={versionItems}
                errorMessage={versionError}
                isWeChat={isWeChat}
                onReload={onReloadVersions}
                onOpenWxGuide={onOpenWxGuide}
              />
            )}

            <MarkdownContent content={doc.content} />

            {(doc.embed === "community" || doc.embed === "sponsor") && (
              <DocsQrEmbed type={doc.embed} />
            )}

            <Separator className="my-8" />

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {prevDoc ? (
                <button
                  type="button"
                  onClick={() => handleSelect(prevDoc.slug)}
                  className="flex flex-col items-start gap-1 rounded-2xl border border-border bg-secondary/55 p-4 text-left transition-colors hover:bg-accent cursor-pointer"
                >
                  <span className="inline-flex items-center gap-1 text-xs text-muted-foreground">
                    <ChevronLeft className="size-3.5" />
                    上一篇
                  </span>
                  <span className="text-sm font-semibold text-foreground">
                    {prevDoc.title}
                  </span>
                </button>
              ) : (
                <div className="hidden sm:block" />
              )}

              {nextDoc && (
                <button
                  type="button"
                  onClick={() => handleSelect(nextDoc.slug)}
                  className="flex flex-col items-end gap-1 rounded-2xl border border-border bg-secondary/55 p-4 text-right transition-colors hover:bg-accent cursor-pointer"
                >
                  <span className="inline-flex items-center gap-1 text-xs text-muted-foreground">
                    下一篇
                    <ChevronRight className="size-3.5" />
                  </span>
                  <span className="text-sm font-semibold text-foreground">
                    {nextDoc.title}
                  </span>
                </button>
              )}
            </div>
          </Card>
        </article>

        <aside className="hidden xl:block">
          <div className="sticky top-20 space-y-2.5">
            <div className="text-xs font-semibold tracking-wider text-muted-foreground">
              本页目录
            </div>
            {toc.length === 0 ? (
              <p className="text-xs text-muted-foreground">暂无子标题</p>
            ) : (
              <ul className="space-y-1.5 border-l border-border pl-3 text-xs">
                {toc.map((heading) => (
                  <li
                    key={heading.id}
                    className={heading.level === 3 ? "pl-3" : undefined}
                  >
                    <button
                      type="button"
                      onClick={() => {
                        const el = document.getElementById(heading.id);
                        el?.scrollIntoView({ behavior: "smooth" });
                      }}
                      className="text-left leading-relaxed text-muted-foreground transition-colors hover:text-foreground cursor-pointer"
                    >
                      {heading.text}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </aside>
      </div>

      <Dialog open={mobileMenuOpen} onOpenChange={setMobileMenuOpen}>
        <DialogContent className="max-w-sm max-h-[82vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>文档目录</DialogTitle>
          </DialogHeader>
          <SidebarNav
            activeSlug={doc.slug}
            query={query}
            onQueryChange={setQuery}
            onSelectDoc={handleSelect}
            onBackHome={() => {
              setMobileMenuOpen(false);
              onBackHome();
            }}
          />
        </DialogContent>
      </Dialog>
    </div>
  );
}
