import { zodResolver } from "@hookform/resolvers/zod";
import { KeyRound, Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { ConfirmDialog } from "@/shared/components/ConfirmDialog";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { formatDateTime } from "@/shared/utils/formatters";
import { useMeQuery } from "../hooks/useAuth";
import { useRolesQuery } from "../hooks/useRoles";
import {
  useCambiarPasswordMutation,
  useCrearUsuarioMutation,
  useEditarUsuarioMutation,
  useToggleUsuarioEstadoMutation,
  useUsuariosQuery,
} from "../hooks/useUsuarios";
import {
  actualizarUsuarioSchema,
  cambiarPasswordSchema,
  crearUsuarioSchema,
  type ActualizarUsuarioFormValues,
  type CambiarPasswordFormValues,
  type CrearUsuarioFormValues,
} from "../schemas/usuario.schema";
import type { RolResponse, UsuarioResponse } from "../types/auth.types";

const RoleChecklist = ({
  roles,
  selectedIds,
  onToggle,
  error,
}: {
  roles: readonly RolResponse[];
  selectedIds: readonly number[];
  onToggle: (roleId: number) => void;
  error?: string;
}) => (
  <div className="flex flex-col gap-2">
    <span className="text-sm font-medium text-foreground">Roles asignados</span>
    <div className="grid grid-cols-1 gap-2 rounded-lg border border-input p-3 sm:grid-cols-2">
      {roles.map((rol) => {
        const checked = selectedIds.includes(rol.id);
        return (
          <label
            key={rol.id}
            className="flex cursor-pointer items-center gap-2 text-sm text-foreground"
          >
            <input
              type="checkbox"
              checked={checked}
              onChange={() => onToggle(rol.id)}
              className="size-4 rounded border-input accent-primary"
            />
            <span>{rol.nombre}</span>
          </label>
        );
      })}
    </div>
    {error && <p className="text-xs text-destructive">{error}</p>}
  </div>
);

const CrearUsuarioModal = ({
  open,
  onOpenChange,
  roles,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  roles: readonly RolResponse[];
}) => {
  const crearMutation = useCrearUsuarioMutation();
  const form = useForm<CrearUsuarioFormValues>({
    resolver: zodResolver(crearUsuarioSchema),
    defaultValues: {
      nombreCompleto: "",
      email: "",
      password: "",
      rolIds: [],
    },
  });

  const selectedIds = useWatch({ control: form.control, name: "rolIds" });

  const handleToggleRole = (roleId: number) => {
    const next = selectedIds.includes(roleId)
      ? selectedIds.filter((id) => id !== roleId)
      : [...selectedIds, roleId];
    form.setValue("rolIds", next, { shouldValidate: true });
  };

  const onSubmit = (values: CrearUsuarioFormValues) => {
    crearMutation.mutate(values, {
      onSuccess: () => {
        toast.success("Usuario creado correctamente");
        form.reset();
        onOpenChange(false);
      },
      onError: (error) => {
        handleFormApiError(error, form, {
          fields: Object.keys(crearUsuarioSchema.shape),
        });
      },
    });
  };

  return (
    <Modal
      open={open}
      onOpenChange={(next) => {
        if (!next) form.reset();
        onOpenChange(next);
      }}
      title="Nuevo usuario"
      description="Creá una cuenta con su contraseña inicial y al menos un rol."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={crearUsuarioSchema} form={form} />
        <RoleChecklist
          roles={roles}
          selectedIds={selectedIds}
          onToggle={handleToggleRole}
          error={form.formState.errors.rolIds?.message}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={crearMutation.isPending}>
            {crearMutation.isPending ? "Creando..." : "Crear usuario"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const EditarUsuarioModal = ({
  usuario,
  onClose,
  roles,
}: {
  usuario: UsuarioResponse | null;
  onClose: () => void;
  roles: readonly RolResponse[];
}) => {
  const editarMutation = useEditarUsuarioMutation();
  const initialRoleIds = usuario
    ? roles
        .filter((rol) => usuario.roles.includes(rol.nombre))
        .map((rol) => rol.id)
    : [];

  const form = useForm<ActualizarUsuarioFormValues>({
    resolver: zodResolver(actualizarUsuarioSchema),
    values: usuario
      ? {
          nombreCompleto: usuario.nombreCompleto,
          email: usuario.email,
          rolIds: initialRoleIds,
        }
      : undefined,
  });

  const selectedIds = useWatch({ control: form.control, name: "rolIds" }) ?? [];

  const handleToggleRole = (roleId: number) => {
    const next = selectedIds.includes(roleId)
      ? selectedIds.filter((id) => id !== roleId)
      : [...selectedIds, roleId];
    form.setValue("rolIds", next, { shouldValidate: true });
  };

  const onSubmit = (values: ActualizarUsuarioFormValues) => {
    if (!usuario) return;
    editarMutation.mutate(
      { id: usuario.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Usuario actualizado correctamente");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(actualizarUsuarioSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(usuario)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar usuario"
      description={usuario?.email}
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={actualizarUsuarioSchema} form={form} />
        <RoleChecklist
          roles={roles}
          selectedIds={selectedIds}
          onToggle={handleToggleRole}
          error={form.formState.errors.rolIds?.message}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={editarMutation.isPending}>
            {editarMutation.isPending ? "Guardando..." : "Guardar cambios"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const CambiarPasswordModal = ({
  usuario,
  onClose,
}: {
  usuario: UsuarioResponse | null;
  onClose: () => void;
}) => {
  const passwordMutation = useCambiarPasswordMutation();
  const form = useForm<CambiarPasswordFormValues>({
    resolver: zodResolver(cambiarPasswordSchema),
    defaultValues: { nuevaPassword: "" },
  });

  const onSubmit = (values: CambiarPasswordFormValues) => {
    if (!usuario) return;
    passwordMutation.mutate(
      { id: usuario.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Contraseña actualizada");
          form.reset();
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(cambiarPasswordSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(usuario)}
      onOpenChange={(open) => {
        if (!open) {
          form.reset();
          onClose();
        }
      }}
      title="Cambiar contraseña"
      description={usuario?.nombreCompleto}
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={cambiarPasswordSchema} form={form} />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={passwordMutation.isPending}>
            {passwordMutation.isPending ? "Actualizando..." : "Actualizar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const UsuariosPage = () => {
  const [soloActivos, setSoloActivos] = useState(false);
  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<UsuarioResponse | null>(null);
  const [passwordTarget, setPasswordTarget] = useState<UsuarioResponse | null>(
    null,
  );
  const [toggleTarget, setToggleTarget] = useState<UsuarioResponse | null>(
    null,
  );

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
          <span className="font-medium text-foreground">
            {row.nombreCompleto}
          </span>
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
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activo" : "Inactivo"}
        </Badge>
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

      <CrearUsuarioModal
        open={crearOpen}
        onOpenChange={setCrearOpen}
        roles={roles}
      />
      <EditarUsuarioModal
        usuario={editing}
        onClose={() => setEditing(null)}
        roles={roles}
      />
      <CambiarPasswordModal
        usuario={passwordTarget}
        onClose={() => setPasswordTarget(null)}
      />
      <ConfirmDialog
        open={Boolean(toggleTarget)}
        onOpenChange={(open) => {
          if (!open) setToggleTarget(null);
        }}
        title={
          toggleTarget?.activo ? "Desactivar usuario" : "Activar usuario"
        }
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
