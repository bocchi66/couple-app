import { useCallback, useEffect, useMemo, useState } from "react";

export interface AppVersionRecord {
  id: string;
  version_name?: string;
  version_code?: number;
  changelog?: string;
  apk_url?: string;
  force?: boolean;
  created?: string;
}

export type VersionFetchStatus = "loading" | "ready" | "empty" | "error";

export function parseChangelogLines(raw?: string): string[] {
  const text = String(raw || "").trim();
  if (!text) return ["包含体验优化与问题修复"];
  const lines = text
    .split(/\r?\n/)
    .map((line) => line.replace(/^\s*(?:[-*•]|\d+[.)、])\s*/, "").trim())
    .filter(Boolean);
  return lines.length > 0 ? lines : ["包含体验优化与问题修复"];
}

export function useAppVersions() {
  const [status, setStatus] = useState<VersionFetchStatus>("loading");
  const [items, setItems] = useState<AppVersionRecord[]>([]);
  const [errorMessage, setErrorMessage] = useState<string>("");

  const { apiUrl, isWeChat } = useMemo(() => {
    const params = new URLSearchParams(window.location.search);
    const rawApi = (params.get("api") || "").trim().replace(/\/+$/, "");
    return {
      apiUrl: `${rawApi}/api/collections/app_versions/records?sort=-version_code&perPage=10`,
      isWeChat:
        /MicroMessenger/i.test(navigator.userAgent || "") ||
        params.get("wx") === "1",
    };
  }, []);

  const reload = useCallback(async () => {
    setStatus("loading");
    setErrorMessage("");
    try {
      const res = await fetch(apiUrl, { cache: "no-store" });
      if (!res.ok) {
        throw new Error(`HTTP ${res.status}`);
      }
      const data = (await res.json()) as { items?: AppVersionRecord[] };
      const list = Array.isArray(data.items) ? data.items : [];
      if (list.length === 0) {
        setItems([]);
        setStatus("empty");
        return;
      }
      setItems(list);
      setStatus("ready");
    } catch (err) {
      const msg =
        err instanceof Error && err.message ? err.message : "网络异常";
      setErrorMessage(`无法连接 PocketBase 获取版本信息（${msg}）`);
      setStatus("error");
    }
  }, [apiUrl]);

  useEffect(() => {
    void reload();
  }, [reload]);

  return {
    status,
    items,
    latest: items[0] ?? null,
    errorMessage,
    isWeChat,
    reload,
  };
}
