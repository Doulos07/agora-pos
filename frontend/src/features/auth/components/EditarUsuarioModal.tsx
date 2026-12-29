import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useEditarUsuarioMutation } from "../hooks/useUsuarios";
import {
  actualizarUsuarioSchema,
  type ActualizarUsuarioFormValues,
} from "../schemas/usuario.schema";
import type { RolResponse, UsuarioResponse } from "../types/auth.types";
import { RoleChecklist } from "./RoleChecklist";

interface EditarUsuarioModalProps {
  usuario: UsuarioResponse | null;
  onClose: () => void;
  roles: readonly RolResponse[];
}

export const EditarUsuarioModal = ({
  usuario,
  onClose,
  roles,
}: EditarUsuarioModalProps) => {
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
        <FormActions
          onCancel={onClose}
          submitLabel="Guardar cambios"
          loading={editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
