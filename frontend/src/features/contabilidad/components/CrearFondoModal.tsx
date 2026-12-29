import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearCuentaFondoMutation,
  useCuentasContableQuery,
} from "../hooks/useContabilidad";
import {
  crearCuentaFondoSchema,
  type CrearCuentaFondoFormValues,
} from "../schemas/contabilidad.schema";

interface CrearFondoModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export const CrearFondoModal = ({
  open,
  onOpenChange,
}: CrearFondoModalProps) => {
  const crearMutation = useCrearCuentaFondoMutation();
  const { data: cuentasActivo = [] } = useCuentasContableQuery({
    tipo: "ACTIVO",
    imputable: true,
    activo: true,
  });

  const cuentaOptions = useMemo(
    () =>
      cuentasActivo.map((cuenta) => ({
        label: `${cuenta.codigo} — ${cuenta.nombre}`,
        value: String(cuenta.id),
      })),
    [cuentasActivo],
  );

  const form = useForm<CrearCuentaFondoFormValues>({
    resolver: zodResolver(crearCuentaFondoSchema),
    defaultValues: { nombre: "", tipo: "EFECTIVO", cuentaContableId: "" },
  });

  const onSubmit = (values: CrearCuentaFondoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        tipo: values.tipo,
        cuentaContableId: Number(values.cuentaContableId),
      },
      {
        onSuccess: () => {
          toast.success("Cuenta de fondo creada");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(crearCuentaFondoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={(next) => {
        if (!next) form.reset();
        onOpenChange(next);
      }}
      title="Nueva cuenta de fondo"
      description="Cada fondo se vincula de forma exclusiva (1 a 1) a una cuenta de ACTIVO imputable."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={crearCuentaFondoSchema}
          form={form}
          dynamicOptions={{ cuentaContableId: cuentaOptions }}
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Crear fondo"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
