import { useEffect, useState } from "react";
import { BookOpen, Github, Moon, Sun } from "lucide-react";
import { Button } from "@/components/ui/button";
import { BrandMark } from "@/components/BrandMark";
import type { Theme } from "@/hooks/useTheme";
import { cn } from "@/lib/utils";

interface NavbarProps {
  theme: Theme;
  onToggleTheme: () => void;
  view: "home" | "docs";
  onNavigateHome: (anchor?: string) => void;
  onNavigateDocs: () => void;
}

const HOME_ANCHORS = [
  { anchor: "download", label: "下载" },
  { anchor: "community", label: "小程序与交流群" },
  { anchor: "releases", label: "更新日志" },
];

export function Navbar({
  theme,
  onToggleTheme,
  view,
  onNavigateHome,
  onNavigateDocs,
}: NavbarProps) {
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 8);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  return (
    <header
      className={cn(
        "sticky top-0 z-40 transition-all duration-300 backdrop-blur-xl",
        scrolled
          ? "border-b border-border bg-background/75 shadow-[0_1px_16px_rgba(0,0,0,0.03)] dark:shadow-[0_1px_16px_rgba(0,0,0,0.3)]"
          : "border-b border-transparent bg-background/60"
      )}
    >
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
        <a
          href="#download"
          onClick={(e) => {
            e.preventDefault();
            onNavigateHome();
          }}
          className="flex items-center gap-2.5 text-foreground no-underline transition-opacity hover:opacity-85"
        >
          <span className="flex size-8 items-center justify-center overflow-hidden rounded-full border border-border bg-card shadow-xs">
            <BrandMark className="size-8" />
          </span>
          <span className="text-base font-semibold tracking-tight">
            我们俩
          </span>
        </a>

        <nav
          aria-label="页面导航"
          className="hidden items-center gap-8 text-sm font-medium text-muted-foreground md:flex"
        >
          {HOME_ANCHORS.map((item) => (
            <a
              key={item.anchor}
              href={`#${item.anchor}`}
              onClick={(e) => {
                e.preventDefault();
                onNavigateHome(item.anchor);
              }}
              className="transition-colors duration-200 hover:text-foreground"
            >
              {item.label}
            </a>
          ))}
          <a
            href="#/docs/server-selection"
            onClick={(e) => {
              e.preventDefault();
              onNavigateDocs();
            }}
            className={cn(
              "inline-flex items-center gap-1.5 transition-colors duration-200 hover:text-foreground",
              view === "docs" && "font-semibold text-accent-foreground"
            )}
          >
            <BookOpen className="size-3.5" />
            文档
          </a>
        </nav>

        <div className="flex items-center gap-2">
          <Button
            variant={view === "docs" ? "secondary" : "ghost"}
            size="sm"
            onClick={onNavigateDocs}
            className="md:hidden"
          >
            <BookOpen className="size-3.5" />
            文档
          </Button>
          <Button
            variant="ghost"
            size="icon"
            asChild
            aria-label="GitHub 开源仓库"
            title="GitHub 开源仓库"
            className="size-9 text-muted-foreground hover:text-foreground"
          >
            <a
              href="https://github.com/bocchi66/couple-app"
              target="_blank"
              rel="noopener noreferrer"
            >
              <Github className="size-4" />
            </a>
          </Button>
          <Button
            variant="outline"
            size="icon"
            onClick={onToggleTheme}
            aria-label={theme === "dark" ? "切换到浅色模式" : "切换到深色模式"}
            title={theme === "dark" ? "切换到浅色模式" : "切换到深色模式"}
            className="size-9"
          >
            {theme === "dark" ? (
              <Sun className="size-4 text-amber-300" />
            ) : (
              <Moon className="size-4 text-muted-foreground" />
            )}
          </Button>
        </div>
      </div>
    </header>
  );
}
