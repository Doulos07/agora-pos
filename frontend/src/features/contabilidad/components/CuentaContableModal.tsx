import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearCuentaContableMutation,
  useEditarCuentaContableMutation,
} from "../hooks/useContabilidad";
import {
  cuentaContableSchema,
  type CuentaContableFormValues,
} from "../schemas/contabilidad.schema";
import type { CuentaContableResponse } from "../types/contabilidad.types";

interface CuentaContableModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  cuenta: CuentaContableResponse | null;
  cuentasPadre: readonly CuentaContableResponse[];
}

export const CuentaContableModal = ({
  open,
  onOpenChange,
  cuenta,
  cuentasPadre,
}: CuentaContableModalProps) => {
  const crearMutation = useCrearCuentaContableMutation();
  const editarMutation = useEditarCuentaContableMutation();
  const isEditing = Boolean(cuenta);

  const form = useForm<CuentaContableFormValues>({
    resolver: zodResolver(cuentaContableSchema),
    values: cuenta
      ? {
          codigo: cuenta.codigo,
          nombre: cuenta.nombre,
          tipo: cuenta.tipo,
          padreId: cuenta.padreId ? String(cuenta.padreId) : "",
          imputable: cuenta.imputable,
        }
      : {
          codigo: "",
          nombre: "",
          tipo: "ACTIVO",
          padreId: "",
          imputable: true,
        },
  });

  const padreOptions = useMemo(
    () =>
      cuentasPadre
        .filter((item) => !item.imputable && item.id !== cuenta?.id)
        .map((item) => ({
          label: `${item.codigo} — ${item.nombre} (${item.tipo})`,
          value: String(item.id),
        })),
    [cuentasPadre, cuenta?.id],
  );

  const onSubmit = (values: CuentaContableFormValues) => {
    const payload = {
      codigo: values.codigo,
      nombre: values.nombre,
      tipo: values.tipo,
      padreId: values.padreId ? Number(values.padreId) : null,
      imputable: values.imputable,
    };

    const options = {
      onSuccess: () => {
        toast.success(
          isEditing ? "Cuenta contable actualizada" : "Cuenta contable creada",
        );
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(cuentaContableSchema.shape),
        });
      },
    };

    if (cuenta) {
      editarMutation.mutate({ id: cuenta.id, payload }, options);
    } else {
      crearMutation.mutate(payload, options);
    }
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar cuenta contable" : "Nueva cuenta contable"}
      description="Las cuentas padre deben ser no imputables y del mismo tipo."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={cuentaContableSchema}
          form={form}
          dynamicOptions={{ padreId: padreOptions }}
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear cuenta"}
          loading={crearMutation.isPending || editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
