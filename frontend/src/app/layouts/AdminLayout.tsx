import { useState } from "react";
import { cn } from "cn";
import { LogOut, Menu, ShoppingCart, X } from "lucide-react";
import { NavLink, Outlet, useNavigate } from "react-router";
import { Can, hasPermission, useLogoutMutation, useMeQuery } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";
import { ADMIN_NAV_GROUPS } from "./adminNavConfig";

export const AdminLayout = () => {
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
          "no-print fixed inset-y-0 left-0 z-30 flex w-64 flex-col border-r border-border bg-background transition-transform lg:static lg:translate-x-0",
          sidebarOpen ? "translate-x-0" : "-translate-x-full",
        )}
      >
        <div className="flex h-14 items-center justify-between border-b border-border px-4">
          <span className="text-base font-semibold tracking-tight">Ágora POS</span>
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
          className="flex flex-1 flex-col gap-4 overflow-y-auto p-3"
          aria-label="Navegación administrativa"
        >
          <Can permission="ventas:crear">
            <NavLink
              to="/pos"
              onClick={() => setSidebarOpen(false)}
              className="flex items-center justify-center gap-2 rounded-lg bg-primary px-3 py-2 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90"
            >
              <ShoppingCart className="size-4 shrink-0" />
              <span>Abrir Mostrador POS</span>
            </NavLink>
          </Can>

          {ADMIN_NAV_GROUPS.map((group) => {
            const visibleItems = group.items.filter((item) =>
              hasPermission(usuario, {
                permission: item.permission,
                anyPermission: item.anyPermission,
                role: item.role,
                anyRole: item.anyRole,
              }),
            );
            if (visibleItems.length === 0) {
              return null;
            }

            return (
              <div key={group.label} className="flex flex-col gap-1">
                <span className="px-3 text-[11px] font-semibold tracking-wider text-muted-foreground uppercase">
                  {group.label}
                </span>
                {visibleItems.map(({ to, label, icon: Icon, end }) => (
                  <NavLink
                    key={to}
                    to={to}
                    end={end}
                    onClick={() => setSidebarOpen(false)}
                    className={({ isActive }) =>
                      cn(
                        "flex items-center gap-2.5 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors",
                        isActive
                          ? "bg-primary/10 text-primary"
                          : "text-muted-foreground hover:bg-muted hover:text-foreground",
                      )
                    }
                  >
                    <Icon className="size-4 shrink-0" />
                    <span>{label}</span>
                  </NavLink>
                ))}
              </div>
            );
          })}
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
              {logoutMutation.isPending ? "Cerrando sesión..." : "Cerrar sesión"}
            </span>
          </Button>
        </div>
      </aside>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="no-print flex h-14 items-center justify-between border-b border-border bg-background px-4">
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
