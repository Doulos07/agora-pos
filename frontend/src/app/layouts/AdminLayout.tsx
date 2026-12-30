import { useEffect, useState } from "react";
import { Outlet, useLocation, useNavigate } from "react-router";
import {
  hasPermission,
  useLogoutMutation,
  useMeQuery,
  usePermission,
} from "@/features/auth";
import { useSesionCajaOperativaQuery } from "@/features/cajas";
import { useReposicionQuery } from "@/features/catalogo";
import { useConfiguracionQuery } from "@/features/configuracion";
import { ADMIN_NAV_GROUPS } from "./adminNavConfig";
import { AdminSidebar, type VisibleNavGroup } from "./AdminSidebar";
import { AdminTopBar } from "./AdminTopBar";
import { CommandPalette } from "./CommandPalette";

const SIDEBAR_COLLAPSED_KEY = "agora-sidebar-collapsed";

const getInitialCollapsed = (): boolean => {
  if (typeof window === "undefined") return false;
  return window.localStorage.getItem(SIDEBAR_COLLAPSED_KEY) === "true";
};

const isItemActive = (pathname: string, to: string, end?: boolean): boolean => {
  if (end) return pathname === to;
  return pathname === to || pathname.startsWith(`${to}/`);
};

const findActiveLocation = (
  groups: readonly VisibleNavGroup[],
  pathname: string,
): { groupLabel: string | null; itemLabel: string | null } => {
  let best: { groupLabel: string; itemLabel: string; length: number } | null =
    null;
  for (const group of groups) {
    for (const item of group.visibleItems) {
      if (isItemActive(pathname, item.to, item.end)) {
        if (!best || item.to.length > best.length) {
          best = {
            groupLabel: group.label,
            itemLabel: item.label,
            length: item.to.length,
          };
        }
      }
    }
  }
  return best
    ? { groupLabel: best.groupLabel, itemLabel: best.itemLabel }
    : { groupLabel: null, itemLabel: null };
};

export const AdminLayout = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(getInitialCollapsed);
  const [paletteOpen, setPaletteOpen] = useState(false);
  const [manualGroup, setManualGroup] = useState<{
    path: string;
    label: string | null;
  } | null>(null);

  const location = useLocation();
  const navigate = useNavigate();
  const { data: usuario } = useMeQuery();
  const { data: configuracion } = useConfiguracionQuery();
  const canOperateCaja = usePermission({ permission: "cajas:operar" });
  const canSeeProductos = usePermission({ permission: "productos:ver" });
  const { sesionActiva } = useSesionCajaOperativaQuery(canOperateCaja);
  const { data: reposicion = [] } = useReposicionQuery({
    enabled: canSeeProductos,
  });
  const logoutMutation = useLogoutMutation();

  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setPaletteOpen((prev) => !prev);
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, []);

  const visibleGroups: VisibleNavGroup[] = ADMIN_NAV_GROUPS.map((group) => ({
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

  const activeLocation = findActiveLocation(visibleGroups, location.pathname);
  const activeGroupLabel = activeLocation.groupLabel;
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

  const toggleCollapsed = () => {
    setCollapsed((prev) => {
      const next = !prev;
      window.localStorage.setItem(SIDEBAR_COLLAPSED_KEY, String(next));
      return next;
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
      <AdminSidebar
        brandName={configuracion?.nombreFantasia || "Ágora POS"}
        groups={visibleGroups}
        activeGroupLabel={activeGroupLabel}
        openGroup={openGroup}
        onToggleGroup={toggleGroup}
        collapsed={collapsed}
        onToggleCollapsed={toggleCollapsed}
        mobileOpen={sidebarOpen}
        onCloseMobile={() => setSidebarOpen(false)}
        reposicionCount={canSeeProductos ? reposicion.length : 0}
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <AdminTopBar
          breadcrumbGroup={activeLocation.groupLabel}
          breadcrumbItem={activeLocation.itemLabel}
          canOperateCaja={canOperateCaja}
          sesionActiva={sesionActiva}
          canSeeProductos={canSeeProductos}
          reposicionCount={reposicion.length}
          usuario={usuario}
          logoutPending={logoutMutation.isPending}
          onOpenMobileMenu={() => setSidebarOpen(true)}
          onOpenPalette={() => setPaletteOpen(true)}
          onLogout={handleLogout}
        />

        <main className="flex-1 p-4 md:p-6">
          <Outlet />
        </main>
      </div>

      <CommandPalette
        open={paletteOpen}
        onOpenChange={setPaletteOpen}
        groups={visibleGroups}
      />
    </div>
  );
};
