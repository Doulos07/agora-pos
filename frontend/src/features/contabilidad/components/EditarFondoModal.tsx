import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useEditarCuentaFondoMutation } from "../hooks/useContabilidad";
import {
  editarCuentaFondoSchema,
  type EditarCuentaFondoFormValues,
} from "../schemas/contabilidad.schema";
import type { CuentaFondoResponse } from "../types/contabilidad.types";

interface EditarFondoModalProps {
  fondo: CuentaFondoResponse | null;
  onClose: () => void;
}

export const EditarFondoModal = ({ fondo, onClose }: EditarFondoModalProps) => {
  const editarMutation = useEditarCuentaFondoMutation();
  const form = useForm<EditarCuentaFondoFormValues>({
    resolver: zodResolver(editarCuentaFondoSchema),
    values: fondo ? { nombre: fondo.nombre } : undefined,
  });

  const onSubmit = (values: EditarCuentaFondoFormValues) => {
    if (!fondo) return;
    editarMutation.mutate(
      { id: fondo.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Cuenta de fondo actualizada");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarCuentaFondoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(fondo)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar cuenta de fondo"
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={editarCuentaFondoSchema} form={form} />
        <FormActions
          onCancel={onClose}
          submitLabel="Guardar"
          loading={editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
