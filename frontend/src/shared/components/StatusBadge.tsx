import { Badge } from "@/shared/components/ui/badge";

interface StatusBadgeProps {
  active: boolean;
  activeLabel?: string;
  inactiveLabel?: string;
}

export const StatusBadge = ({
  active,
  activeLabel = "Activo",
  inactiveLabel = "Inactivo",
}: StatusBadgeProps) => (
  <Badge variant={active ? "success" : "destructive"}>
    {active ? activeLabel : inactiveLabel}
  </Badge>
);
