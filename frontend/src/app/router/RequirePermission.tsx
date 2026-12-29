import { ShieldAlert } from "lucide-react";
import { Link, Outlet } from "react-router";
import { usePermission, type PermissionCheck } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";

interface RequirePermissionProps extends PermissionCheck {
  fallbackPath?: string;
}

export const RequirePermission = ({
  permission,
  anyPermission,
  role,
  anyRole,
  fallbackPath = "/",
}: RequirePermissionProps) => {
  const allowed = usePermission({ permission, anyPermission, role, anyRole });

  if (!allowed) {
    return (
      <section className="mx-auto flex max-w-md flex-col items-center gap-3 rounded-xl border border-border bg-card p-8 text-center shadow-sm">
        <ShieldAlert className="size-10 text-destructive" />
        <h1 className="text-lg font-semibold text-foreground">
          Permisos insuficientes
        </h1>
        <p className="text-sm text-muted-foreground">
          No tenés autorización para acceder a esta sección (403 Forbidden).
        </p>
        <Button render={<Link to={fallbackPath} />} nativeButton={false} variant="outline" size="sm">
          Volver al inicio
        </Button>
      </section>
    );
  }

  return <Outlet />;
};
