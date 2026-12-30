import { cn } from "cn";
import {
  ChevronDown,
  PanelLeftClose,
  PanelLeftOpen,
  ShoppingCart,
  Store,
  X,
} from "lucide-react";
import { NavLink } from "react-router";
import { Can } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";
import type { AdminNavGroup, AdminNavItem } from "./adminNavConfig";

export interface VisibleNavGroup extends AdminNavGroup {
  visibleItems: readonly AdminNavItem[];
}

interface AdminSidebarProps {
  brandName: string;
  groups: readonly VisibleNavGroup[];
  activeGroupLabel: string | null;
  openGroup: string | null;
  onToggleGroup: (label: string) => void;
  collapsed: boolean;
  onToggleCollapsed: () => void;
  mobileOpen: boolean;
  onCloseMobile: () => void;
  reposicionCount: number;
}

export const AdminSidebar = ({
  brandName,
  groups,
  activeGroupLabel,
  openGroup,
  onToggleGroup,
  collapsed,
  onToggleCollapsed,
  mobileOpen,
  onCloseMobile,
  reposicionCount,
}: AdminSidebarProps) => {
  return (
    <>
      {mobileOpen && (
        <div
          aria-hidden="true"
          onClick={onCloseMobile}
          className="fixed inset-0 z-20 bg-black/40 lg:hidden"
        />
      )}

      <aside
        className={cn(
          "no-print fixed inset-y-0 left-0 z-30 flex shrink-0 flex-col border-r border-border bg-background transition-[width,transform] duration-150 lg:sticky lg:top-0 lg:h-screen lg:translate-x-0",
          collapsed ? "lg:w-16" : "lg:w-64",
          "w-64",
          mobileOpen ? "translate-x-0" : "-translate-x-full",
        )}
      >
        <div
          className={cn(
            "flex h-14 shrink-0 items-center border-b border-border px-3",
            collapsed ? "lg:justify-center" : "justify-between",
          )}
        >
          <span
            className={cn(
              "flex min-w-0 items-center gap-2 font-semibold tracking-tight",
              collapsed && "lg:hidden",
            )}
          >
            <Store className="size-4 shrink-0 text-primary" />
            <span className="truncate text-sm">{brandName}</span>
          </span>

          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            onClick={onToggleCollapsed}
            aria-label={collapsed ? "Expandir menú lateral" : "Contraer menú lateral"}
            title={collapsed ? "Expandir menú" : "Contraer menú"}
            className="hidden lg:inline-flex"
          >
            {collapsed ? <PanelLeftOpen /> : <PanelLeftClose />}
          </Button>

          <Button
            type="button"
            variant="ghost"
            size="icon-sm"
            onClick={onCloseMobile}
            aria-label="Cerrar menú"
            className="lg:hidden"
          >
            <X />
          </Button>
        </div>

        <nav
          className="flex flex-1 flex-col gap-2 overflow-y-auto p-2.5"
          aria-label="Navegación administrativa"
        >
          <Can permission="ventas:crear">
            <NavLink
              to="/pos"
              onClick={onCloseMobile}
              title={collapsed ? "Abrir Mostrador POS" : undefined}
              aria-label={collapsed ? "Abrir Mostrador POS" : undefined}
              className={cn(
                "mb-1 flex items-center justify-center gap-2 rounded-lg bg-primary px-3 py-2 text-sm font-medium text-primary-foreground transition-colors hover:bg-primary/90",
                collapsed && "lg:px-0",
              )}
            >
              <ShoppingCart className="size-4 shrink-0" />
              <span className={cn(collapsed && "lg:hidden")}>
                Abrir Mostrador POS
              </span>
            </NavLink>
          </Can>

          {collapsed ? (
            <div className="hidden flex-col items-center gap-1 lg:flex">
              {groups.flatMap((group) =>
                group.visibleItems.map(({ to, label, icon: Icon, end }) => {
                  const showDot = to === "/admin/stock" && reposicionCount > 0;
                  return (
                    <NavLink
                      key={to}
                      to={to}
                      end={end}
                      title={label}
                      aria-label={label}
                      className={({ isActive }) =>
                        cn(
                          "relative flex size-9 items-center justify-center rounded-lg transition-colors",
                          isActive
                            ? "bg-primary/10 text-primary"
                            : "text-muted-foreground hover:bg-muted hover:text-foreground",
                        )
                      }
                    >
                      <Icon className="size-4 shrink-0" />
                      {showDot && (
                        <span
                          aria-label={`${reposicionCount} en reposición`}
                          className="absolute top-1.5 right-1.5 size-2 rounded-full bg-amber-500"
                        />
                      )}
                    </NavLink>
                  );
                }),
              )}
            </div>
          ) : null}

          <div className={cn("flex flex-col gap-2", collapsed && "lg:hidden")}>
            {groups.map((group) => {
              const isOpen = openGroup === group.label;
              const hasActiveChild = group.label === activeGroupLabel;

              return (
                <div key={group.label} className="flex flex-col gap-0.5">
                  <button
                    type="button"
                    aria-expanded={isOpen}
                    onClick={() => onToggleGroup(group.label)}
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
                      {group.visibleItems.map(({ to, label, icon: Icon, end }) => {
                        const showBadge =
                          to === "/admin/stock" && reposicionCount > 0;
                        return (
                          <NavLink
                            key={to}
                            to={to}
                            end={end}
                            onClick={onCloseMobile}
                            className={({ isActive }) =>
                              cn(
                                "flex items-center justify-between gap-2 rounded-lg px-3 py-1.5 text-sm font-medium transition-colors",
                                isActive
                                  ? "bg-primary/10 text-primary"
                                  : "text-muted-foreground hover:bg-muted hover:text-foreground",
                              )
                            }
                          >
                            <span className="flex min-w-0 items-center gap-2.5">
                              <Icon className="size-4 shrink-0" />
                              <span className="truncate">{label}</span>
                            </span>
                            {showBadge && (
                              <span className="shrink-0 rounded-full bg-amber-500/15 px-1.5 py-0.5 font-mono text-[11px] font-semibold text-amber-700 tabular-nums dark:text-amber-300">
                                {reposicionCount}
                              </span>
                            )}
                          </NavLink>
                        );
                      })}
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </nav>
      </aside>
    </>
  );
};
