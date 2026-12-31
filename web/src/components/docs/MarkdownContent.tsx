import { isValidElement, useState, type ReactNode } from "react";
import Markdown from "react-markdown";
import remarkGfm from "remark-gfm";
import { Check, Copy } from "lucide-react";
import { toast } from "sonner";
import { slugifyHeading } from "@/data/docs";
import { copyText } from "@/lib/clipboard";

function extractPlainText(node: ReactNode): string {
  if (typeof node === "string" || typeof node === "number") {
    return String(node);
  }
  if (Array.isArray(node)) {
    return node.map(extractPlainText).join("");
  }
  if (isValidElement<{ children?: ReactNode }>(node)) {
    return extractPlainText(node.props.children);
  }
  return "";
}

function CodeBlock({
  className,
  children,
}: {
  className?: string;
  children?: ReactNode;
}) {
  const [copied, setCopied] = useState(false);
  const langMatch = /language-([\w-]+)/.exec(className || "");
  const lang = langMatch?.[1] || "text";
  const codeText = extractPlainText(children).replace(/\n$/, "");

  const handleCopy = async () => {
    const ok = await copyText(codeText);
    if (ok) {
      setCopied(true);
      toast("已复制代码块内容");
      setTimeout(() => setCopied(false), 1800);
    } else {
      toast("复制失败，请手动选择复制");
    }
  };

  return (
    <div className="my-4 overflow-hidden rounded-2xl border border-border bg-secondary/70">
      <div className="flex items-center justify-between border-b border-border bg-secondary px-4 py-2 text-xs text-muted-foreground">
        <span className="font-mono uppercase tracking-wider">{lang}</span>
        <button
          type="button"
          onClick={handleCopy}
          className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-xs font-medium text-foreground transition-colors hover:bg-accent cursor-pointer"
        >
          {copied ? (
            <>
              <Check className="size-3.5 text-emerald-600 dark:text-emerald-400" />
              已复制
            </>
          ) : (
            <>
              <Copy className="size-3.5" />
              复制
            </>
          )}
        </button>
      </div>
      <pre className="overflow-x-auto p-4 text-xs leading-relaxed text-foreground sm:text-sm">
        <code className="font-mono">{codeText}</code>
      </pre>
    </div>
  );
}

export function MarkdownContent({ content }: { content: string }) {
  const headingCounts = new Map<string, number>();

  const nextHeadingId = (children: ReactNode) => {
    const text = extractPlainText(children).trim();
    const base = slugifyHeading(text) || "section";
    const seen = headingCounts.get(base) ?? 0;
    headingCounts.set(base, seen + 1);
    return seen === 0 ? base : `${base}-${seen}`;
  };

  return (
    <div className="space-y-4 text-sm leading-7 text-foreground sm:text-[15px]">
      <Markdown
        remarkPlugins={[remarkGfm]}
        components={{
          h2: ({ children }) => {
            const id = nextHeadingId(children);
            return (
              <h2
                id={id}
                className="scroll-mt-20 border-b border-border pb-2 pt-4 text-xl font-semibold tracking-tight text-foreground first:pt-0 sm:text-2xl"
              >
                {children}
              </h2>
            );
          },
          h3: ({ children }) => {
            const id = nextHeadingId(children);
            return (
              <h3
                id={id}
                className="scroll-mt-20 pt-2 text-base font-semibold tracking-tight text-foreground sm:text-lg"
              >
                {children}
              </h3>
            );
          },
          p: ({ children }) => (
            <p className="leading-7 text-foreground/95">{children}</p>
          ),
          ul: ({ children }) => (
            <ul className="my-3 list-disc space-y-1.5 pl-5 text-foreground/95">
              {children}
            </ul>
          ),
          ol: ({ children }) => (
            <ol className="my-3 list-decimal space-y-1.5 pl-5 text-foreground/95">
              {children}
            </ol>
          ),
          li: ({ children }) => <li className="leading-7">{children}</li>,
          blockquote: ({ children }) => (
            <blockquote className="my-4 rounded-r-2xl border-l-4 border-primary bg-accent/55 px-4 py-3 text-sm text-foreground/90 [&>p]:m-0">
              {children}
            </blockquote>
          ),
          a: ({ href, children }) => (
            <a
              href={href}
              target={href?.startsWith("#") ? undefined : "_blank"}
              rel={href?.startsWith("#") ? undefined : "noopener noreferrer"}
              className="font-medium text-accent-foreground underline decoration-primary/60 underline-offset-4 hover:decoration-accent-foreground"
            >
              {children}
            </a>
          ),
          table: ({ children }) => (
            <div className="my-4 overflow-x-auto rounded-2xl border border-border">
              <table className="w-full border-collapse text-left text-xs sm:text-sm">
                {children}
              </table>
            </div>
          ),
          thead: ({ children }) => (
            <thead className="bg-secondary text-foreground">{children}</thead>
          ),
          th: ({ children }) => (
            <th className="border-b border-border px-3.5 py-2.5 font-semibold whitespace-nowrap">
              {children}
            </th>
          ),
          td: ({ children }) => (
            <td className="border-b border-border/70 px-3.5 py-2.5 align-top">
              {children}
            </td>
          ),
          pre: ({ children }) => {
            if (
              isValidElement<{ className?: string; children?: ReactNode }>(
                children
              )
            ) {
              return (
                <CodeBlock className={children.props.className}>
                  {children.props.children}
                </CodeBlock>
              );
            }
            return <CodeBlock>{children}</CodeBlock>;
          },
          code: ({ className, children }) => (
            <code
              className={
                className ||
                "rounded-md border border-border bg-secondary px-1.5 py-0.5 font-mono text-[0.85em] text-accent-foreground"
              }
            >
              {children}
            </code>
          ),
          hr: () => <hr className="my-6 border-border" />,
        }}
      >
        {content}
      </Markdown>
    </div>
  );
}
