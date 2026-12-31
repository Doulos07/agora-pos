import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { FORMAS_PAGO_OPTIONS } from "@/features/cajas";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import {
  useIdempotencyKey,
  useRotateKeyOnValuesChange,
} from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import { useRegistrarCompraPagoMutation } from "../hooks/useCompras";
import {
  registrarCompraPagoSchema,
  type RegistrarCompraPagoFormValues,
} from "../schemas/compras.schema";
import type { CompraResponse } from "../types/compras.types";

interface PagoCompraModalProps {
  compra: CompraResponse | null;
  onClose: () => void;
}

export const PagoCompraModal = ({ compra, onClose }: PagoCompraModalProps) => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: fondos = [] } = useCuentasFondoQuery(true, {
    enabled: Boolean(compra),
  });
  const pagoMutation = useRegistrarCompraPagoMutation();

  const form = useForm<RegistrarCompraPagoFormValues>({
    resolver: zodResolver(registrarCompraPagoSchema),
    defaultValues: {
      cuentaFondoId: "",
      formaPago: "TRANSFERENCIA",
      monto: 0,
      comprobantePago: "",
    },
  });

  const watchedValues = useWatch({ control: form.control });
  useRotateKeyOnValuesChange(watchedValues, rotateKey);

  const closeAndReset = () => {
    form.reset({
      cuentaFondoId: "",
      formaPago: "TRANSFERENCIA",
      monto: 0,
      comprobantePago: "",
    });
    rotateKey();
    onClose();
  };

  const selectedFormaPago = useWatch({
    control: form.control,
    name: "formaPago",
  });
  const fondosCompatibles = useMemo(
    () =>
      selectedFormaPago === "EFECTIVO"
        ? fondos.filter((f) => f.tipo === "EFECTIVO")
        : fondos.filter((f) => f.tipo !== "EFECTIVO"),
    [fondos, selectedFormaPago],
  );

  const onSubmit = (values: RegistrarCompraPagoFormValues) => {
    if (!compra) return;
    pagoMutation.mutate(
      {
        id: compra.id,
        payload: {
          idempotencyKey,
          cuentaFondoId: Number(values.cuentaFondoId),
          formaPago: values.formaPago,
          monto: values.monto,
          comprobantePago: values.comprobantePago || null,
        },
      },
      {
        onSuccess: (res) => {
          toast.success(
            `Pago registrado. Saldo pendiente: ${formatCurrency(res.saldoPendienteCompra)}`,
          );
          closeAndReset();
        },
        onError: (error) => handleFormApiError(error, form),
      },
    );
  };

  return (
    <Modal
      open={Boolean(compra)}
      onOpenChange={(open) => {
        if (!open) closeAndReset();
      }}
      title={compra ? `Pagar compra #${compra.id}` : "Registrar pago"}
      description={
        compra
          ? `${compra.proveedorRazonSocial} · Total: ${formatCurrency(compra.total)}`
          : undefined
      }
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <FormField
          htmlFor="cp-fondo"
          label="Cuenta de fondo origen"
          error={form.formState.errors.cuentaFondoId?.message}
        >
          <Select id="cp-fondo" {...form.register("cuentaFondoId")}>
            <option value="">
              {fondosCompatibles.length === 0
                ? "Sin fondos compatibles"
                : "Seleccionar fondo..."}
            </option>
            {fondosCompatibles.map((f) => (
              <option key={f.id} value={f.id}>
                {f.nombre}
                {f.saldoActual !== null
                  ? ` (${formatCurrency(f.saldoActual)})`
                  : ""}
              </option>
            ))}
          </Select>
        </FormField>
        <FormField htmlFor="cp-forma" label="Forma de pago">
          <Select
            id="cp-forma"
            {...form.register("formaPago", {
              onChange: () => {
                form.setValue("cuentaFondoId", "", { shouldValidate: false });
              },
            })}
          >
            {FORMAS_PAGO_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </Select>
        </FormField>
        <FormField
          htmlFor="cp-monto"
          label="Monto"
          error={form.formState.errors.monto?.message}
        >
          <Controller
            control={form.control}
            name="monto"
            render={({ field }) => (
              <DecimalInput
                id="cp-monto"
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
        <FormField htmlFor="cp-comp" label="Comprobante (opcional)">
          <Input id="cp-comp" {...form.register("comprobantePago")} />
        </FormField>
        <FormActions
          onCancel={closeAndReset}
          submitLabel="Registrar pago"
          loadingLabel="Registrando..."
          loading={pagoMutation.isPending}
        />
      </form>
    </Modal>
  );
};
