import { zodResolver } from "@hookform/resolvers/zod";
import { Controller, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import {
  useCuentasContableQuery,
  useCuentasFondoQuery,
} from "@/features/contabilidad";
import { handleFormApiError } from "@/shared/api/apiError";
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
import { Label, Select, Textarea } from "@/shared/components/ui/input";
import {
  useIdempotencyKey,
  useRotateKeyOnValuesChange,
} from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import { MovimientosFondoHistorial } from "../components/MovimientosFondoHistorial";
import { useRegistrarMovimientoFondoMutation } from "../hooks/useCajas";
import {
  movimientoFondoSchema,
  TIPOS_MOVIMIENTO_FONDO,
  type MovimientoFondoFormValues,
} from "../schemas/cajas.schema";

export const MovimientosFondoPage = () => {
  const canManageContabilidad = usePermission({
    permission: "contabilidad:gestionar",
  });
  const canRegistrarMovimiento = usePermission({
    anyPermission: [
      "cajas:operar",
      "cajas:gestionar",
      "contabilidad:gestionar",
    ],
  });
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const { data: cuentasContable = [] } = useCuentasContableQuery(
    { imputable: true, activo: true },
    { enabled: canManageContabilidad },
  );
  const registrarMutation = useRegistrarMovimientoFondoMutation();

  const tiposDisponibles = canManageContabilidad
    ? TIPOS_MOVIMIENTO_FONDO
    : TIPOS_MOVIMIENTO_FONDO.filter((opt) => opt.value === "TRANSFERENCIA");

  const form = useForm<MovimientoFondoFormValues>({
    resolver: zodResolver(movimientoFondoSchema),
    defaultValues: {
      tipo: "TRANSFERENCIA",
      cuentaFondoOrigenId: "",
      cuentaFondoDestinoId: "",
      cuentaContableContrapartidaId: "",
      monto: 0,
      motivo: "",
    },
  });

  const watchedValues = useWatch({ control: form.control });
  useRotateKeyOnValuesChange(watchedValues, rotateKey);

  const tipo = useWatch({ control: form.control, name: "tipo" });
  const reqOrigen =
    tipo === "TRANSFERENCIA" || tipo === "RETIRO" || tipo === "GASTO";
  const reqDestino =
    tipo === "TRANSFERENCIA" || tipo === "APORTE" || tipo === "INGRESO";
  const reqContrapartida = tipo !== "TRANSFERENCIA";

  const onSubmit = (values: MovimientoFondoFormValues) => {
    registrarMutation.mutate(
      {
        idempotencyKey,
        tipo: values.tipo,
        cuentaFondoOrigenId: reqOrigen
          ? Number(values.cuentaFondoOrigenId)
          : null,
        cuentaFondoDestinoId: reqDestino
          ? Number(values.cuentaFondoDestinoId)
          : null,
        cuentaContableContrapartidaId: reqContrapartida
          ? Number(values.cuentaContableContrapartidaId)
          : null,
        monto: values.monto,
        motivo: values.motivo,
      },
      {
        onSuccess: (res) => {
          toast.success(`Movimiento #${res.id} registrado`);
          rotateKey();
          form.reset({
            tipo: values.tipo,
            cuentaFondoOrigenId: "",
            cuentaFondoDestinoId: "",
            cuentaContableContrapartidaId: "",
            monto: 0,
            motivo: "",
          });
        },
        onError: (error) => {
          handleFormApiError(error, form);
        },
      },
    );
  };

  return (
    <section className="mx-auto flex w-full max-w-5xl flex-col gap-5">
      <PageHeader
        title="Movimientos de fondo"
        description="Registrá transferencias, aportes, ingresos, retiros o gastos menores."
      />

      {canRegistrarMovimiento && (
      <Card>
        <CardHeader>
          <CardTitle>Nuevo movimiento</CardTitle>
          <CardDescription>
            {canManageContabilidad
              ? "El historial de movimientos se consulta abajo o en el Libro Diario y Libro Mayor."
              : "Tu rol puede registrar transferencias vinculadas a una caja física abierta."}
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="grid grid-cols-1 gap-4 md:grid-cols-2"
          >
            <div className="flex flex-col gap-1">
              <Label htmlFor="mf-tipo">Tipo de movimiento</Label>
              <Select id="mf-tipo" {...form.register("tipo")}>
                {tiposDisponibles.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </Select>
            </div>

            {reqOrigen && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="mf-origen">Cuenta de fondo origen</Label>
                <Select
                  id="mf-origen"
                  {...form.register("cuentaFondoOrigenId")}
                >
                  <option value="">Seleccionar origen...</option>
                  {fondos.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.nombre}
                      {f.saldoActual !== null
                        ? ` (${formatCurrency(f.saldoActual)})`
                        : ""}
                    </option>
                  ))}
                </Select>
                {form.formState.errors.cuentaFondoOrigenId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.cuentaFondoOrigenId.message}
                  </p>
                )}
              </div>
            )}

            {reqDestino && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="mf-destino">Cuenta de fondo destino</Label>
                <Select
                  id="mf-destino"
                  {...form.register("cuentaFondoDestinoId")}
                >
                  <option value="">Seleccionar destino...</option>
                  {fondos.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.nombre}
                      {f.saldoActual !== null
                        ? ` (${formatCurrency(f.saldoActual)})`
                        : ""}
                    </option>
                  ))}
                </Select>
                {form.formState.errors.cuentaFondoDestinoId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.cuentaFondoDestinoId.message}
                  </p>
                )}
              </div>
            )}

            {reqContrapartida && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="mf-contra">
                  Cuenta contable de contrapartida
                </Label>
                <Select
                  id="mf-contra"
                  {...form.register("cuentaContableContrapartidaId")}
                >
                  <option value="">Seleccionar cuenta...</option>
                  {cuentasContable.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.codigo} — {c.nombre} ({c.tipo})
                    </option>
                  ))}
                </Select>
                {form.formState.errors.cuentaContableContrapartidaId
                  ?.message && (
                  <p className="text-xs text-destructive">
                    {
                      form.formState.errors.cuentaContableContrapartidaId
                        .message
                    }
                  </p>
                )}
              </div>
            )}

            <div className="flex flex-col gap-1">
              <Label htmlFor="mf-monto">Monto</Label>
              <Controller
                control={form.control}
                name="monto"
                render={({ field }) => (
                  <DecimalInput
                    id="mf-monto"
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
            </div>

            <div className="flex flex-col gap-1 md:col-span-2">
              <Label htmlFor="mf-motivo">Motivo</Label>
              <Textarea
                id="mf-motivo"
                placeholder="Detalle obligatorio del movimiento"
                {...form.register("motivo")}
              />
              {form.formState.errors.motivo?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.motivo.message}
                </p>
              )}
            </div>

            <div className="flex justify-end border-t border-border pt-4 md:col-span-2">
              <Button type="submit" disabled={registrarMutation.isPending}>
                {registrarMutation.isPending
                  ? "Registrando..."
                  : "Registrar movimiento"}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
      )}

      <MovimientosFondoHistorial
        fondos={fondos}
        canSeeContrapartida={canManageContabilidad}
      />
    </section>
  );
};
