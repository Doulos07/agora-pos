import { cn } from "cn";
import {
  AlertTriangle,
  ChevronRight,
  LogOut,
  Menu,
  Search,
} from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import type { UsuarioActualResponse } from "@/features/auth";
import type { SesionCajaOperativaResponse } from "@/features/cajas";
import { ThemeToggle } from "@/shared/components/ThemeToggle";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";

interface AdminTopBarProps {
  breadcrumbGroup: string | null;
  breadcrumbItem: string | null;
  canOperateCaja: boolean;
  sesionActiva: SesionCajaOperativaResponse | null | undefined;
  canSeeProductos: boolean;
  reposicionCount: number;
  usuario: UsuarioActualResponse | undefined;
  logoutPending: boolean;
  onOpenMobileMenu: () => void;
  onOpenPalette: () => void;
  onLogout: () => void;
}

const getInitials = (nameOrEmail?: string): string => {
  if (!nameOrEmail) return "U";
  const parts = nameOrEmail.trim().split(/\s+/).filter(Boolean);
  if (parts.length >= 2) {
    return `${parts[0]?.[0] ?? ""}${parts[1]?.[0] ?? ""}`.toUpperCase();
  }
  return nameOrEmail.slice(0, 2).toUpperCase();
};

export const AdminTopBar = ({
  breadcrumbGroup,
  breadcrumbItem,
  canOperateCaja,
  sesionActiva,
  canSeeProductos,
  reposicionCount,
  usuario,
  logoutPending,
  onOpenMobileMenu,
  onOpenPalette,
  onLogout,
}: AdminTopBarProps) => {
  const [menuOpen, setMenuOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!menuOpen) return;
    const handleClickOutside = (event: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(event.target as Node)) {
        setMenuOpen(false);
      }
    };
    const handleEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") setMenuOpen(false);
    };
    document.addEventListener("mousedown", handleClickOutside);
    document.addEventListener("keydown", handleEscape);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [menuOpen]);

  const displayName = usuario?.nombreCompleto ?? usuario?.email ?? "Usuario";

  return (
    <header className="no-print sticky top-0 z-20 flex h-14 items-center gap-3 border-b border-border bg-background/95 px-4 backdrop-blur supports-[backdrop-filter]:bg-background/80">
      <Button
        type="button"
        variant="ghost"
        size="icon-sm"
        onClick={onOpenMobileMenu}
        aria-label="Abrir menú"
        className="lg:hidden"
      >
        <Menu />
      </Button>

      <nav
        aria-label="Ubicación actual"
        className="hidden min-w-0 items-center gap-1.5 text-sm sm:flex"
      >
        {breadcrumbGroup && (
          <>
            <span className="truncate text-muted-foreground">
              {breadcrumbGroup}
            </span>
            <ChevronRight className="size-3.5 shrink-0 text-muted-foreground/70" />
          </>
        )}
        <span className="truncate font-medium text-foreground">
          {breadcrumbItem ?? "Inicio"}
        </span>
      </nav>

      <div className="ml-auto flex items-center gap-1.5 sm:gap-2">
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={onOpenPalette}
          aria-label="Buscar sección"
          className="h-8 gap-2 text-muted-foreground"
        >
          <Search className="size-3.5" />
          <span className="hidden md:inline">Buscar...</span>
          <kbd className="hidden rounded border border-border bg-muted px-1.5 py-0.5 font-mono text-[10px] text-muted-foreground md:inline">
            Ctrl K
          </kbd>
        </Button>

        {canOperateCaja && (
          <Link
            to="/pos/turno"
            title={
              sesionActiva
                ? `Turno abierto en ${sesionActiva.cajaNombre}`
                : "Abrir turno de caja"
            }
            className={cn(
              "inline-flex h-8 items-center gap-1.5 rounded-full border px-2.5 text-xs font-medium transition-colors",
              sesionActiva
                ? "border-emerald-500/30 bg-emerald-500/10 text-emerald-700 hover:bg-emerald-500/20 dark:text-emerald-300"
                : "border-border bg-muted/50 text-muted-foreground hover:bg-muted hover:text-foreground",
            )}
          >
            <span
              aria-hidden="true"
              className={cn(
                "size-2 rounded-full",
                sesionActiva ? "bg-emerald-500" : "bg-muted-foreground/50",
              )}
            />
            <span className="hidden md:inline">
              {sesionActiva ? sesionActiva.cajaNombre : "Sin turno"}
            </span>
          </Link>
        )}

        {canSeeProductos && reposicionCount > 0 && (
          <Link
            to="/admin/stock"
            aria-label={`${reposicionCount} productos en reposición`}
            title={`${reposicionCount} producto(s) bajo stock mínimo`}
            className="inline-flex h-8 items-center gap-1 rounded-lg px-2 text-amber-700 transition-colors hover:bg-muted hover:text-amber-800 dark:text-amber-300"
          >
            <AlertTriangle className="size-4" />
            <span className="font-mono text-xs font-semibold tabular-nums">
              {reposicionCount}
            </span>
          </Link>
        )}

        <ThemeToggle />

        <div ref={menuRef} className="relative">
          <button
            type="button"
            aria-expanded={menuOpen}
            aria-haspopup="menu"
            onClick={() => setMenuOpen((prev) => !prev)}
            className="flex items-center gap-2 rounded-lg p-1 pr-2 text-left transition-colors hover:bg-muted"
          >
            <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-primary/10 text-xs font-semibold text-primary">
              {getInitials(displayName)}
            </span>
            <span className="hidden flex-col leading-tight sm:flex">
              <span className="max-w-36 truncate text-sm font-medium text-foreground">
                {displayName}
              </span>
              {usuario?.roles && usuario.roles.length > 0 && (
                <span className="text-[11px] text-muted-foreground">
                  {usuario.roles.join(", ")}
                </span>
              )}
            </span>
          </button>

          {menuOpen && (
            <div
              role="menu"
              className="absolute right-0 mt-1.5 w-60 rounded-xl border border-border bg-popover p-2 text-popover-foreground shadow-lg"
            >
              <div className="border-b border-border px-2.5 py-2">
                <p className="truncate text-sm font-medium">{displayName}</p>
                {usuario?.email && (
                  <p className="truncate text-xs text-muted-foreground">
                    {usuario.email}
                  </p>
                )}
                {usuario?.roles && usuario.roles.length > 0 && (
                  <div className="mt-1.5 flex flex-wrap gap-1">
                    {usuario.roles.map((rol) => (
                      <Badge key={rol} variant="secondary">
                        {rol}
                      </Badge>
                    ))}
                  </div>
                )}
              </div>

              <button
                type="button"
                role="menuitem"
                disabled={logoutPending}
                onClick={() => {
                  setMenuOpen(false);
                  onLogout();
                }}
                className="mt-1 flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-left text-sm text-destructive transition-colors hover:bg-destructive/10 disabled:opacity-50"
              >
                <LogOut className="size-4" />
                <span>{logoutPending ? "Cerrando sesión..." : "Cerrar sesión"}</span>
              </button>
            </div>
          )}
        </div>
      </div>
    </header>
  );
};
