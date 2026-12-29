import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Power, PowerOff, Trash2 } from "lucide-react";
import { useState } from "react";
import { useFieldArray, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { Can } from "@/features/auth";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useCategoriasQuery,
  useCrearPromocionMutation,
  useProductosQuery,
  usePromocionesQuery,
  useRubrosQuery,
  useTogglePromocionMutation,
} from "../hooks/useCatalogo";
import {
  crearPromocionSchema,
  TIPOS_PROMOCION,
  type CrearPromocionFormValues,
} from "../schemas/catalogo.schema";
import type { PromocionResponse } from "../types/catalogo.types";

const resumenRegla = (promo: PromocionResponse): string => {
  switch (promo.tipo) {
    case "PORCENTAJE":
      return `${promo.porcentajeDescuento ?? 0}% OFF`;
    case "LLEVA_PAGA":
      return `Lleva ${promo.cantidadRequerida ?? 0} paga ${promo.cantidadPaga ?? 0}`;
    case "PRECIO_CANTIDAD":
      return `${promo.cantidadRequerida ?? 0} x ${formatCurrency(promo.precioPromocional ?? 0)}`;
    case "COMBO":
      return `Combo ${formatCurrency(promo.precioPromocional ?? 0)}`;
  }
};

const CrearPromocionModal = ({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) => {
  const crearMutation = useCrearPromocionMutation();
  const { data: categorias = [] } = useCategoriasQuery(true);
  const { data: rubros = [] } = useRubrosQuery(true);
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });

  const form = useForm<CrearPromocionFormValues>({
    resolver: zodResolver(crearPromocionSchema),
    defaultValues: {
      nombre: "",
      tipo: "PORCENTAJE",
      porcentajeDescuento: 10,
      cantidadRequerida: null,
      cantidadPaga: null,
      precioPromocional: null,
      alcance: "PRODUCTOS",
      categoriaId: "",
      rubroId: "",
      fechaInicio: "",
      fechaFin: "",
      productos: [{ productoId: 0, cantidadRequerida: 1 }],
    },
  });

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "productos",
  });

  const tipo = useWatch({ control: form.control, name: "tipo" });
  const alcance = useWatch({ control: form.control, name: "alcance" });

  const toIsoOrNull = (localValue: string): string | null => {
    if (!localValue) return null;
    const date = new Date(localValue);
    return Number.isNaN(date.getTime()) ? null : date.toISOString();
  };

  const onSubmit = (values: CrearPromocionFormValues) => {
    const isCombo = values.tipo === "COMBO";
    const useProductos = isCombo || values.alcance === "PRODUCTOS";

    crearMutation.mutate(
      {
        nombre: values.nombre,
        tipo: values.tipo,
        porcentajeDescuento:
          values.tipo === "PORCENTAJE" ? values.porcentajeDescuento : null,
        cantidadRequerida:
          values.tipo === "LLEVA_PAGA" || values.tipo === "PRECIO_CANTIDAD"
            ? values.cantidadRequerida
            : null,
        cantidadPaga:
          values.tipo === "LLEVA_PAGA" ? values.cantidadPaga : null,
        precioPromocional:
          values.tipo === "PRECIO_CANTIDAD" || values.tipo === "COMBO"
            ? values.precioPromocional
            : null,
        categoriaId:
          !isCombo && values.alcance === "CATEGORIA"
            ? Number(values.categoriaId)
            : null,
        rubroId:
          !isCombo && values.alcance === "RUBRO" ? Number(values.rubroId) : null,
        fechaInicio: toIsoOrNull(values.fechaInicio),
        fechaFin: toIsoOrNull(values.fechaFin),
        productos: useProductos ? values.productos : [],
      },
      {
        onSuccess: () => {
          toast.success("Promoción creada correctamente");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form);
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Nueva promoción"
      description="Las promociones no se editan: podés crear una nueva, activar o desactivar."
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div className="flex flex-col gap-1">
            <Label htmlFor="promo-nombre">Nombre</Label>
            <Input id="promo-nombre" {...form.register("nombre")} />
            {form.formState.errors.nombre?.message && (
              <p className="text-xs text-destructive">
                {form.formState.errors.nombre.message}
              </p>
            )}
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="promo-tipo">Tipo</Label>
            <Select id="promo-tipo" {...form.register("tipo")}>
              {TIPOS_PROMOCION.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </Select>
          </div>

          {tipo === "PORCENTAJE" && (
            <div className="flex flex-col gap-1">
              <Label htmlFor="promo-pct">Porcentaje descuento (%)</Label>
              <Input
                id="promo-pct"
                type="number"
                step="0.01"
                {...form.register("porcentajeDescuento", {
                  valueAsNumber: true,
                })}
              />
              {form.formState.errors.porcentajeDescuento?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.porcentajeDescuento.message}
                </p>
              )}
            </div>
          )}

          {(tipo === "LLEVA_PAGA" || tipo === "PRECIO_CANTIDAD") && (
            <div className="flex flex-col gap-1">
              <Label htmlFor="promo-req">Cantidad requerida</Label>
              <Input
                id="promo-req"
                type="number"
                {...form.register("cantidadRequerida", {
                  valueAsNumber: true,
                })}
              />
              {form.formState.errors.cantidadRequerida?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.cantidadRequerida.message}
                </p>
              )}
            </div>
          )}

          {tipo === "LLEVA_PAGA" && (
            <div className="flex flex-col gap-1">
              <Label htmlFor="promo-paga">Cantidad paga</Label>
              <Input
                id="promo-paga"
                type="number"
                {...form.register("cantidadPaga", { valueAsNumber: true })}
              />
              {form.formState.errors.cantidadPaga?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.cantidadPaga.message}
                </p>
              )}
            </div>
          )}

          {(tipo === "PRECIO_CANTIDAD" || tipo === "COMBO") && (
            <div className="flex flex-col gap-1">
              <Label htmlFor="promo-precio">Precio promocional</Label>
              <Input
                id="promo-precio"
                type="number"
                step="0.01"
                {...form.register("precioPromocional", {
                  valueAsNumber: true,
                })}
              />
              {form.formState.errors.precioPromocional?.message && (
                <p className="text-xs text-destructive">
                  {form.formState.errors.precioPromocional.message}
                </p>
              )}
            </div>
          )}

          <div className="flex flex-col gap-1">
            <Label htmlFor="promo-inicio">Fecha inicio (opcional)</Label>
            <Input
              id="promo-inicio"
              type="datetime-local"
              {...form.register("fechaInicio")}
            />
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="promo-fin">Fecha fin (opcional)</Label>
            <Input
              id="promo-fin"
              type="datetime-local"
              {...form.register("fechaFin")}
            />
          </div>
        </div>

        {tipo !== "COMBO" && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            <div className="flex flex-col gap-1">
              <Label htmlFor="promo-alcance">Aplica a</Label>
              <Select id="promo-alcance" {...form.register("alcance")}>
                <option value="PRODUCTOS">Productos específicos</option>
                <option value="CATEGORIA">Categoría completa</option>
                <option value="RUBRO">Rubro completo</option>
              </Select>
            </div>
            {alcance === "CATEGORIA" && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="promo-cat">Categoría</Label>
                <Select id="promo-cat" {...form.register("categoriaId")}>
                  <option value="">Seleccionar...</option>
                  {categorias.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.nombre}
                    </option>
                  ))}
                </Select>
                {form.formState.errors.categoriaId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.categoriaId.message}
                  </p>
                )}
              </div>
            )}
            {alcance === "RUBRO" && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="promo-rubro">Rubro</Label>
                <Select id="promo-rubro" {...form.register("rubroId")}>
                  <option value="">Seleccionar...</option>
                  {rubros.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.nombre}
                    </option>
                  ))}
                </Select>
                {form.formState.errors.rubroId?.message && (
                  <p className="text-xs text-destructive">
                    {form.formState.errors.rubroId.message}
                  </p>
                )}
              </div>
            )}
          </div>
        )}

        {(tipo === "COMBO" || alcance === "PRODUCTOS") && (
          <div className="flex flex-col gap-2 rounded-lg border border-border p-3">
            <div className="flex items-center justify-between">
              <span className="text-sm font-medium">Productos incluidos</span>
              <Button
                type="button"
                variant="outline"
                size="xs"
                onClick={() => append({ productoId: 0, cantidadRequerida: 1 })}
              >
                <Plus />
                Agregar producto
              </Button>
            </div>
            {fields.map((field, index) => (
              <div key={field.id} className="flex items-center gap-2">
                <Select
                  {...form.register(`productos.${index}.productoId`, {
                    valueAsNumber: true,
                  })}
                  className="flex-1"
                >
                  <option value={0}>Seleccionar producto...</option>
                  {productos.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.nombre} ({formatCurrency(p.precioVenta)})
                    </option>
                  ))}
                </Select>
                <Input
                  type="number"
                  step="0.001"
                  min="0.001"
                  aria-label="Cantidad"
                  className="w-24"
                  {...form.register(`productos.${index}.cantidadRequerida`, {
                    valueAsNumber: true,
                  })}
                />
                <Button
                  type="button"
                  variant="ghost"
                  size="icon-sm"
                  aria-label="Quitar producto"
                  disabled={fields.length <= 1}
                  onClick={() => remove(index)}
                >
                  <Trash2 />
                </Button>
              </div>
            ))}
            {form.formState.errors.productos?.message && (
              <p className="text-xs text-destructive">
                {form.formState.errors.productos.message}
              </p>
            )}
          </div>
        )}

        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={crearMutation.isPending}>
            {crearMutation.isPending ? "Creando..." : "Crear promoción"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const PromocionesPage = () => {
  const [soloVigentes, setSoloVigentes] = useState(false);
  const [crearOpen, setCrearOpen] = useState(false);
  const { data: promociones = [], isLoading } =
    usePromocionesQuery(soloVigentes);
  const toggleMutation = useTogglePromocionMutation();

  const columns: readonly ColumnDef<PromocionResponse>[] = [
    {
      key: "nombre",
      header: "Promoción",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.categoriaNombre
              ? `Categoría: ${row.categoriaNombre}`
              : row.rubroNombre
                ? `Rubro: ${row.rubroNombre}`
                : `${row.productos.length} producto(s)`}
          </span>
        </div>
      ),
    },
    {
      key: "tipo",
      header: "Tipo / Regla",
      cell: (row) => (
        <div className="flex flex-col gap-0.5">
          <Badge variant="outline" className="self-start">
            {row.tipo}
          </Badge>
          <span className="text-xs text-muted-foreground">
            {resumenRegla(row)}
          </span>
        </div>
      ),
    },
    {
      key: "vigencia",
      header: "Vigencia",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {row.fechaInicio ? formatDateTime(row.fechaInicio) : "Sin inicio"} —{" "}
          {row.fechaFin ? formatDateTime(row.fechaFin) : "Sin fin"}
        </span>
      ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activa" : "Inactiva"}
        </Badge>
      ),
    },
    {
      key: "acciones",
      header: "Estado",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Can permission="productos:gestionar">
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={
              row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`
            }
            onClick={() => {
              toggleMutation.mutate(
                { id: row.id, activar: !row.activo },
                {
                  onSuccess: () =>
                    toast.success(
                      row.activo ? "Promoción desactivada" : "Promoción activada",
                    ),
                  onError: (error) => toastApiError(error),
                },
              );
            }}
          >
            {row.activo ? <PowerOff /> : <Power />}
          </Button>
        </Can>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Promociones"
        description="Reglas de descuento y combos evaluadas por el backend (RN-PRO-01 a RN-PRO-05)."
        actions={
          <>
            <label className="flex cursor-pointer items-center gap-2 text-sm text-muted-foreground">
              <input
                type="checkbox"
                checked={soloVigentes}
                onChange={(event) => setSoloVigentes(event.target.checked)}
                className="size-4 accent-primary"
              />
              Solo vigentes
            </label>
            <Can permission="productos:gestionar">
              <Button onClick={() => setCrearOpen(true)}>
                <Plus />
                Nueva promoción
              </Button>
            </Can>
          </>
        }
      />

      <DataTable
        data={promociones}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay promociones registradas."
      />

      <CrearPromocionModal open={crearOpen} onOpenChange={setCrearOpen} />
    </section>
  );
};
