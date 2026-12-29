import { useState } from "react";
import { cn } from "cn";
import { Home, LogOut, Menu, Settings, X, type LucideIcon } from "lucide-react";
import { NavLink, Outlet, useNavigate } from "react-router";
import { Can, useLogoutMutation, useMeQuery } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";

interface NavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  permission?: string;
  role?: string;
  end?: boolean;
}

const NAV_ITEMS: readonly NavItem[] = [
  {
    to: "/",
    label: "Inicio",
    icon: Home,
    end: true,
  },
  {
    to: "/configuracion",
    label: "Configuracion",
    icon: Settings,
    end: true,
  },
];

export const AppLayout = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const navigate = useNavigate();
  const { data: usuario } = useMeQuery();
  const logoutMutation = useLogoutMutation();

  const handleLogout = () => {
    logoutMutation.mutate(undefined, {
      onSettled: () => {
        navigate("/login", { replace: true });
      },
    });
  };

  return (
    <div className="flex min-h-screen bg-muted/30 text-foreground">
      {sidebarOpen && (
        <div
          aria-hidden="true"
          onClick={() => setSidebarOpen(false)}
          className="fixed inset-0 z-20 bg-black/40 lg:hidden"
        />
      )}

      <aside
        className={cn(
          "fixed inset-y-0 left-0 z-30 flex w-60 flex-col border-r border-border bg-background transition-transform lg:static lg:translate-x-0",
          sidebarOpen ? "translate-x-0" : "-translate-x-full",
        )}
      >
        <div className="flex h-14 items-center justify-between border-b border-border px-4">
          <span className="text-base font-semibold tracking-tight">
            Ágora POS
          </span>
          <Button
            variant="ghost"
            size="icon-sm"
            onClick={() => setSidebarOpen(false)}
            aria-label="Cerrar menú"
            className="lg:hidden"
          >
            <X />
          </Button>
        </div>

        <nav
          className="flex flex-1 flex-col gap-1 p-3"
          aria-label="Navegación principal"
        >
          {NAV_ITEMS.map(({ to, label, icon: Icon, permission, role, end }) => (
            <Can key={to} permission={permission} role={role}>
              <NavLink
                to={to}
                end={end}
                onClick={() => setSidebarOpen(false)}
                className={({ isActive }) =>
                  cn(
                    "flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors",
                    isActive
                      ? "bg-primary/10 text-primary"
                      : "text-muted-foreground hover:bg-muted hover:text-foreground",
                  )
                }
              >
                <Icon className="size-4 shrink-0" />
                <span>{label}</span>
              </NavLink>
            </Can>
          ))}
        </nav>

        <div className="border-t border-border p-3">
          <Button
            variant="ghost"
            size="sm"
            disabled={logoutMutation.isPending}
            onClick={handleLogout}
            className="w-full justify-start text-muted-foreground hover:text-foreground"
          >
            <LogOut />
            <span>
              {logoutMutation.isPending
                ? "Cerrando sesión..."
                : "Cerrar sesión"}
            </span>
          </Button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 items-center justify-between border-b border-border bg-background px-4">
          <Button
            variant="ghost"
            size="icon-sm"
            onClick={() => setSidebarOpen(true)}
            aria-label="Abrir menú"
            className="lg:hidden"
          >
            <Menu />
          </Button>

          <div className="ml-auto flex items-center gap-3 text-right">
            <div className="flex flex-col leading-tight">
              <span className="text-sm font-medium text-foreground">
                {usuario?.nombreCompleto ?? usuario?.email}
              </span>
              {usuario?.roles && usuario.roles.length > 0 && (
                <span className="text-xs text-muted-foreground">
                  {usuario.roles.join(", ")}
                </span>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 md:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
