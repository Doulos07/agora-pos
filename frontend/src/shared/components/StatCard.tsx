import type { ReactNode } from "react";
import { Card, CardContent } from "@/shared/components/ui/card";

interface StatCardProps {
  label: ReactNode;
  value: ReactNode;
  footer?: ReactNode;
}

export const StatCard = ({ label, value, footer }: StatCardProps) => (
  <Card>
    <CardContent className="flex flex-col gap-1 p-4">
      <div className="text-xs text-muted-foreground">{label}</div>
      <div className="font-mono text-xl font-semibold tabular-nums">
        {value}
      </div>
      {footer && <div className="pt-1">{footer}</div>}
    </CardContent>
  </Card>
);
