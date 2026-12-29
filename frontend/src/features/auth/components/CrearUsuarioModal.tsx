import { zodResolver } from "@hookform/resolvers/zod";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useCrearUsuarioMutation } from "../hooks/useUsuarios";
import {
  crearUsuarioSchema,
  type CrearUsuarioFormValues,
} from "../schemas/usuario.schema";
import type { RolResponse } from "../types/auth.types";
import { RoleChecklist } from "./RoleChecklist";

interface CrearUsuarioModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  roles: readonly RolResponse[];
}

export const CrearUsuarioModal = ({
  open,
  onOpenChange,
  roles,
}: CrearUsuarioModalProps) => {
  const crearMutation = useCrearUsuarioMutation();
  const form = useForm<CrearUsuarioFormValues>({
    resolver: zodResolver(crearUsuarioSchema),
    defaultValues: { nombreCompleto: "", email: "", password: "", rolIds: [] },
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
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Crear usuario"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
