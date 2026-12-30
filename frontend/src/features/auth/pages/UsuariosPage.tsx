import { KeyRound, Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { ConfirmDialog } from "@/shared/components/ConfirmDialog";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { formatDateTime } from "@/shared/utils/formatters";
import { CambiarPasswordModal } from "../components/CambiarPasswordModal";
import { CrearUsuarioModal } from "../components/CrearUsuarioModal";
import { EditarUsuarioModal } from "../components/EditarUsuarioModal";
import { useMeQuery } from "../hooks/useAuth";
import { useRolesQuery } from "../hooks/useRoles";
import {
  useToggleUsuarioEstadoMutation,
  useUsuariosQuery,
} from "../hooks/useUsuarios";
import type { UsuarioResponse } from "../types/auth.types";

export const UsuariosPage = () => {
  const [soloActivos, setSoloActivos] = useState(false);
  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<UsuarioResponse | null>(null);
  const [passwordTarget, setPasswordTarget] = useState<UsuarioResponse | null>(null);
  const [toggleTarget, setToggleTarget] = useState<UsuarioResponse | null>(null);

  const { data: usuarioActual } = useMeQuery();
  const { data: usuarios = [], isLoading } = useUsuariosQuery(soloActivos);
  const { data: roles = [] } = useRolesQuery();
  const toggleMutation = useToggleUsuarioEstadoMutation();

  const columns: readonly ColumnDef<UsuarioResponse>[] = [
    {
      key: "nombre",
      header: "Usuario",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium text-foreground">{row.nombreCompleto}</span>
          <span className="text-xs text-muted-foreground">{row.email}</span>
        </div>
      ),
    },
    {
      key: "roles",
      header: "Roles",
      cell: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.roles.map((rol) => (
            <Badge key={rol} variant="secondary">
              {rol}
            </Badge>
          ))}
        </div>
      ),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <StatusBadge active={row.activo} />
          {row.tienePin && <Badge variant="outline">PIN</Badge>}
        </div>
      ),
    },
    {
      key: "creadoEn",
      header: "Alta",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.creadoEn)}
        </span>
      ),
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => {
        const isSelf = usuarioActual?.id === row.id;
        return (
          <div className="flex justify-end gap-1">
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Editar ${row.nombreCompleto}`}
              onClick={() => setEditing(row)}
            >
              <Pencil />
            </Button>
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Cambiar contraseña de ${row.nombreCompleto}`}
              onClick={() => setPasswordTarget(row)}
            >
              <KeyRound />
            </Button>
            <Button
              variant="ghost"
              size="icon-sm"
              disabled={isSelf && row.activo}
              aria-label={
                row.activo
                  ? `Desactivar ${row.nombreCompleto}`
                  : `Activar ${row.nombreCompleto}`
              }
              onClick={() => setToggleTarget(row)}
            >
              {row.activo ? <PowerOff /> : <Power />}
            </Button>
          </div>
        );
      },
    },
  ];

  const handleConfirmToggle = () => {
    if (!toggleTarget) return;
    const activar = !toggleTarget.activo;

    toggleMutation.mutate(
      { id: toggleTarget.id, activar },
      {
        onSuccess: () => {
          toast.success(
            activar ? "Usuario activado" : "Usuario desactivado y sesiones revocadas",
          );
          setToggleTarget(null);
        },
        onError: (error) => {
          toastApiError(error);
          setToggleTarget(null);
        },
      },
    );
  };

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Usuarios"
        description="Administrá cuentas de acceso, roles y estado operativo."
        actions={
          <>
            <label className="flex cursor-pointer items-center gap-2 text-sm text-muted-foreground">
              <input
                type="checkbox"
                checked={soloActivos}
                onChange={(event) => setSoloActivos(event.target.checked)}
                className="size-4 accent-primary"
              />
              Solo activos
            </label>
            <Button onClick={() => setCrearOpen(true)}>
              <Plus />
              Nuevo usuario
            </Button>
          </>
        }
      />

      <DataTable
        data={usuarios}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron usuarios."
      />

      <CrearUsuarioModal open={crearOpen} onOpenChange={setCrearOpen} roles={roles} />
      <EditarUsuarioModal usuario={editing} onClose={() => setEditing(null)} roles={roles} />
      <CambiarPasswordModal
        usuario={passwordTarget}
        onClose={() => setPasswordTarget(null)}
      />
      <ConfirmDialog
        open={Boolean(toggleTarget)}
        onOpenChange={(open) => {
          if (!open) setToggleTarget(null);
        }}
        title={toggleTarget?.activo ? "Desactivar usuario" : "Activar usuario"}
        description={
          toggleTarget?.activo
            ? `Se desactivará a ${toggleTarget.nombreCompleto} y se revocarán sus sesiones activas.`
            : `Se volverá a habilitar el acceso para ${toggleTarget?.nombreCompleto ?? ""}.`
        }
        confirmLabel={toggleTarget?.activo ? "Desactivar" : "Activar"}
        destructive={Boolean(toggleTarget?.activo)}
        loading={toggleMutation.isPending}
        onConfirm={handleConfirmToggle}
      />
    </section>
  );
};
