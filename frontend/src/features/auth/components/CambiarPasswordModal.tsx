import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useCambiarPasswordMutation } from "../hooks/useUsuarios";
import {
  cambiarPasswordSchema,
  type CambiarPasswordFormValues,
} from "../schemas/usuario.schema";
import type { UsuarioResponse } from "../types/auth.types";

interface CambiarPasswordModalProps {
  usuario: UsuarioResponse | null;
  onClose: () => void;
}

export const CambiarPasswordModal = ({
  usuario,
  onClose,
}: CambiarPasswordModalProps) => {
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
        <FormActions
          onCancel={onClose}
          submitLabel="Actualizar"
          loadingLabel="Actualizando..."
          loading={passwordMutation.isPending}
        />
      </form>
    </Modal>
  );
};
