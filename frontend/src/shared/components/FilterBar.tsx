import { cn } from "cn";
import type { ReactNode } from "react";

interface FilterBarProps {
  className?: string;
  children: ReactNode;
}

export const FilterBar = ({ className, children }: FilterBarProps) => (
  <div
    className={cn(
      "flex flex-wrap items-end gap-3 rounded-xl border border-border bg-card p-4",
      className,
    )}
  >
    {children}
  </div>
);
