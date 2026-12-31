import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Trash2 } from "lucide-react";
import { Controller, useFieldArray, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { PageHeader } from "@/shared/components/PageHeader";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { Input, Label } from "@/shared/components/ui/input";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCrearAsientoManualMutation,
  useCuentasContableQuery,
} from "../hooks/useContabilidad";
import {
  crearAsientoSchema,
  type CrearAsientoFormValues,
} from "../schemas/contabilidad.schema";

export const AsientosManualesPage = () => {
  const { data: cuentas = [] } = useCuentasContableQuery({
    imputable: true,
    activo: true,
  });
  const crearMutation = useCrearAsientoManualMutation();

  const form = useForm<CrearAsientoFormValues>({
    resolver: zodResolver(crearAsientoSchema),
    defaultValues: {
      descripcion: "",
      lineas: [
        { cuentaContableId: 0, debe: 0, haber: 0 },
        { cuentaContableId: 0, debe: 0, haber: 0 },
      ],
    },
  });

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "lineas",
  });

  const watchedLineas = useWatch({ control: form.control, name: "lineas" });
  const totalDebe = watchedLineas.reduce(
    (sum, linea) => sum + (Number.isFinite(linea.debe) ? linea.debe : 0),
    0,
  );
  const totalHaber = watchedLineas.reduce(
    (sum, linea) => sum + (Number.isFinite(linea.haber) ? linea.haber : 0),
    0,
  );
  const balanceado =
    Math.round(totalDebe * 100) === Math.round(totalHaber * 100) &&
    totalDebe > 0;

  const onSubmit = (values: CrearAsientoFormValues) => {
    crearMutation.mutate(values, {
      onSuccess: (asiento) => {
        toast.success(`Asiento #${asiento.id} registrado correctamente`);
        form.reset({
          descripcion: "",
          lineas: [
            { cuentaContableId: 0, debe: 0, haber: 0 },
            { cuentaContableId: 0, debe: 0, haber: 0 },
          ],
        });
      },
      onError: (error) => {
        handleFormApiError(error, form, {
          fallbackMessage: "No se pudo registrar el asiento contable.",
        });
      },
    });
  };

  return (
    <section className="mx-auto flex w-full max-w-4xl flex-col gap-5">
      <PageHeader
        title="Nuevo asiento manual"
        description="Registrá asientos de partida doble. Podés consultarlos en el Libro Diario."
      />

      <Card>
        <CardHeader>
          <CardTitle>Comprobante contable</CardTitle>
        </CardHeader>
        <CardContent>
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="flex flex-col gap-5"
          >
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="asiento-descripcion">Descripción</Label>
              <Input
                id="asiento-descripcion"
                placeholder="Ej. Asiento de apertura de ejercicio"
                {...form.register("descripcion")}
              />
              {form.formState.errors.descripcion?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.descripcion.message}
                </p>
              )}
            </div>

            <div className="flex flex-col gap-3">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">Líneas del asiento</span>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    append({ cuentaContableId: 0, debe: 0, haber: 0 })
                  }
                >
                  <Plus />
                  Agregar línea
                </Button>
              </div>

              <div className="overflow-x-auto rounded-lg border border-border">
                <table className="w-full border-collapse text-left text-sm">
                  <thead>
                    <tr className="border-b border-border bg-muted/50 text-xs text-muted-foreground uppercase">
                      <th className="px-3 py-2">Cuenta imputable</th>
                      <th className="w-36 px-3 py-2 text-right">Debe</th>
                      <th className="w-36 px-3 py-2 text-right">Haber</th>
                      <th className="w-12 px-3 py-2" />
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {fields.map((field, index) => (
                      <tr key={field.id}>
                        <td className="px-3 py-2">
                          <Controller
                            control={form.control}
                            name={`lineas.${index}.cuentaContableId`}
                            render={({ field: lineField }) => (
                              <SearchableSelect
                                aria-label={`Cuenta línea ${index + 1}`}
                                options={cuentas.map((cuenta) => ({
                                  value: String(cuenta.id),
                                  label: `${cuenta.codigo} — ${cuenta.nombre}`,
                                  keywords: cuenta.codigo,
                                }))}
                                value={
                                  lineField.value ? String(lineField.value) : ""
                                }
                                onValueChange={(val) =>
                                  lineField.onChange(val ? Number(val) : 0)
                                }
                                placeholder="Seleccionar cuenta..."
                                searchPlaceholder="Buscar por código o nombre..."
                              />
                            )}
                          />
                          {form.formState.errors.lineas?.[index]
                            ?.cuentaContableId?.message && (
                            <p className="mt-1 text-xs text-destructive">
                              {
                                form.formState.errors.lineas[index]
                                  .cuentaContableId.message
                              }
                            </p>
                          )}
                        </td>
                        <td className="px-3 py-2">
                          <Controller
                            control={form.control}
                            name={`lineas.${index}.debe`}
                            render={({ field: lineField }) => (
                              <DecimalInput
                                name={lineField.name}
                                ref={lineField.ref}
                                maxDecimals={2}
                                aria-label={`Debe línea ${index + 1}`}
                                className="text-right font-mono"
                                value={lineField.value}
                                onValueChange={(num) =>
                                  lineField.onChange(num ?? Number.NaN)
                                }
                                onBlur={lineField.onBlur}
                              />
                            )}
                          />
                          {form.formState.errors.lineas?.[index]?.debe
                            ?.message && (
                            <p className="mt-1 text-xs text-destructive">
                              {form.formState.errors.lineas[index].debe.message}
                            </p>
                          )}
                        </td>
                        <td className="px-3 py-2">
                          <Controller
                            control={form.control}
                            name={`lineas.${index}.haber`}
                            render={({ field: lineField }) => (
                              <DecimalInput
                                name={lineField.name}
                                ref={lineField.ref}
                                maxDecimals={2}
                                aria-label={`Haber línea ${index + 1}`}
                                className="text-right font-mono"
                                value={lineField.value}
                                onValueChange={(num) =>
                                  lineField.onChange(num ?? Number.NaN)
                                }
                                onBlur={lineField.onBlur}
                              />
                            )}
                          />
                        </td>
                        <td className="px-3 py-2 text-right">
                          <Button
                            type="button"
                            variant="ghost"
                            size="icon-sm"
                            aria-label="Quitar línea"
                            disabled={fields.length <= 2}
                            onClick={() => remove(index)}
                          >
                            <Trash2 />
                          </Button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                  <tfoot>
                    <tr className="border-t border-border bg-muted/30 font-mono text-sm font-semibold">
                      <td className="px-3 py-2">
                        <Badge variant={balanceado ? "success" : "warning"}>
                          {balanceado ? "Partida balanceada" : "Desbalanceado"}
                        </Badge>
                      </td>
                      <td className="px-3 py-2 text-right tabular-nums">
                        {formatCurrency(totalDebe)}
                      </td>
                      <td className="px-3 py-2 text-right tabular-nums">
                        {formatCurrency(totalHaber)}
                      </td>
                      <td />
                    </tr>
                  </tfoot>
                </table>
              </div>

              {form.formState.errors.lineas?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.lineas.message}
                </p>
              )}
              {form.formState.errors.lineas?.root?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.lineas.root.message}
                </p>
              )}
            </div>

            <div className="flex justify-end gap-2 border-t border-border pt-4">
              <Button type="submit" disabled={crearMutation.isPending}>
                {crearMutation.isPending
                  ? "Registrando..."
                  : "Registrar asiento"}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </section>
  );
};
