import { useState } from "react";
import { cn } from "cn";
import {
  ArrowLeftRight,
  BookOpen,
  ClipboardList,
  Clock,
  CreditCard,
  FilePlus2,
  FileSpreadsheet,
  FolderTree,
  Home,
  Landmark,
  Layers,
  LogOut,
  Menu,
  Package,
  PieChart,
  Receipt,
  RefreshCw,
  Settings,
  Shield,
  ShoppingBag,
  ShoppingCart,
  Sliders,
  Tag,
  Truck,
  UserRound,
  Users,
  Wallet,
  Warehouse,
  X,
  type LucideIcon,
} from "lucide-react";
import { NavLink, Outlet, useNavigate } from "react-router";
import { Can, useLogoutMutation, useMeQuery } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";

export interface AdminNavItem {
  to: string;
  label: string;
  icon: LucideIcon;
  permission?: string;
  anyPermission?: readonly string[];
  role?: string;
  anyRole?: readonly string[];
  end?: boolean;
}

export interface AdminNavGroup {
  label: string;
  items: readonly AdminNavItem[];
}

const NAV_GROUPS: readonly AdminNavGroup[] = [
  {
    label: "General",
    items: [
      {
        to: "/admin",
        label: "Inicio",
        icon: Home,
        end: true,
      },
      {
        to: "/admin/ventas",
        label: "Ventas",
        icon: Receipt,
        permission: "ventas:ver",
      },
      {
        to: "/admin/reportes/liquidacion-rubros",
        label: "Liquidación rubros",
        icon: PieChart,
        anyPermission: ["contabilidad:gestionar", "cajas:auditar"],
      },
    ],
  },
  {
    label: "Cajas y Tesorería",
    items: [
      {
        to: "/admin/cajas",
        label: "Cajas",
        icon: Wallet,
        anyPermission: ["cajas:operar", "cajas:gestionar"],
      },
      {
        to: "/admin/sesiones",
        label: "Sesiones de caja",
        icon: Clock,
        permission: "cajas:auditar",
      },
      {
        to: "/admin/medios-pago",
        label: "Medios de pago",
        icon: CreditCard,
        anyPermission: ["cajas:gestionar", "cajas:operar", "ventas:crear"],
      },
      {
        to: "/admin/movimientos-fondo",
        label: "Mov. de fondo",
        icon: ArrowLeftRight,
        anyPermission: [
          "cajas:operar",
          "cajas:gestionar",
          "contabilidad:gestionar",
        ],
      },
    ],
  },
  {
    label: "Catálogo y Stock",
    items: [
      {
        to: "/admin/productos",
        label: "Productos",
        icon: Package,
        permission: "productos:ver",
        end: true,
      },
      {
        to: "/admin/productos/excel",
        label: "Importar Excel",
        icon: FileSpreadsheet,
        permission: "productos:gestionar",
      },
      {
        to: "/admin/categorias-rubros",
        label: "Categorías y rubros",
        icon: FolderTree,
        permission: "productos:ver",
      },
      {
        to: "/admin/promociones",
        label: "Promociones",
        icon: Tag,
        permission: "productos:ver",
      },
      {
        to: "/admin/stock",
        label: "Stock y kardex",
        icon: Warehouse,
        permission: "productos:ver",
      },
    ],
  },
  {
    label: "Clientes y Compras",
    items: [
      {
        to: "/admin/clientes",
        label: "Clientes",
        icon: UserRound,
        anyPermission: [
          "clientes:gestionar",
          "clientes:cobrar",
          "ventas:crear",
        ],
      },
      {
        to: "/admin/proveedores",
        label: "Proveedores",
        icon: Truck,
        anyPermission: ["proveedores:gestionar", "compras:gestionar"],
      },
      {
        to: "/admin/compras",
        label: "Compras",
        icon: ShoppingBag,
        permission: "compras:gestionar",
      },
    ],
  },
  {
    label: "Contabilidad",
    items: [
      {
        to: "/admin/contabilidad/plan-cuentas",
        label: "Plan de cuentas",
        icon: Layers,
        permission: "contabilidad:gestionar",
      },
      {
        to: "/admin/contabilidad/cuentas-automaticas",
        label: "Cuentas automáticas",
        icon: Sliders,
        permission: "contabilidad:gestionar",
      },
      {
        to: "/admin/contabilidad/fondos",
        label: "Cuentas de fondo",
        icon: Landmark,
        anyPermission: [
          "contabilidad:gestionar",
          "cajas:operar",
          "cajas:gestionar",
          "compras:gestionar",
          "clientes:cobrar",
        ],
      },
      {
        to: "/admin/contabilidad/asientos",
        label: "Asientos manuales",
        icon: FilePlus2,
        permission: "contabilidad:gestionar",
      },
      {
        to: "/admin/contabilidad/libros",
        label: "Libros y balance",
        icon: BookOpen,
        permission: "contabilidad:gestionar",
      },
      {
        to: "/admin/contabilidad/reconciliacion",
        label: "Reconciliación",
        icon: RefreshCw,
        role: "SUPERADMIN",
      },
    ],
  },
  {
    label: "Sistema",
    items: [
      {
        to: "/admin/usuarios",
        label: "Usuarios",
        icon: Users,
        permission: "usuarios:gestionar",
      },
      {
        to: "/admin/roles",
        label: "Roles y permisos",
        icon: Shield,
        permission: "usuarios:gestionar",
      },
      {
        to: "/admin/auditoria",
        label: "Auditoría",
        icon: ClipboardList,
        permission: "auditoria:ver",
      },
      {
        to: "/admin/configuracion",
        label: "Configuración",
        icon: Settings,
      },
    ],
  },
];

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

          {NAV_GROUPS.map((group) => (
            <div key={group.label} className="flex flex-col gap-1">
              <span className="px-3 text-[11px] font-semibold tracking-wider text-muted-foreground uppercase">
                {group.label}
              </span>
              {group.items.map(
                ({
                  to,
                  label,
                  icon: Icon,
                  permission,
                  anyPermission,
                  role,
                  anyRole,
                  end,
                }) => (
                  <Can
                    key={to}
                    permission={permission}
                    anyPermission={anyPermission}
                    role={role}
                    anyRole={anyRole}
                  >
                    <NavLink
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
                  </Can>
                ),
              )}
            </div>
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
