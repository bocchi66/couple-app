import { useState } from "react";
import { ZoomIn } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { QR_ITEMS, type QrItem } from "@/data/site";

export function CommunitySection() {
  const [selectedQr, setSelectedQr] = useState<QrItem | null>(null);

  return (
    <section id="community" className="space-y-6">
      <div className="space-y-1.5 px-1 text-center sm:text-left">
        <h2 className="text-2xl font-semibold tracking-tight text-foreground sm:text-3xl">
          小程序与交流群
        </h2>
        <p className="text-sm text-muted-foreground">
          支持微信小程序免安装体验，欢迎加入交流群反馈建议（点击二维码可放大）
        </p>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-3">
        {QR_ITEMS.map((item) => (
          <Card
            key={item.id}
            className="flex flex-col justify-between transition-all duration-300 hover:-translate-y-1 hover:shadow-[0_14px_36px_rgba(29,29,31,0.06)] dark:hover:shadow-[0_18px_44px_rgba(0,0,0,0.52)]"
          >
            <CardHeader className="pb-4">
              <div className="flex items-center justify-between gap-2">
                <CardTitle className="text-base">{item.title}</CardTitle>
                <Badge variant="outline" className="font-normal">
                  {item.subtitle}
                </Badge>
              </div>
            </CardHeader>

            <CardContent className="flex flex-1 flex-col items-center justify-between gap-4 text-center">
              <button
                type="button"
                onClick={() => setSelectedQr(item)}
                className="group relative flex aspect-square w-full max-w-[228px] items-center justify-center rounded-[20px] border border-black/[0.04] bg-white p-5 shadow-[0_2px_10px_rgba(0,0,0,0.02)] transition-transform duration-200 hover:scale-[1.015] cursor-pointer"
                aria-label={`放大查看${item.title}`}
              >
                <img
                  src={item.src}
                  alt={item.alt}
                  loading="lazy"
                  className="block max-h-full max-w-full rounded-lg object-contain"
                />
                <span className="absolute bottom-2.5 right-2.5 flex size-7 items-center justify-center rounded-full bg-black/55 text-white opacity-0 backdrop-blur-xs transition-opacity group-hover:opacity-100">
                  <ZoomIn className="size-3.5" />
                </span>
              </button>

              <p className="max-w-[240px] text-xs leading-relaxed text-muted-foreground">
                {item.tip}
              </p>
            </CardContent>
          </Card>
        ))}
      </div>

      <Dialog
        open={Boolean(selectedQr)}
        onOpenChange={(open) => {
          if (!open) setSelectedQr(null);
        }}
      >
        <DialogContent className="max-w-sm text-center">
          {selectedQr && (
            <>
              <DialogHeader className="text-center sm:text-center">
                <DialogTitle>{selectedQr.title}</DialogTitle>
                <DialogDescription>{selectedQr.subtitle}</DialogDescription>
              </DialogHeader>
              <div className="mx-auto flex aspect-square w-full max-w-[260px] items-center justify-center rounded-[22px] border border-black/[0.05] bg-white p-5 shadow-xs">
                <img
                  src={selectedQr.src}
                  alt={selectedQr.alt}
                  className="max-h-full max-w-full rounded-xl object-contain"
                />
              </div>
              <p className="text-xs leading-relaxed text-muted-foreground sm:text-sm">
                {selectedQr.tip}
              </p>
            </>
          )}
        </DialogContent>
      </Dialog>
    </section>
  );
}
