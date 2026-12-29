import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearRolMutation,
  useEditarRolMutation,
} from "../hooks/useRoles";
import { rolSchema, type RolFormValues } from "../schemas/rol.schema";
import type { PermisoResponse, RolResponse } from "../types/auth.types";

interface RolModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  rol: RolResponse | null;
  permisos: readonly PermisoResponse[];
}

export const RolModal = ({
  open,
  onOpenChange,
  rol,
  permisos,
}: RolModalProps) => {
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
      : { nombre: "", descripcion: "", permisoIds: [] },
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

    const opts = {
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
      editarMutation.mutate({ id: rol.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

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

        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear rol"}
          loading={crearMutation.isPending || editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
