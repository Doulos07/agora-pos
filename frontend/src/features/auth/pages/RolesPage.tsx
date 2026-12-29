import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus } from "lucide-react";
import { useMemo, useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearRolMutation,
  useEditarRolMutation,
  usePermisosQuery,
  useRolesQuery,
} from "../hooks/useRoles";
import { rolSchema, type RolFormValues } from "../schemas/rol.schema";
import type { PermisoResponse, RolResponse } from "../types/auth.types";

const RolModal = ({
  open,
  onOpenChange,
  rol,
  permisos,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  rol: RolResponse | null;
  permisos: readonly PermisoResponse[];
}) => {
  const crearMutation = useCrearRolMutation();
  const editarMutation = useEditarRolMutation();
  const isEditing = Boolean(rol);

  const form = useForm<RolFormValues>({
    resolver: zodResolver(rolSchema),
    values: rol
      ? {
          nombre: rol.nombre,
          descripcion: rol.descripcion ?? "",
          permisoIds: rol.permisos.map((permiso) => permiso.id),
        }
      : {
          nombre: "",
          descripcion: "",
          permisoIds: [],
        },
  });

  const selectedIds = useWatch({ control: form.control, name: "permisoIds" });

  const groupedPermisos = useMemo(() => {
    const groups = new Map<string, PermisoResponse[]>();
    for (const permiso of permisos) {
      const list = groups.get(permiso.modulo) ?? [];
      list.push(permiso);
      groups.set(permiso.modulo, list);
    }
    return Array.from(groups.entries());
  }, [permisos]);

  const handleTogglePermiso = (permisoId: number) => {
    const next = selectedIds.includes(permisoId)
      ? selectedIds.filter((id) => id !== permisoId)
      : [...selectedIds, permisoId];
    form.setValue("permisoIds", next, { shouldValidate: true });
  };

  const onSubmit = (values: RolFormValues) => {
    const payload = {
      nombre: values.nombre,
      descripcion: values.descripcion || null,
      permisoIds: values.permisoIds,
    };

    const mutationOptions = {
      onSuccess: () => {
        toast.success(
          isEditing ? "Rol actualizado correctamente" : "Rol creado correctamente",
        );
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(rolSchema.shape),
        });
      },
    };

    if (rol) {
      editarMutation.mutate({ id: rol.id, payload }, mutationOptions);
    } else {
      crearMutation.mutate(payload, mutationOptions);
    }
  };

  const pending = crearMutation.isPending || editarMutation.isPending;

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? `Editar rol: ${rol?.nombre}` : "Nuevo rol"}
      description="Definí el nombre y los permisos `recurso:accion` habilitados."
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={rolSchema} form={form} />

        <div className="flex flex-col gap-2">
          <span className="text-sm font-medium text-foreground">
            Permisos ({selectedIds.length} seleccionados)
          </span>
          <div className="grid max-h-72 grid-cols-1 gap-3 overflow-y-auto rounded-lg border border-input p-3 sm:grid-cols-2">
            {groupedPermisos.map(([modulo, items]) => (
              <div key={modulo} className="flex flex-col gap-1.5">
                <span className="text-xs font-semibold tracking-wide text-muted-foreground uppercase">
                  {modulo}
                </span>
                {items.map((permiso) => (
                  <label
                    key={permiso.id}
                    className="flex cursor-pointer items-start gap-2 text-xs text-foreground"
                  >
                    <input
                      type="checkbox"
                      checked={selectedIds.includes(permiso.id)}
                      onChange={() => handleTogglePermiso(permiso.id)}
                      className="mt-0.5 size-3.5 accent-primary"
                    />
                    <span className="flex flex-col">
                      <span className="font-mono font-medium">
                        {permiso.codigo}
                      </span>
                      {permiso.descripcion && (
                        <span className="text-muted-foreground">
                          {permiso.descripcion}
                        </span>
                      )}
                    </span>
                  </label>
                ))}
              </div>
            ))}
          </div>
          {form.formState.errors.permisoIds?.message && (
            <p className="text-xs text-destructive">
              {form.formState.errors.permisoIds.message}
            </p>
          )}
        </div>

        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={pending}>
            {pending
              ? "Guardando..."
              : isEditing
                ? "Guardar cambios"
                : "Crear rol"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const RolesPage = () => {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingRol, setEditingRol] = useState<RolResponse | null>(null);
  const { data: roles = [], isLoading } = useRolesQuery();
  const { data: permisos = [] } = usePermisosQuery();

  const columns: readonly ColumnDef<RolResponse>[] = [
    {
      key: "nombre",
      header: "Rol",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium text-foreground">{row.nombre}</span>
          {row.descripcion && (
            <span className="text-xs text-muted-foreground">
              {row.descripcion}
            </span>
          )}
        </div>
      ),
    },
    {
      key: "permisos",
      header: "Permisos",
      cell: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.permisos.slice(0, 6).map((permiso) => (
            <Badge key={permiso.id} variant="outline" className="font-mono">
              {permiso.codigo}
            </Badge>
          ))}
          {row.permisos.length > 6 && (
            <Badge variant="secondary">+{row.permisos.length - 6} más</Badge>
          )}
        </div>
      ),
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Editar rol ${row.nombre}`}
          onClick={() => {
            setEditingRol(row);
            setModalOpen(true);
          }}
        >
          <Pencil />
        </Button>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Roles y permisos"
        description="Configurá los permisos granulares asignados a cada rol."
        actions={
          <Button
            onClick={() => {
              setEditingRol(null);
              setModalOpen(true);
            }}
          >
            <Plus />
            Nuevo rol
          </Button>
        }
      />

      <DataTable
        data={roles}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay roles configurados."
      />

      <RolModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        rol={editingRol}
        permisos={permisos}
      />
    </section>
  );
};
