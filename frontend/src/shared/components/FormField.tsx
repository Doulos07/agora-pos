import { cn } from "cn";
import type { ReactNode } from "react";
import { Label } from "@/shared/components/ui/input";

interface FormFieldProps {
  htmlFor?: string;
  label: string;
  description?: string;
  error?: string;
  className?: string;
  children: ReactNode;
}

export const FormField = ({
  htmlFor,
  label,
  description,
  error,
  className,
  children,
}: FormFieldProps) => (
  <div className={cn("flex flex-col gap-1.5", className)}>
    <Label htmlFor={htmlFor}>{label}</Label>
    {children}
    {description && (
      <p className="text-xs text-muted-foreground">{description}</p>
    )}
    {error && <p className="text-xs text-destructive">{error}</p>}
  </div>
);
