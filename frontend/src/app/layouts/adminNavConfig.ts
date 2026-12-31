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
  Package,
  PieChart,
  Receipt,
  RefreshCw,
  Settings,
  Shield,
  ShoppingBag,
  Sliders,
  Tag,
  Truck,
  Undo2,
  UserRound,
  Users,
  Wallet,
  Warehouse,
  type LucideIcon,
} from "lucide-react";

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

export const ADMIN_NAV_GROUPS: readonly AdminNavGroup[] = [
  {
    label: "General",
    items: [
      { to: "/admin", label: "Inicio", icon: Home, end: true },
      { to: "/admin/ventas", label: "Ventas", icon: Receipt, permission: "ventas:ver" },
      { to: "/pos/pedidos", label: "Pedidos", icon: ClipboardList, permission: "pedidos:gestionar" },
      {
        to: "/admin/devoluciones",
        label: "Devoluciones",
        icon: Undo2,
        anyPermission: ["devoluciones:crear", "cajas:auditar", "contabilidad:gestionar"],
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
        anyPermission: ["cajas:auditar", "cajas:gestionar", "contabilidad:gestionar"],
      },
    ],
  },
  {
    label: "Catálogo y Stock",
    items: [
      { to: "/admin/productos", label: "Productos", icon: Package, permission: "productos:ver", end: true },
      { to: "/admin/productos/excel", label: "Importar Excel", icon: FileSpreadsheet, permission: "productos:gestionar" },
      { to: "/admin/categorias-rubros", label: "Categorías y rubros", icon: FolderTree, permission: "productos:ver" },
      { to: "/admin/promociones", label: "Promociones", icon: Tag, permission: "productos:ver" },
      { to: "/admin/stock", label: "Stock y kardex", icon: Warehouse, permission: "productos:ver" },
    ],
  },
  {
    label: "Clientes y Compras",
    items: [
      {
        to: "/admin/clientes",
        label: "Clientes",
        icon: UserRound,
        anyPermission: ["clientes:gestionar", "clientes:cobrar", "ventas:crear"],
      },
      {
        to: "/admin/proveedores",
        label: "Proveedores",
        icon: Truck,
        anyPermission: ["proveedores:gestionar", "compras:gestionar"],
      },
      { to: "/admin/compras", label: "Compras", icon: ShoppingBag, permission: "compras:gestionar" },
    ],
  },
  {
    label: "Contabilidad",
    items: [
      { to: "/admin/contabilidad/plan-cuentas", label: "Plan de cuentas", icon: Layers, permission: "contabilidad:gestionar" },
      { to: "/admin/contabilidad/cuentas-automaticas", label: "Cuentas automáticas", icon: Sliders, permission: "contabilidad:gestionar" },
      {
        to: "/admin/contabilidad/fondos",
        label: "Cuentas de fondo",
        icon: Landmark,
        anyPermission: ["contabilidad:gestionar", "cajas:auditar", "cajas:gestionar", "compras:gestionar"],
      },
      { to: "/admin/contabilidad/asientos", label: "Asientos manuales", icon: FilePlus2, permission: "contabilidad:gestionar" },
      { to: "/admin/contabilidad/libros", label: "Libros y balance", icon: BookOpen, permission: "contabilidad:gestionar" },
      { to: "/admin/contabilidad/reconciliacion", label: "Reconciliación", icon: RefreshCw, role: "SUPERADMIN" },
    ],
  },
  {
    label: "Sistema",
    items: [
      { to: "/admin/usuarios", label: "Usuarios", icon: Users, permission: "usuarios:gestionar" },
      { to: "/admin/roles", label: "Roles y permisos", icon: Shield, permission: "usuarios:gestionar" },
      { to: "/admin/auditoria", label: "Auditoría", icon: ClipboardList, permission: "auditoria:ver" },
      { to: "/admin/configuracion", label: "Configuración", icon: Settings, permission: "configuracion:gestionar" },
    ],
  },
];
