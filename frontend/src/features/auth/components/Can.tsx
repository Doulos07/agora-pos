import type { ReactNode } from "react";
import { usePermission, type PermissionCheck } from "../hooks/usePermission";

interface CanProps extends PermissionCheck {
  children: ReactNode;
  fallback?: ReactNode;
}

export const Can = ({
  permission,
  role,
  fallback = null,
  children,
}: CanProps) => {
  const allowed = usePermission({ permission, role });
  return allowed ? <>{children}</> : <>{fallback}</>;
};
