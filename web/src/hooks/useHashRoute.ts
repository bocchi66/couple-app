import { useCallback, useEffect, useState } from "react";

export type HashRoute =
  | { view: "home"; anchor: string }
  | { view: "docs"; slug: string };

const DEFAULT_DOC_SLUG = "server-selection";

function parseHash(rawHash: string): HashRoute {
  const hash = rawHash || "";
  if (hash === "#/docs" || hash === "#/docs/") {
    return { view: "docs", slug: DEFAULT_DOC_SLUG };
  }
  if (hash.startsWith("#/docs/")) {
    const slug = hash.slice("#/docs/".length).split("?")[0].replace(/\/+$/, "");
    return { view: "docs", slug: slug || DEFAULT_DOC_SLUG };
  }
  return { view: "home", anchor: hash.replace(/^#/, "") };
}

export function useHashRoute() {
  const [route, setRoute] = useState<HashRoute>(() =>
    parseHash(typeof window !== "undefined" ? window.location.hash : "")
  );

  useEffect(() => {
    const handleHashChange = () => {
      const next = parseHash(window.location.hash);
      setRoute(next);
      if (next.view === "docs") {
        window.scrollTo({ top: 0, behavior: "instant" });
      }
    };
    window.addEventListener("hashchange", handleHashChange);
    return () => window.removeEventListener("hashchange", handleHashChange);
  }, []);

  const navigateHome = useCallback((anchor?: string) => {
    const targetHash = anchor ? `#${anchor}` : "#download";
    if (window.location.hash !== targetHash) {
      window.location.hash = targetHash;
    } else {
      setRoute({ view: "home", anchor: anchor || "download" });
    }
    if (anchor) {
      requestAnimationFrame(() => {
        const el = document.getElementById(anchor);
        el?.scrollIntoView({ behavior: "smooth" });
      });
    } else {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  }, []);

  const navigateDoc = useCallback((slug: string = DEFAULT_DOC_SLUG) => {
    const targetHash = `#/docs/${slug}`;
    if (window.location.hash !== targetHash) {
      window.location.hash = targetHash;
    } else {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  }, []);

  return { route, navigateHome, navigateDoc };
}
