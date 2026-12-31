import { cn } from "cn";
import { KeyRound, LayoutDashboard, LogOut, ShoppingCart } from "lucide-react";
import { useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router";
import {
  CambiarUsuarioPinModal,
  Can,
  useLogoutMutation,
  useMeQuery,
} from "@/features/auth";
import { ThemeToggle } from "@/shared/components/ThemeToggle";
import { Button } from "@/shared/components/ui/button";

export const PosLayout = () => {
  const navigate = useNavigate();
  const [pinModalOpen, setPinModalOpen] = useState(false);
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
    <div className="flex min-h-screen flex-col bg-muted/30 text-foreground">
      <header className="no-print flex h-13 items-center gap-4 border-b border-border bg-background px-4">
        <div className="flex items-center gap-2 font-semibold tracking-tight">
          <ShoppingCart className="size-4 text-primary" />
          <span>Ágora POS</span>
        </div>

        <nav
          className="flex items-center gap-1"
          aria-label="Navegación mostrador"
        >
          <Can permission="ventas:crear">
            <NavLink
              to="/pos"
              end
              className={({ isActive }) =>
                cn(
                  "rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
                  isActive
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground",
                )
              }
            >
              Mostrador
            </NavLink>
          </Can>
          <Can permission="cajas:operar">
            <NavLink
              to="/pos/turno"
              className={({ isActive }) =>
                cn(
                  "rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
                  isActive
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground",
                )
              }
            >
              Turno de caja
            </NavLink>
          </Can>
          <Can permission="pedidos:gestionar">
            <NavLink
              to="/pos/pedidos"
              className={({ isActive }) =>
                cn(
                  "rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
                  isActive
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground",
                )
              }
            >
              Pedidos
            </NavLink>
          </Can>
          <Can anyPermission={["clientes:cobrar", "clientes:gestionar"]}>
            <NavLink
              to="/pos/cobros"
              className={({ isActive }) =>
                cn(
                  "rounded-md px-3 py-1.5 text-sm font-medium transition-colors",
                  isActive
                    ? "bg-primary/10 text-primary"
                    : "text-muted-foreground hover:bg-muted hover:text-foreground",
                )
              }
            >
              Cobros CC
            </NavLink>
          </Can>
        </nav>

        <div className="ml-auto flex items-center gap-2 sm:gap-3">
          <ThemeToggle />
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={() => setPinModalOpen(true)}
          >
            <KeyRound />
            <span className="hidden md:inline">Cambiar (PIN)</span>
          </Button>
          <Button
            render={<NavLink to="/admin" />}
            nativeButton={false}
            variant="outline"
            size="sm"
          >
            <LayoutDashboard />
            <span>Backoffice</span>
          </Button>
          <div className="hidden text-right leading-tight sm:block">
            <div className="text-sm font-medium text-foreground">
              {usuario?.nombreCompleto ?? usuario?.email}
            </div>
            {usuario?.roles && usuario.roles.length > 0 && (
              <div className="text-xs text-muted-foreground">
                {usuario.roles.join(", ")}
              </div>
            )}
          </div>
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label="Cerrar sesión"
            disabled={logoutMutation.isPending}
            onClick={handleLogout}
          >
            <LogOut />
          </Button>
        </div>
      </header>

      <main className="flex-1 p-3 md:p-4">
        <Outlet />
      </main>

      <CambiarUsuarioPinModal
        open={pinModalOpen}
        onOpenChange={setPinModalOpen}
      />
    </div>
  );
};
