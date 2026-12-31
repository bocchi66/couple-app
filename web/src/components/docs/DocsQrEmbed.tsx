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

interface QrCardData {
  id: string;
  title: string;
  subtitle: string;
  src: string;
  alt: string;
  tip: string;
}

const COMMUNITY_QRS: QrCardData[] = [
  {
    id: "group-wx",
    title: "微信交流群",
    subtitle: "使用交流 · 问题反馈",
    src: "./images/qrcodes/group-wx.png",
    alt: "我们俩微信交流群二维码",
    tip: "微信扫一扫或长按识别，加入「我们俩」微信交流群",
  },
  {
    id: "group-douyin",
    title: "抖音交流群",
    subtitle: "使用交流 · 问题反馈",
    src: "./images/qrcodes/group-douyin.png",
    alt: "我们俩抖音交流群二维码",
    tip: "抖音扫一扫或保存图片识别，加入「我们俩」抖音交流群",
  },
];

const SPONSOR_QRS: QrCardData[] = [
  {
    id: "sponsor-wx",
    title: "微信赞赏",
    subtitle: "感谢支持开源项目",
    src: "./images/qrcodes/sponsor-weixin.webp",
    alt: "微信赞赏码",
    tip: "微信扫一扫或长按识别赞赏码，请作者喝杯咖啡",
  },
  {
    id: "sponsor-alipay",
    title: "支付宝赞赏",
    subtitle: "感谢支持开源项目",
    src: "./images/qrcodes/sponsor-alipay.webp",
    alt: "支付宝收款码",
    tip: "支付宝扫一扫或保存图片识别，支持项目持续维护",
  },
];

export function DocsQrEmbed({ type }: { type: "community" | "sponsor" }) {
  const [selected, setSelected] = useState<QrCardData | null>(null);
  const list = type === "community" ? COMMUNITY_QRS : SPONSOR_QRS;

  return (
    <div className="mt-6">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        {list.map((item) => (
          <Card key={item.id} className="flex flex-col justify-between">
            <CardHeader className="pb-3">
              <div className="flex items-center justify-between gap-2">
                <CardTitle className="text-base">{item.title}</CardTitle>
                <Badge variant="outline" className="font-normal">
                  {item.subtitle}
                </Badge>
              </div>
            </CardHeader>
            <CardContent className="flex flex-col items-center gap-3 text-center">
              <button
                type="button"
                onClick={() => setSelected(item)}
                className="group relative flex aspect-square w-full max-w-[220px] items-center justify-center rounded-[20px] border border-black/[0.04] bg-white p-5 shadow-[0_2px_10px_rgba(0,0,0,0.02)] transition-transform hover:scale-[1.015] cursor-pointer"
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
              <p className="text-xs leading-relaxed text-muted-foreground">
                {item.tip}
              </p>
            </CardContent>
          </Card>
        ))}
      </div>

      <Dialog
        open={Boolean(selected)}
        onOpenChange={(open) => {
          if (!open) setSelected(null);
        }}
      >
        <DialogContent className="max-w-sm text-center">
          {selected && (
            <>
              <DialogHeader className="text-center sm:text-center">
                <DialogTitle>{selected.title}</DialogTitle>
                <DialogDescription>{selected.subtitle}</DialogDescription>
              </DialogHeader>
              <div className="mx-auto flex aspect-square w-full max-w-[260px] items-center justify-center rounded-[22px] border border-black/[0.05] bg-white p-5 shadow-xs">
                <img
                  src={selected.src}
                  alt={selected.alt}
                  className="max-h-full max-w-full rounded-xl object-contain"
                />
              </div>
              <p className="text-xs leading-relaxed text-muted-foreground">
                {selected.tip}
              </p>
            </>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}
