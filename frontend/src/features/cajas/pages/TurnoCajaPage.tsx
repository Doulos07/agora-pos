import { zodResolver } from "@hookform/resolvers/zod";
import { Lock, Unlock } from "lucide-react";
import { useState } from "react";
import { Controller, useForm } from "react-hook-form";
import { useNavigate } from "react-router";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import { useConfiguracionQuery } from "@/features/configuracion";
import { handleFormApiError } from "@/shared/api/apiError";
import { ConfirmDialog } from "@/shared/components/ConfirmDialog";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { Label, Select } from "@/shared/components/ui/input";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  clearTerminalCajaId,
  setTerminalCajaId,
  useAbrirSesionMutation,
  useCajasQuery,
  useCerrarSesionMutation,
  useSesionCajaOperativaQuery,
} from "../hooks/useCajas";
import {
  abrirSesionSchema,
  cerrarSesionSchema,
  type AbrirSesionFormValues,
  type CerrarSesionFormValues,
} from "../schemas/cajas.schema";

/**
 * Pantalla operativa de turno de caja:
 * - Apertura (RN-CAJ-08): precarga `montoInicial` con `saldoActual` de la caja elegida.
 * - Cierre con arqueo ciego (RN-CAJ-03): solicita ÚNICAMENTE `efectivoDeclarado`.
 *   Nunca muestra efectivo esperado ni diferencia.
 */
export const TurnoCajaPage = () => {
  const navigate = useNavigate();
  const canGestionarSesiones = usePermission({
    anyPermission: ["cajas:gestionar", "cajas:auditar"],
  });
  const { data: configuracion } = useConfiguracionQuery();
  const {
    sesionActiva,
    esSesionAjena,
    sesionesAbiertas,
    isLoading: loadingSesion,
  } = useSesionCajaOperativaQuery(true);
  const { data: cajas = [] } = useCajasQuery();
  const abrirMutation = useAbrirSesionMutation();
  const cerrarMutation = useCerrarSesionMutation();

  const idsAbiertos = new Set(sesionesAbiertas.map((s) => s.cajaId));
  const cajasActivas = cajas.filter((c) => c.activo && !idsAbiertos.has(c.id));

  const abrirForm = useForm<AbrirSesionFormValues>({
    resolver: zodResolver(abrirSesionSchema),
    defaultValues: { cajaId: "", montoInicial: 0 },
  });

  const [pendingCierreMonto, setPendingCierreMonto] = useState<number | null>(
    null,
  );

  const cerrarForm = useForm<CerrarSesionFormValues>({
    resolver: zodResolver(cerrarSesionSchema),
    defaultValues: { efectivoDeclarado: "" },
  });

  const handleCajaChange = (cajaIdStr: string) => {
    abrirForm.setValue("cajaId", cajaIdStr, { shouldValidate: true });
    const selected = cajasActivas.find((c) => String(c.id) === cajaIdStr);
    if (selected && selected.saldoActual !== null) {
      abrirForm.setValue("montoInicial", selected.saldoActual, {
        shouldValidate: true,
      });
    }
  };

  const onAbrir = (values: AbrirSesionFormValues) => {
    abrirMutation.mutate(
      { cajaId: Number(values.cajaId), montoInicial: values.montoInicial },
      {
        onSuccess: (sesion) => {
          toast.success(`Turno abierto en ${sesion.cajaNombre}`);
          abrirForm.reset();
        },
        onError: (error) => {
          handleFormApiError(error, abrirForm, {
            fields: Object.keys(abrirSesionSchema.shape),
          });
        },
      },
    );
  };

  const onCerrar = (values: CerrarSesionFormValues) => {
    if (!sesionActiva) return;
    setPendingCierreMonto(Number(values.efectivoDeclarado));
  };

  const confirmarCierre = () => {
    if (!sesionActiva || pendingCierreMonto === null) return;
    cerrarMutation.mutate(
      {
        sesionId: sesionActiva.id,
        payload: { efectivoDeclarado: pendingCierreMonto },
      },
      {
        onSuccess: () => {
          toast.success("Turno cerrado correctamente");
          setPendingCierreMonto(null);
          cerrarForm.reset({ efectivoDeclarado: "" });
          navigate("/", { replace: true });
        },
        onError: (error) => {
          setPendingCierreMonto(null);
          handleFormApiError(error, cerrarForm, {
            fields: Object.keys(cerrarSesionSchema.shape),
          });
        },
      },
    );
  };

  if (loadingSesion) {
    return (
      <p className="text-sm text-muted-foreground">Verificando turno...</p>
    );
  }

  return (
    <section className="mx-auto flex w-full max-w-xl flex-col gap-5">
      <PageHeader
        title="Turno de caja"
        description={
          sesionActiva
            ? esSesionAjena
              ? `Hay una sesión abierta por ${sesionActiva.usuarioApertura}. Podés continuar operando o cerrarla con arqueo ciego.`
              : "Tenés una sesión abierta. Contá el efectivo en caja para cerrar tu turno."
            : "Abrí un turno de caja para habilitar ventas y cobros en efectivo."
        }
      />

      {!sesionActiva ? (
        <>
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <Unlock className="size-4" />
                Abrir sesión de caja
              </CardTitle>
              <CardDescription>
                {cajasActivas.length > 0
                  ? "Elegí la caja física de esta computadora para iniciar tu turno."
                  : "No hay cajas cerradas disponibles para abrir."}
              </CardDescription>
            </CardHeader>
            <CardContent>
              <form
                onSubmit={abrirForm.handleSubmit(onAbrir)}
                noValidate
                autoComplete="off"
                className="flex flex-col gap-4"
              >
                <div className="flex flex-col gap-1.5">
                  <Label htmlFor="turno-caja">Caja física</Label>
                  <Select
                    id="turno-caja"
                    {...abrirForm.register("cajaId")}
                    onChange={(event) => handleCajaChange(event.target.value)}
                  >
                    <option value="">Seleccionar caja...</option>
                    {cajasActivas.map((caja) => (
                      <option key={caja.id} value={caja.id}>
                        {caja.nombre}{" "}
                        {caja.saldoActual !== null
                          ? `(Saldo: ${formatCurrency(caja.saldoActual)})`
                          : ""}
                      </option>
                    ))}
                  </Select>
                  {abrirForm.formState.errors.cajaId?.message && (
                    <p className="text-xs text-destructive">
                      {abrirForm.formState.errors.cajaId.message}
                    </p>
                  )}
                </div>

                <div className="flex flex-col gap-1.5">
                  <Label htmlFor="turno-monto-inicial">Monto inicial</Label>
                  <Controller
                    control={abrirForm.control}
                    name="montoInicial"
                    render={({ field }) => (
                      <DecimalInput
                        id="turno-monto-inicial"
                        name={field.name}
                        ref={field.ref}
                        maxDecimals={2}
                        value={field.value}
                        onValueChange={(num) =>
                          field.onChange(num ?? Number.NaN)
                        }
                        onBlur={field.onBlur}
                      />
                    )}
                  />
                  {abrirForm.formState.errors.montoInicial?.message && (
                    <p className="text-xs text-destructive">
                      {abrirForm.formState.errors.montoInicial.message}
                    </p>
                  )}
                </div>

                <Button
                  type="submit"
                  disabled={abrirMutation.isPending || cajasActivas.length === 0}
                >
                  {abrirMutation.isPending ? "Abriendo..." : "Abrir turno"}
                </Button>
              </form>
            </CardContent>
          </Card>

          {canGestionarSesiones && sesionesAbiertas.length > 0 && (
            <Card>
              <CardHeader>
                <CardTitle className="flex items-center gap-2 text-base">
                  <Lock className="size-4" />
                  Sesiones abiertas en el local
                </CardTitle>
                <CardDescription>
                  Si esta computadora es la misma caja o necesitás hacer relevo
                  de turno, vinculala explícitamente.
                </CardDescription>
              </CardHeader>
              <CardContent className="flex flex-col gap-2">
                {sesionesAbiertas.map((s) => (
                  <div
                    key={s.id}
                    className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-border p-3"
                  >
                    <div className="text-sm">
                      <div className="font-medium">{s.cajaNombre}</div>
                      <div className="text-xs text-muted-foreground">
                        Abrió: {s.usuarioApertura} ·{" "}
                        {formatDateTime(
                          s.fechaApertura,
                          configuracion?.zonaHoraria,
                        )}
                      </div>
                    </div>
                    <Button
                      type="button"
                      variant="outline"
                      size="sm"
                      onClick={() => {
                        setTerminalCajaId(s.cajaId);
                        toast.success(
                          `Esta PC quedó vinculada a ${s.cajaNombre}`,
                        );
                      }}
                    >
                      Usar en esta PC
                    </Button>
                  </div>
                ))}
              </CardContent>
            </Card>
          )}
        </>
      ) : (
        <Card>
          <CardHeader>
            <div className="flex items-center justify-between gap-2">
              <CardTitle className="flex items-center gap-2">
                <Lock className="size-4" />
                {sesionActiva.cajaNombre}
              </CardTitle>
              <Badge variant="success">ABIERTA</Badge>
            </div>
            <CardDescription>
              Apertura:{" "}
              {formatDateTime(
                sesionActiva.fechaApertura,
                configuracion?.zonaHoraria,
              )}{" "}
              · Monto inicial: {formatCurrency(sesionActiva.montoInicial)}
              {esSesionAjena ? ` · Abrió: ${sesionActiva.usuarioApertura}` : ""}
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form
              onSubmit={cerrarForm.handleSubmit(onCerrar)}
              noValidate
              autoComplete="off"
              className="flex flex-col gap-4"
            >
              <SchemaFields schema={cerrarSesionSchema} form={cerrarForm} />

              <div className="flex flex-wrap gap-2">
                <Button
                  type="submit"
                  variant="destructive"
                  disabled={cerrarMutation.isPending}
                >
                  {cerrarMutation.isPending
                    ? "Cerrando turno..."
                    : "Cerrar turno de caja"}
                </Button>
                {esSesionAjena && canGestionarSesiones && (
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => clearTerminalCajaId()}
                  >
                    Desvincular de esta PC
                  </Button>
                )}
              </div>
            </form>
          </CardContent>
        </Card>
      )}

      <ConfirmDialog
        open={pendingCierreMonto !== null}
        onOpenChange={(open) => {
          if (!open) setPendingCierreMonto(null);
        }}
        title="Confirmar cierre de turno"
        description={
          pendingCierreMonto === 0
            ? `Vas a cerrar el turno declarando ${formatCurrency(0)}. Verificá que no haya billetes ni monedas en caja antes de confirmar.`
            : `Vas a cerrar el turno declarando ${formatCurrency(pendingCierreMonto ?? 0)}. Esta acción no se puede deshacer.`
        }
        confirmLabel="Sí, cerrar turno"
        destructive
        loading={cerrarMutation.isPending}
        onConfirm={confirmarCierre}
      />
    </section>
  );
};
