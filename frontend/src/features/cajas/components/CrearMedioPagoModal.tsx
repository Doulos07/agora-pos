import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useCrearMedioPagoMutation } from "../hooks/useCajas";
import {
  crearMedioPagoSchema,
  FORMAS_PAGO_OPTIONS,
  type CrearMedioPagoFormValues,
} from "../schemas/cajas.schema";
import type { FormaPago } from "../types/cajas.types";

interface CrearMedioPagoModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export const CrearMedioPagoModal = ({
  open,
  onOpenChange,
}: CrearMedioPagoModalProps) => {
  const crearMutation = useCrearMedioPagoMutation();
  const { data: fondos = [] } = useCuentasFondoQuery(true, { enabled: open });
  const form = useForm<CrearMedioPagoFormValues>({
    resolver: zodResolver(crearMedioPagoSchema),
    defaultValues: {
      nombre: "",
      formaPago: "EFECTIVO",
      cuentaFondoId: "",
      esCuentaCorriente: false,
      usaFondoCaja: true,
      recargoPorcentaje: 0,
      descuentoPorcentaje: 0,
    },
  });

  const esCuentaCorriente = useWatch({ control: form.control, name: "esCuentaCorriente" });
  const usaFondoCaja = useWatch({ control: form.control, name: "usaFondoCaja" });

  const onSubmit = (values: CrearMedioPagoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        formaPago: values.esCuentaCorriente
          ? null
          : ((values.formaPago || null) as FormaPago | null),
        cuentaFondoId:
          values.esCuentaCorriente || values.usaFondoCaja
            ? null
            : values.cuentaFondoId
              ? Number(values.cuentaFondoId)
              : null,
        esCuentaCorriente: values.esCuentaCorriente,
        usaFondoCaja: values.esCuentaCorriente ? false : values.usaFondoCaja,
        recargoPorcentaje: values.recargoPorcentaje,
        descuentoPorcentaje: values.descuentoPorcentaje,
      },
      {
        onSuccess: () => {
          toast.success("Medio de pago creado");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => handleFormApiError(error, form),
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Nuevo medio de pago"
      description="Podés configurar un recargo o un descuento porcentual, pero no ambos."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <FormField
          htmlFor="mp-nombre"
          label="Nombre"
          error={form.formState.errors.nombre?.message}
        >
          <Input id="mp-nombre" {...form.register("nombre")} />
        </FormField>

        <label className="flex cursor-pointer items-center gap-2 text-sm">
          <input
            type="checkbox"
            className="size-4 accent-primary"
            {...form.register("esCuentaCorriente")}
          />
          <span>Es cuenta corriente (Fiado)</span>
        </label>

        {!esCuentaCorriente && (
          <>
            <FormField htmlFor="mp-forma" label="Forma de pago">
              <Select id="mp-forma" {...form.register("formaPago")}>
                {FORMAS_PAGO_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </Select>
            </FormField>

            <label className="flex cursor-pointer items-center gap-2 text-sm">
              <input
                type="checkbox"
                className="size-4 accent-primary"
                {...form.register("usaFondoCaja")}
              />
              <span>Usa el fondo de la caja de la sesión abierta</span>
            </label>

            {!usaFondoCaja && (
              <FormField htmlFor="mp-fondo" label="Cuenta de fondo destino">
                <Select id="mp-fondo" {...form.register("cuentaFondoId")}>
                  <option value="">Seleccionar fondo...</option>
                  {fondos.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.nombre} ({f.tipo})
                    </option>
                  ))}
                </Select>
              </FormField>
            )}
          </>
        )}

        <div className="grid grid-cols-2 gap-3">
          <FormField htmlFor="mp-recargo" label="Recargo (%)">
            <Controller
              control={form.control}
              name="recargoPorcentaje"
              render={({ field }) => (
                <DecimalInput
                  id="mp-recargo"
                  name={field.name}
                  ref={field.ref}
                  maxDecimals={2}
                  value={field.value}
                  onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                  onBlur={field.onBlur}
                />
              )}
            />
          </FormField>
          <FormField
            htmlFor="mp-descuento"
            label="Descuento (%)"
            error={form.formState.errors.descuentoPorcentaje?.message}
          >
            <Controller
              control={form.control}
              name="descuentoPorcentaje"
              render={({ field }) => (
                <DecimalInput
                  id="mp-descuento"
                  name={field.name}
                  ref={field.ref}
                  maxDecimals={2}
                  value={field.value}
                  onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                  onBlur={field.onBlur}
                />
              )}
            />
          </FormField>
        </div>

        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Crear"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
