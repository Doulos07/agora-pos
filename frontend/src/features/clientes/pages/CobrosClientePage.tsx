import { zodResolver } from "@hookform/resolvers/zod";
import { AlertTriangle, Search } from "lucide-react";
import { useMemo, useState } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { FORMAS_PAGO_OPTIONS } from "@/features/cajas";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError } from "@/shared/api/apiError";
import { ConfirmDialog } from "@/shared/components/ConfirmDialog";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { Input, Label, Select, Textarea } from "@/shared/components/ui/input";
import {
  useIdempotencyKey,
  useRotateKeyOnValuesChange,
} from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useClientesQuery,
  useRegistrarCobroClienteMutation,
} from "../hooks/useClientes";
import {
  cobroClienteSchema,
  type CobroClienteFormValues,
} from "../schemas/clientes.schema";

const formatSaldoCliente = (saldo: number): string => {
  if (saldo < 0) return `A favor ${formatCurrency(Math.abs(saldo))}`;
  if (saldo > 0) return `Debe ${formatCurrency(saldo)}`;
  return `Al día (${formatCurrency(0)})`;
};

export const CobrosClientePage = () => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const [clienteFiltro, setClienteFiltro] = useState("");
  const [confirmExcessValues, setConfirmExcessValues] =
    useState<CobroClienteFormValues | null>(null);

  const { data: clientes = [] } = useClientesQuery({ soloActivos: true });
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const registrarMutation = useRegistrarCobroClienteMutation();

  const clientesFiltrados = useMemo(() => {
    const term = clienteFiltro.trim().toLowerCase();
    if (!term) return clientes;
    return clientes.filter(
      (c) =>
        c.nombreCompleto.toLowerCase().includes(term) ||
        c.dni.toLowerCase().includes(term),
    );
  }, [clientes, clienteFiltro]);

  const form = useForm<CobroClienteFormValues>({
    resolver: zodResolver(cobroClienteSchema),
    defaultValues: {
      clienteId: "",
      cuentaFondoId: "",
      formaPago: "EFECTIVO",
      monto: 0,
      comprobantePago: "",
      observacion: "",
    },
  });

  const watchedValues = useWatch({ control: form.control });
  useRotateKeyOnValuesChange(watchedValues, rotateKey);

  const selectedClienteId = useWatch({
    control: form.control,
    name: "clienteId",
  });
  const selectedFormaPago = useWatch({
    control: form.control,
    name: "formaPago",
  });
  const watchedMonto = useWatch({ control: form.control, name: "monto" });
  const fondosCompatibles = useMemo(
    () =>
      selectedFormaPago === "EFECTIVO"
        ? fondos.filter((f) => f.tipo === "EFECTIVO")
        : fondos.filter((f) => f.tipo !== "EFECTIVO"),
    [fondos, selectedFormaPago],
  );
  const clienteSeleccionado = clientes.find(
    (c) => String(c.id) === selectedClienteId,
  );
  const generaSaldoAFavor =
    clienteSeleccionado !== undefined &&
    Number.isFinite(watchedMonto) &&
    watchedMonto > clienteSeleccionado.saldo;

  const ejecutarCobro = (values: CobroClienteFormValues) => {
    registrarMutation.mutate(
      {
        idempotencyKey,
        clienteId: Number(values.clienteId),
        cuentaFondoId: Number(values.cuentaFondoId),
        formaPago: values.formaPago,
        monto: values.monto,
        comprobantePago: values.comprobantePago || null,
        observacion: values.observacion || null,
      },
      {
        onSuccess: (res) => {
          toast.success(
            `Cobro #${res.id} registrado. Saldo resultante: ${formatSaldoCliente(res.saldoClienteResultante)}`,
          );
          rotateKey();
          setConfirmExcessValues(null);
          setClienteFiltro("");
          form.reset({
            clienteId: "",
            cuentaFondoId: values.cuentaFondoId,
            formaPago: values.formaPago,
            monto: 0,
            comprobantePago: "",
            observacion: "",
          });
        },
        onError: (error) => {
          setConfirmExcessValues(null);
          handleFormApiError(error, form);
        },
      },
    );
  };

  const onSubmit = (values: CobroClienteFormValues) => {
    // RN-FIA-03: advertir antes de confirmar si el pago supera la deuda actual
    if (clienteSeleccionado && values.monto > clienteSeleccionado.saldo) {
      setConfirmExcessValues(values);
      return;
    }
    ejecutarCobro(values);
  };

  return (
    <section className="mx-auto flex w-full max-w-xl flex-col gap-5">
      <PageHeader
        title="Cobro de cuenta corriente"
        description="Registrá pagos de cuenta corriente."
      />

      <Card>
        <CardHeader>
          <CardTitle>Registrar cobro</CardTitle>
          <CardDescription>
            Si el cobro es en efectivo, necesitás tener un turno de caja abierto.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="flex flex-col gap-4"
          >
            <div className="flex flex-col gap-2">
              <Label htmlFor="cobro-cliente-buscar">
                Buscar cliente por nombre o DNI
              </Label>
              <div className="relative">
                <Search className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
                <Input
                  id="cobro-cliente-buscar"
                  placeholder="Ej. 30123456 o Juan Pérez"
                  value={clienteFiltro}
                  onChange={(event) => setClienteFiltro(event.target.value)}
                  className="pl-9"
                />
              </div>
              {clienteFiltro.trim() &&
                clientesFiltrados.length === 1 &&
                clientesFiltrados[0] &&
                String(clientesFiltrados[0].id) !== selectedClienteId && (
                  <Button
                    type="button"
                    variant="outline"
                    size="xs"
                    className="self-start"
                    onClick={() => {
                      const match = clientesFiltrados[0];
                      if (match) {
                        form.setValue("clienteId", String(match.id), {
                          shouldValidate: true,
                        });
                      }
                    }}
                  >
                    Seleccionar: {clientesFiltrados[0].nombreCompleto} (DNI{" "}
                    {clientesFiltrados[0].dni})
                  </Button>
                )}

              <Label htmlFor="cobro-cliente" className="mt-1">
                Cliente
              </Label>
              <Select id="cobro-cliente" {...form.register("clienteId")}>
                <option value="">
                  {clientesFiltrados.length === 0
                    ? "Sin coincidencias"
                    : "Seleccionar cliente..."}
                </option>
                {clientesFiltrados.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombreCompleto} — DNI {c.dni} —{" "}
                    {formatSaldoCliente(c.saldo)}
                  </option>
                ))}
              </Select>
              {form.formState.errors.clienteId?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.clienteId.message}
                </p>
              )}
            </div>

            {clienteSeleccionado && (
              <div className="rounded-lg border border-border bg-muted/30 p-3 text-sm">
                DNI:{" "}
                <span className="font-mono font-medium">
                  {clienteSeleccionado.dni}
                </span>{" "}
                · Saldo actual:{" "}
                <span className="font-mono font-semibold">
                  {formatSaldoCliente(clienteSeleccionado.saldo)}
                </span>{" "}
                · Límite:{" "}
                <span className="font-mono">
                  {formatCurrency(clienteSeleccionado.limiteCredito)}
                </span>
              </div>
            )}

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div className="flex flex-col gap-1">
                <Label htmlFor="cobro-forma">Forma de pago</Label>
                <Select
                  id="cobro-forma"
                  {...form.register("formaPago", {
                    onChange: () => {
                      form.setValue("cuentaFondoId", "", {
                        shouldValidate: false,
                      });
                    },
                  })}
                >
                  {FORMAS_PAGO_OPTIONS.map((opt) => (
                    <option key={opt.value} value={opt.value}>
                      {opt.label}
                    </option>
                  ))}
                </Select>
              </div>
              <div className="flex flex-col gap-1">
                <Label htmlFor="cobro-fondo">Cuenta de fondo destino</Label>
                <Select id="cobro-fondo" {...form.register("cuentaFondoId")}>
                  <option value="">
                    {fondosCompatibles.length === 0
                      ? "Sin fondos compatibles"
                      : "Seleccionar fondo..."}
                  </option>
                  {fondosCompatibles.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.nombre} ({f.tipo})
                    </option>
                  ))}
                </Select>
                {form.formState.errors.cuentaFondoId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.cuentaFondoId.message}
                  </p>
                )}
              </div>
            </div>

            <div className="flex flex-col gap-1">
              <Label htmlFor="cobro-monto">Monto a cobrar</Label>
              <Controller
                control={form.control}
                name="monto"
                render={({ field }) => (
                  <DecimalInput
                    id="cobro-monto"
                    name={field.name}
                    ref={field.ref}
                    maxDecimals={2}
                    value={field.value}
                    onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                    onBlur={field.onBlur}
                  />
                )}
              />
              {form.formState.errors.monto?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.monto.message}
                </p>
              )}
              {generaSaldoAFavor && (
                <p className="flex items-center gap-1.5 text-xs text-amber-700 dark:text-amber-400">
                  <AlertTriangle className="size-3.5 shrink-0" />
                  El monto supera la deuda actual: quedará saldo a favor del cliente.
                </p>
              )}
            </div>

            <div className="flex flex-col gap-1">
              <Label htmlFor="cobro-comp">Nro. comprobante (opcional)</Label>
              <Input id="cobro-comp" {...form.register("comprobantePago")} />
            </div>

            <div className="flex flex-col gap-1">
              <Label htmlFor="cobro-obs">Observación (opcional)</Label>
              <Textarea id="cobro-obs" {...form.register("observacion")} />
            </div>

            <Button type="submit" disabled={registrarMutation.isPending}>
              {registrarMutation.isPending
                ? "Registrando..."
                : "Registrar cobro"}
            </Button>
          </form>
        </CardContent>
      </Card>

      <ConfirmDialog
        open={Boolean(confirmExcessValues)}
        onOpenChange={(open) => {
          if (!open) setConfirmExcessValues(null);
        }}
        title="Saldo a favor del cliente"
        description={
          clienteSeleccionado && confirmExcessValues
            ? `El monto (${formatCurrency(confirmExcessValues.monto)}) supera la deuda actual (${formatSaldoCliente(clienteSeleccionado.saldo)}). El cliente quedará con saldo a favor de ${formatCurrency(confirmExcessValues.monto - clienteSeleccionado.saldo)}. ¿Confirmás el cobro?`
            : ""
        }
        confirmLabel="Confirmar cobro"
        loading={registrarMutation.isPending}
        onConfirm={() => {
          if (confirmExcessValues) ejecutarCobro(confirmExcessValues);
        }}
      />
    </section>
  );
};
