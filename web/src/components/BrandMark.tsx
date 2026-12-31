import { cn } from "@/lib/utils";

export function BrandMark({ className = "size-8" }: { className?: string }) {
  return (
    <img
      src="./images/icons/app-icon.webp"
      alt=""
      aria-hidden="true"
      className={cn("rounded-full object-cover", className)}
    />
  );
}
