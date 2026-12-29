import type { ReactNode } from "react";
import { usePermission, type PermissionCheck } from "../hooks/usePermission";

interface CanProps extends PermissionCheck {
  children: ReactNode;
  fallback?: ReactNode;
}

export const Can = ({
  permission,
  anyPermission,
  role,
  anyRole,
  fallback = null,
  children,
}: CanProps) => {
  const allowed = usePermission({ permission, anyPermission, role, anyRole });
  return allowed ? <>{children}</> : <>{fallback}</>;
};
