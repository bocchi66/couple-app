import { useState } from "react";
import { CommunitySection } from "@/components/CommunitySection";
import { DocsLayout } from "@/components/docs/DocsLayout";
import { HeroSection } from "@/components/HeroSection";
import { Navbar } from "@/components/Navbar";
import { ReleaseSection } from "@/components/ReleaseSection";
import { Toaster } from "@/components/ui/sonner";
import { WeChatBanner, WeChatGuideDialog } from "@/components/WeChatGuide";
import { useAppVersions } from "@/hooks/useAppVersions";
import { useHashRoute } from "@/hooks/useHashRoute";
import { useTheme } from "@/hooks/useTheme";

export function App() {
  const { theme, toggleTheme } = useTheme();
  const { route, navigateHome, navigateDoc } = useHashRoute();
  const { status, items, latest, errorMessage, isWeChat, reload } =
    useAppVersions();
  const [wxGuideOpen, setWxGuideOpen] = useState(false);

  return (
    <div className="relative min-h-screen overflow-x-clip bg-background text-foreground">
      <Navbar
        theme={theme}
        onToggleTheme={toggleTheme}
        view={route.view}
        onNavigateHome={navigateHome}
        onNavigateDocs={() => navigateDoc("server-selection")}
      />

      {route.view === "docs" ? (
        <DocsLayout
          slug={route.slug}
          onSelectDoc={navigateDoc}
          onBackHome={() => navigateHome()}
          versionStatus={status}
          versionItems={items}
          versionError={errorMessage}
          isWeChat={isWeChat}
          onReloadVersions={reload}
          onOpenWxGuide={() => setWxGuideOpen(true)}
        />
      ) : (
        <main className="mx-auto flex max-w-5xl flex-col gap-16 px-4 py-8 pb-20 sm:gap-20 sm:px-6 sm:py-12">
          {isWeChat && (
            <WeChatBanner onOpenGuide={() => setWxGuideOpen(true)} />
          )}

          <HeroSection
            status={status}
            latest={latest}
            isWeChat={isWeChat}
            onReload={reload}
            onOpenWxGuide={() => setWxGuideOpen(true)}
            onOpenDocs={() => navigateDoc("server-selection")}
          />

          <CommunitySection />

          <ReleaseSection
            status={status}
            items={items}
            latest={latest}
            errorMessage={errorMessage}
            isWeChat={isWeChat}
            onReload={reload}
            onOpenWxGuide={() => setWxGuideOpen(true)}
          />
        </main>
      )}

      <WeChatGuideDialog open={wxGuideOpen} onOpenChange={setWxGuideOpen} />
      <Toaster position="bottom-center" />
    </div>
  );
}

export default App;
