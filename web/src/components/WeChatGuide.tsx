import { AlertTriangle, Copy, ExternalLink } from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { copyText } from "@/lib/clipboard";

export function WeChatBanner({ onOpenGuide }: { onOpenGuide: () => void }) {
  return (
    <button
      type="button"
      onClick={onOpenGuide}
      className="flex w-full items-start gap-3 rounded-2xl border border-amber-500/30 bg-amber-50/90 p-3.5 text-left text-sm text-amber-900 transition-colors hover:bg-amber-100/80 dark:bg-amber-950/50 dark:text-amber-200 dark:hover:bg-amber-950/70 cursor-pointer"
    >
      <AlertTriangle className="mt-0.5 size-4 shrink-0 text-amber-600 dark:text-amber-400" />
      <div className="flex-1 leading-relaxed">
        <div className="font-semibold">检测到你在微信内打开</div>
        <div className="text-xs opacity-90 sm:text-sm">
          微信内置浏览器无法直接下载 APK，请点击右上角「···」选择「在浏览器打开」。
        </div>
      </div>
      <ExternalLink className="mt-0.5 size-4 shrink-0 opacity-70" />
    </button>
  );
}

interface WeChatGuideDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function WeChatGuideDialog({
  open,
  onOpenChange,
}: WeChatGuideDialogProps) {
  const handleCopyPage = async () => {
    const ok = await copyText(window.location.href);
    toast(
      ok
        ? "已复制页面链接，请粘贴到浏览器打开"
        : "复制失败，请长按地址栏手动复制"
    );
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-sm">
        <DialogHeader>
          <DialogTitle>请在浏览器中打开下载</DialogTitle>
          <DialogDescription>
            微信内不支持直接下载 Android 安装包，按以下三步即可完成安装：
          </DialogDescription>
        </DialogHeader>
        <ol className="space-y-2.5 rounded-2xl border bg-secondary/70 p-4 text-sm text-foreground">
          <li>
            1. 点击页面右上角 <strong>「···」</strong> 菜单按钮
          </li>
          <li>
            2. 选择 <strong>「在浏览器打开」</strong>（如系统浏览器、Chrome 等）
          </li>
          <li>
            3. 在浏览器中点击下载即可安装「我们俩」Android 版
          </li>
        </ol>
        <DialogFooter className="flex-row gap-2 sm:justify-between">
          <Button
            type="button"
            variant="default"
            className="flex-1"
            onClick={handleCopyPage}
          >
            <Copy className="size-4" />
            复制本页链接
          </Button>
          <Button
            type="button"
            variant="secondary"
            className="flex-1"
            onClick={() => onOpenChange(false)}
          >
            我知道了
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
