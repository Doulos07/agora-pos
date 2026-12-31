import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Trash2 } from "lucide-react";
import { Controller, useFieldArray, useForm, useWatch } from "react-hook-form";
import { Link, useNavigate } from "react-router";
import { toast } from "sonner";
import { useProductosQuery } from "@/features/catalogo";
import { useProveedoresQuery } from "@/features/proveedores";
import { handleFormApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { PageHeader } from "@/shared/components/PageHeader";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent } from "@/shared/components/ui/card";
import { Input, Label } from "@/shared/components/ui/input";
import {
  useIdempotencyKey,
  useRotateKeyOnValuesChange,
} from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import { useCrearCompraMutation } from "../hooks/useCompras";
import {
  crearCompraSchema,
  type CrearCompraFormValues,
} from "../schemas/compras.schema";

export const NuevaCompraPage = () => {
  const navigate = useNavigate();
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: proveedores = [] } = useProveedoresQuery({ soloActivos: true });
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const crearMutation = useCrearCompraMutation();

  const form = useForm<CrearCompraFormValues>({
    resolver: zodResolver(crearCompraSchema),
    defaultValues: {
      proveedorId: "",
      nroComprobante: "",
      items: [
        { productoId: 0, cantidadBultos: 1, unidadesPorBulto: 1, costoUnitario: 0 },
      ],
    },
  });

  const watchedValues = useWatch({ control: form.control });
  useRotateKeyOnValuesChange(watchedValues, rotateKey);

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "items",
  });

  const watchedItems = useWatch({ control: form.control, name: "items" });
  const totalEstimado = watchedItems.reduce((sum, item) => {
    const qty = Number.isFinite(item.cantidadBultos) ? item.cantidadBultos : 0;
    const upb = Number.isFinite(item.unidadesPorBulto)
      ? item.unidadesPorBulto
      : 0;
    const cost = Number.isFinite(item.costoUnitario) ? item.costoUnitario : 0;
    return sum + qty * upb * cost;
  }, 0);

  const onSubmit = (values: CrearCompraFormValues) => {
    crearMutation.mutate(
      {
        idempotencyKey,
        proveedorId: Number(values.proveedorId),
        nroComprobante: values.nroComprobante || null,
        items: values.items,
      },
      {
        onSuccess: (compra) => {
          toast.success(`Compra #${compra.id} registrada correctamente`);
          rotateKey();
          navigate("/admin/compras");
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
        title="Nueva compra"
        description="Carga de mercadería por bulto con actualización de costo y stock."
        actions={
          <Button render={<Link to="/admin/compras" />} nativeButton={false} variant="outline">
            Volver a compras
          </Button>
        }
      />

      <Card>
        <CardContent className="pt-5">
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="flex flex-col gap-5"
          >
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div className="flex flex-col gap-1">
                <Label htmlFor="compra-prov">Proveedor</Label>
                <Controller
                  control={form.control}
                  name="proveedorId"
                  render={({ field }) => (
                    <SearchableSelect
                      id="compra-prov"
                      options={proveedores.map((p) => ({
                        value: String(p.id),
                        label: p.razonSocial,
                        description: p.cuit
                          ? `CUIT ${p.cuit}`
                          : (p.nombreFantasia ?? undefined),
                        keywords: `${p.nombreFantasia ?? ""} ${p.cuit ?? ""}`,
                      }))}
                      value={field.value}
                      onValueChange={field.onChange}
                      placeholder="Seleccionar proveedor..."
                      searchPlaceholder="Buscar por nombre o CUIT..."
                    />
                  )}
                />
                {form.formState.errors.proveedorId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.proveedorId.message}
                  </p>
                )}
              </div>

              <div className="flex flex-col gap-1">
                <Label htmlFor="compra-comp">
                  Nro. comprobante (opcional)
                </Label>
                <Input
                  id="compra-comp"
                  placeholder="Ej. FC-A-0001-00001234"
                  {...form.register("nroComprobante")}
                />
              </div>
            </div>

            <div className="flex flex-col gap-3">
              <div className="flex items-center justify-between">
                <span className="text-sm font-medium">Ítems por bulto</span>
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  onClick={() =>
                    append({
                      productoId: 0,
                      cantidadBultos: 1,
                      unidadesPorBulto: 1,
                      costoUnitario: 0,
                    })
                  }
                >
                  <Plus />
                  Agregar ítem
                </Button>
              </div>

              <div className="overflow-x-auto rounded-lg border border-border">
                <table className="w-full text-left text-sm">
                  <thead>
                    <tr className="border-b border-border bg-muted/50 text-xs text-muted-foreground uppercase">
                      <th className="px-3 py-2">Producto</th>
                      <th className="w-28 px-3 py-2 text-right">Bultos</th>
                      <th className="w-28 px-3 py-2 text-right">Unid./bulto</th>
                      <th className="w-32 px-3 py-2 text-right">Costo unid.</th>
                      <th className="w-32 px-3 py-2 text-right">Subtotal</th>
                      <th className="w-12 px-3 py-2" />
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {fields.map((field, index) => {
                      const row = watchedItems[index];
                      const subtotal =
                        row &&
                        Number.isFinite(row.cantidadBultos) &&
                        Number.isFinite(row.unidadesPorBulto) &&
                        Number.isFinite(row.costoUnitario)
                          ? row.cantidadBultos *
                            row.unidadesPorBulto *
                            row.costoUnitario
                          : 0;

                      return (
                        <tr key={field.id}>
                          <td className="px-3 py-2">
                            <Controller
                              control={form.control}
                              name={`items.${index}.productoId`}
                              render={({ field: itemField }) => (
                                <SearchableSelect
                                  aria-label={`Producto ítem ${index + 1}`}
                                  options={productos.map((p) => ({
                                    value: String(p.id),
                                    label: p.nombre,
                                    description: p.sku ?? undefined,
                                    keywords: `${p.sku ?? ""} ${p.plu ?? ""}`,
                                  }))}
                                  value={
                                    itemField.value ? String(itemField.value) : ""
                                  }
                                  onValueChange={(val) => {
                                    const id = val ? Number(val) : 0;
                                    itemField.onChange(id);
                                    const prod = productos.find(
                                      (p) => p.id === id,
                                    );
                                    if (prod) {
                                      form.setValue(
                                        `items.${index}.costoUnitario`,
                                        prod.precioCompra ?? 0,
                                      );
                                    }
                                  }}
                                  placeholder="Seleccionar..."
                                  searchPlaceholder="Buscar por nombre, SKU o PLU..."
                                />
                              )}
                            />
                          </td>
                          <td className="px-3 py-2">
                            <Controller
                              control={form.control}
                              name={`items.${index}.cantidadBultos`}
                              render={({ field: itemField }) => (
                                <DecimalInput
                                  name={itemField.name}
                                  ref={itemField.ref}
                                  maxDecimals={3}
                                  aria-label={`Cantidad bultos ítem ${index + 1}`}
                                  className="text-right font-mono"
                                  value={itemField.value}
                                  onValueChange={(num) =>
                                    itemField.onChange(num ?? Number.NaN)
                                  }
                                  onBlur={itemField.onBlur}
                                />
                              )}
                            />
                          </td>
                          <td className="px-3 py-2">
                            <Controller
                              control={form.control}
                              name={`items.${index}.unidadesPorBulto`}
                              render={({ field: itemField }) => (
                                <DecimalInput
                                  name={itemField.name}
                                  ref={itemField.ref}
                                  maxDecimals={0}
                                  aria-label={`Unidades por bulto ítem ${index + 1}`}
                                  className="text-right font-mono"
                                  value={itemField.value}
                                  onValueChange={(num) =>
                                    itemField.onChange(num ?? Number.NaN)
                                  }
                                  onBlur={itemField.onBlur}
                                />
                              )}
                            />
                          </td>
                          <td className="px-3 py-2">
                            <Controller
                              control={form.control}
                              name={`items.${index}.costoUnitario`}
                              render={({ field: itemField }) => (
                                <DecimalInput
                                  name={itemField.name}
                                  ref={itemField.ref}
                                  maxDecimals={4}
                                  aria-label={`Costo unitario ítem ${index + 1}`}
                                  className="text-right font-mono"
                                  value={itemField.value}
                                  onValueChange={(num) =>
                                    itemField.onChange(num ?? Number.NaN)
                                  }
                                  onBlur={itemField.onBlur}
                                />
                              )}
                            />
                          </td>
                          <td className="px-3 py-2 text-right font-mono tabular-nums">
                            {formatCurrency(subtotal)}
                          </td>
                          <td className="px-3 py-2 text-right">
                            <Button
                              type="button"
                              variant="ghost"
                              size="icon-sm"
                              aria-label="Quitar ítem"
                              disabled={fields.length <= 1}
                              onClick={() => remove(index)}
                            >
                              <Trash2 />
                            </Button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                  <tfoot>
                    <tr className="border-t border-border bg-muted/30 font-mono text-sm font-semibold">
                      <td colSpan={4} className="px-3 py-2 text-right">
                        Total compra
                      </td>
                      <td className="px-3 py-2 text-right tabular-nums">
                        {formatCurrency(totalEstimado)}
                      </td>
                      <td />
                    </tr>
                  </tfoot>
                </table>
              </div>
              {form.formState.errors.items?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.items.message}
                </p>
              )}
            </div>

            <div className="flex justify-end border-t border-border pt-4">
              <Button type="submit" disabled={crearMutation.isPending}>
                {crearMutation.isPending
                  ? "Registrando..."
                  : "Confirmar compra"}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </section>
  );
};
