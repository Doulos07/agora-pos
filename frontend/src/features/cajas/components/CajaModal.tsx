import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import { useCrearCajaMutation, useEditarCajaMutation } from "../hooks/useCajas";
import { cajaSchema, type CajaFormValues } from "../schemas/cajas.schema";
import type { CajaListResponse } from "../types/cajas.types";

interface CajaModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  caja: CajaListResponse | null;
}

export const CajaModal = ({ open, onOpenChange, caja }: CajaModalProps) => {
  const crearMutation = useCrearCajaMutation();
  const editarMutation = useEditarCajaMutation();
  const { data: fondos = [] } = useCuentasFondoQuery(true, { enabled: open });
  const isEditing = Boolean(caja);

  const fondoOptions = useMemo(
    () =>
      fondos
        .filter((f) => f.tipo === "EFECTIVO")
        .map((f) => ({
          label:
            f.saldoActual !== null
              ? `${f.nombre} (${formatCurrency(f.saldoActual)})`
              : f.nombre,
          value: String(f.id),
        })),
    [fondos],
  );

  const form = useForm<CajaFormValues>({
    resolver: zodResolver(cajaSchema),
    values: caja
      ? {
          nombre: caja.nombre,
          ubicacion: caja.ubicacion ?? "",
          cuentaFondoId: String(caja.cuentaFondoId),
        }
      : { nombre: "", ubicacion: "", cuentaFondoId: "" },
  });

  const onSubmit = (values: CajaFormValues) => {
    const payload = {
      nombre: values.nombre,
      ubicacion: values.ubicacion || null,
      cuentaFondoId: Number(values.cuentaFondoId),
    };

    const opts = {
      onSuccess: () => {
        toast.success(isEditing ? "Caja actualizada" : "Caja creada");
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(cajaSchema.shape),
        });
      },
    };

    if (caja) {
      editarMutation.mutate({ id: caja.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar caja" : "Nueva caja"}
      description="Cada caja requiere una cuenta de fondo exclusiva de efectivo."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={cajaSchema}
          form={form}
          dynamicOptions={{ cuentaFondoId: fondoOptions }}
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear caja"}
          loading={crearMutation.isPending || editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
