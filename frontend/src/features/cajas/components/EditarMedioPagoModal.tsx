import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useEditarMedioPagoMutation } from "../hooks/useCajas";
import {
  editarMedioPagoSchema,
  type EditarMedioPagoFormValues,
} from "../schemas/cajas.schema";
import type { MedioPagoResponse } from "../types/cajas.types";

interface EditarMedioPagoModalProps {
  medioPago: MedioPagoResponse | null;
  onClose: () => void;
}

export const EditarMedioPagoModal = ({
  medioPago,
  onClose,
}: EditarMedioPagoModalProps) => {
  const editarMutation = useEditarMedioPagoMutation();
  const form = useForm<EditarMedioPagoFormValues>({
    resolver: zodResolver(editarMedioPagoSchema),
    values: medioPago
      ? {
          nombre: medioPago.nombre,
          recargoPorcentaje: medioPago.recargoPorcentaje,
          descuentoPorcentaje: medioPago.descuentoPorcentaje,
        }
      : undefined,
  });

  const onSubmit = (values: EditarMedioPagoFormValues) => {
    if (!medioPago) return;
    editarMutation.mutate(
      { id: medioPago.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Medio de pago actualizado");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarMedioPagoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(medioPago)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar medio de pago"
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={editarMedioPagoSchema} form={form} />
        <FormActions
          onCancel={onClose}
          submitLabel="Guardar"
          loading={editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
