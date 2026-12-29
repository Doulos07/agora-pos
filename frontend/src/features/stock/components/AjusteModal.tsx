import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import type { ProductoResponse } from "@/features/catalogo";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useRegistrarAjusteMutation } from "../hooks/useStock";
import {
  ajusteStockSchema,
  type AjusteStockFormValues,
} from "../schemas/stock.schema";

interface AjusteModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  defaultProductoId: number | null;
  productos: readonly ProductoResponse[];
}

export const AjusteModal = ({
  open,
  onOpenChange,
  defaultProductoId,
  productos,
}: AjusteModalProps) => {
  const ajusteMutation = useRegistrarAjusteMutation();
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

  const form = useForm<AjusteStockFormValues>({
    resolver: zodResolver(ajusteStockSchema),
    values: {
      productoId: defaultProductoId ? String(defaultProductoId) : "",
      direccion: "ENTRADA",
      cantidad: 1,
      motivo: "",
    },
  });

  const onSubmit = (values: AjusteStockFormValues) => {
    ajusteMutation.mutate(
      {
        productoId: Number(values.productoId),
        direccion: values.direccion,
        cantidad: values.cantidad,
        motivo: values.motivo,
      },
      {
        onSuccess: () => {
          toast.success("Ajuste de stock registrado correctamente");
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(ajusteStockSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Registrar ajuste de stock"
      description="Los movimientos son inmutables; cada corrección genera un nuevo ajuste con motivo."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={ajusteStockSchema}
          form={form}
          dynamicOptions={{ productoId: options }}
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Registrar ajuste"
          loadingLabel="Registrando..."
          loading={ajusteMutation.isPending}
        />
      </form>
    </Modal>
  );
};
