import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useCambiarPreciosMutation } from "../hooks/useCatalogo";
import {
  cambiarPreciosSchema,
  type CambiarPreciosFormValues,
} from "../schemas/catalogo.schema";
import type { ProductoResponse } from "../types/catalogo.types";

interface CambiarPreciosModalProps {
  producto: ProductoResponse | null;
  onClose: () => void;
}

export const CambiarPreciosModal = ({
  producto,
  onClose,
}: CambiarPreciosModalProps) => {
  const cambiarMutation = useCambiarPreciosMutation();
  const form = useForm<CambiarPreciosFormValues>({
    resolver: zodResolver(cambiarPreciosSchema),
    values: producto
      ? {
          precioCompra: producto.precioCompra ?? 0,
          precioVenta: producto.precioVenta,
        }
      : undefined,
  });

  const onSubmit = (values: CambiarPreciosFormValues) => {
    if (!producto) return;
    cambiarMutation.mutate(
      { id: producto.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Precios actualizados y registrados en historial");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(cambiarPreciosSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Actualizar precios"
      description={producto?.nombre}
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={cambiarPreciosSchema} form={form} />
        <FormActions
          onCancel={onClose}
          submitLabel="Actualizar"
          loading={cambiarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
