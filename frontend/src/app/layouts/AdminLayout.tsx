import { useState } from "react";
import { cn } from "cn";
import { ChevronDown, LogOut, Menu, ShoppingCart, X } from "lucide-react";
import { NavLink, Outlet, useLocation, useNavigate } from "react-router";
import { Can, hasPermission, useLogoutMutation, useMeQuery } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";
import { ADMIN_NAV_GROUPS, type AdminNavGroup } from "./adminNavConfig";

const isItemActive = (pathname: string, to: string, end?: boolean): boolean => {
  if (end) return pathname === to;
  return pathname === to || pathname.startsWith(`${to}/`);
};

const findActiveGroupLabel = (
  groups: readonly (AdminNavGroup & { visibleItems: AdminNavGroup["items"] })[],
  pathname: string,
): string | null => {
  for (const group of groups) {
    if (group.visibleItems.some((item) => isItemActive(pathname, item.to, item.end))) {
      return group.label;
    }
  }
  return null;
};

export const AdminLayout = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [manualGroup, setManualGroup] = useState<{
    path: string;
    label: string | null;
  } | null>(null);
  const location = useLocation();
  const navigate = useNavigate();
  const { data: usuario } = useMeQuery();
  const logoutMutation = useLogoutMutation();

  const visibleGroups = ADMIN_NAV_GROUPS.map((group) => ({
    ...group,
    visibleItems: group.items.filter((item) =>
      hasPermission(usuario, {
        permission: item.permission,
        anyPermission: item.anyPermission,
        role: item.role,
        anyRole: item.anyRole,
      }),
    ),
  })).filter((group) => group.visibleItems.length > 0);

  const activeGroupLabel = findActiveGroupLabel(visibleGroups, location.pathname);
  const openGroup =
    manualGroup?.path === location.pathname
      ? manualGroup.label
      : activeGroupLabel;

  const toggleGroup = (label: string) => {
    setManualGroup({
      path: location.pathname,
      label: openGroup === label ? null : label,
    });
  };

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
          "no-print fixed inset-y-0 left-0 z-30 flex w-64 shrink-0 flex-col border-r border-border bg-background transition-transform lg:sticky lg:top-0 lg:h-screen lg:translate-x-0",
          sidebarOpen ? "translate-x-0" : "-translate-x-full",
        )}
      >
        <div className="flex h-14 shrink-0 items-center justify-between border-b border-border px-4">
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
          className="flex flex-1 flex-col gap-2 overflow-y-auto p-3"
          aria-label="Navegación administrativa"
        >
          <Can permission="ventas:crear">
            <NavLink
              to="/pos"
              onClick={() => setSidebarOpen(false)}
              className="mb-1 flex items-center justify-center gap-2 rounded-lg bg-primary px-3 py-2 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90"
            >
              <ShoppingCart className="size-4 shrink-0" />
              <span>Abrir Mostrador POS</span>
            </NavLink>
          </Can>

          {visibleGroups.map((group) => {
            const isOpen = openGroup === group.label;
            const hasActiveChild = group.label === activeGroupLabel;

            return (
              <div key={group.label} className="flex flex-col gap-0.5">
                <button
                  type="button"
                  aria-expanded={isOpen}
                  onClick={() => toggleGroup(group.label)}
                  className={cn(
                    "flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-xs font-semibold tracking-wider uppercase transition-colors",
                    hasActiveChild
                      ? "text-foreground"
                      : "text-muted-foreground hover:bg-muted/70 hover:text-foreground",
                  )}
                >
                  <span>{group.label}</span>
                  <ChevronDown
                    className={cn(
                      "size-3.5 shrink-0 transition-transform duration-150",
                      isOpen ? "rotate-0" : "-rotate-90",
                    )}
                  />
                </button>

                {isOpen && (
                  <div className="flex flex-col gap-0.5 pl-1">
                    {group.visibleItems.map(({ to, label, icon: Icon, end }) => (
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
                )}
              </div>
            );
          })}
        </nav>

        <div className="shrink-0 border-t border-border p-3">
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
