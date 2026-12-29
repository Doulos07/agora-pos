import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import type { ProductoResponse } from "@/features/catalogo";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useRegistrarMermaMutation } from "../hooks/useStock";
import { mermaSchema, type MermaFormValues } from "../schemas/stock.schema";

interface MermaModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  defaultProductoId: number | null;
  productos: readonly ProductoResponse[];
}

export const MermaModal = ({
  open,
  onOpenChange,
  defaultProductoId,
  productos,
}: MermaModalProps) => {
  const mermaMutation = useRegistrarMermaMutation();
  const options = useMemo(
    () =>
      productos
        .filter((p) => p.controlaStock)
        .map((p) => ({
          label: `${p.nombre} (Stock: ${p.stockActual} ${p.unidadMedida})`,
          value: String(p.id),
        })),
    [productos],
  );

  const form = useForm<MermaFormValues>({
    resolver: zodResolver(mermaSchema),
    values: {
      productoId: defaultProductoId ? String(defaultProductoId) : "",
      cantidad: 1,
      motivo: "",
    },
  });

  const onSubmit = (values: MermaFormValues) => {
    mermaMutation.mutate(
      {
        productoId: Number(values.productoId),
        cantidad: values.cantidad,
        motivo: values.motivo,
      },
      {
        onSuccess: () => {
          toast.success("Merma registrada correctamente");
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(mermaSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Registrar merma"
      description="Registra una salida inmutable de stock con motivo obligatorio (RN-STK-06)."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={mermaSchema}
          form={form}
          dynamicOptions={{ productoId: options }}
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Registrar merma"
          loadingLabel="Registrando..."
          loading={mermaMutation.isPending}
          destructive
        />
      </form>
    </Modal>
  );
};
