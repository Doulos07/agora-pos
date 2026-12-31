import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Trash2 } from "lucide-react";
import { useEffect } from "react";
import { Controller, useFieldArray, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCategoriasQuery,
  useCrearPromocionMutation,
  useEditarPromocionMutation,
  useProductosQuery,
  useRubrosQuery,
} from "../hooks/useCatalogo";
import {
  crearPromocionSchema,
  TIPOS_PROMOCION,
  type CrearPromocionFormValues,
} from "../schemas/catalogo.schema";
import type { PromocionResponse } from "../types/catalogo.types";

interface CrearPromocionModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  promocion?: PromocionResponse | null;
}

const DEFAULT_VALUES: CrearPromocionFormValues = {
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
};

const toIsoOrNull = (localValue: string): string | null => {
  if (!localValue) return null;
  const date = new Date(localValue);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
};

const toDateTimeLocal = (iso: string | null): string => {
  if (!iso) return "";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  const offsetMs = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offsetMs).toISOString().slice(0, 16);
};

const toFormValues = (
  promo: PromocionResponse,
): CrearPromocionFormValues => ({
  nombre: promo.nombre,
  tipo: promo.tipo,
  porcentajeDescuento: promo.porcentajeDescuento,
  cantidadRequerida: promo.cantidadRequerida,
  cantidadPaga: promo.cantidadPaga,
  precioPromocional: promo.precioPromocional,
  alcance: promo.categoriaId
    ? "CATEGORIA"
    : promo.rubroId
      ? "RUBRO"
      : "PRODUCTOS",
  categoriaId: promo.categoriaId ? String(promo.categoriaId) : "",
  rubroId: promo.rubroId ? String(promo.rubroId) : "",
  fechaInicio: toDateTimeLocal(promo.fechaInicio),
  fechaFin: toDateTimeLocal(promo.fechaFin),
  productos:
    promo.productos.length > 0
      ? promo.productos.map((p) => ({
          productoId: p.productoId,
          cantidadRequerida: p.cantidadRequerida,
        }))
      : [{ productoId: 0, cantidadRequerida: 1 }],
});

export const CrearPromocionModal = ({
  open,
  onOpenChange,
  promocion = null,
}: CrearPromocionModalProps) => {
  const isEditing = Boolean(promocion);
  const crearMutation = useCrearPromocionMutation();
  const editarMutation = useEditarPromocionMutation();
  const { data: categorias = [] } = useCategoriasQuery(true);
  const { data: rubros = [] } = useRubrosQuery(true);
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });

  const form = useForm<CrearPromocionFormValues>({
    resolver: zodResolver(crearPromocionSchema),
    defaultValues: DEFAULT_VALUES,
  });

  useEffect(() => {
    if (!open) return;
    form.reset(promocion ? toFormValues(promocion) : DEFAULT_VALUES);
  }, [open, promocion, form]);

  const { fields, append, remove } = useFieldArray({
    control: form.control,
    name: "productos",
  });

  const tipo = useWatch({ control: form.control, name: "tipo" });
  const alcance = useWatch({ control: form.control, name: "alcance" });
  const saving = crearMutation.isPending || editarMutation.isPending;

  const onSubmit = (values: CrearPromocionFormValues) => {
    const isCombo = values.tipo === "COMBO";
    const useProductos = isCombo || values.alcance === "PRODUCTOS";
    const payload = {
      nombre: values.nombre,
      tipo: values.tipo,
      porcentajeDescuento:
        values.tipo === "PORCENTAJE" ? values.porcentajeDescuento : null,
      cantidadRequerida:
        values.tipo === "LLEVA_PAGA" || values.tipo === "PRECIO_CANTIDAD"
          ? values.cantidadRequerida
          : null,
      cantidadPaga: values.tipo === "LLEVA_PAGA" ? values.cantidadPaga : null,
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
    };

    if (promocion) {
      editarMutation.mutate(
        { id: promocion.id, payload },
        {
          onSuccess: () => {
            toast.success("Promoción actualizada correctamente");
            onOpenChange(false);
          },
          onError: (error) => handleFormApiError(error, form),
        },
      );
      return;
    }

    crearMutation.mutate(payload, {
      onSuccess: () => {
        toast.success("Promoción creada correctamente");
        form.reset(DEFAULT_VALUES);
        onOpenChange(false);
      },
      onError: (error) => handleFormApiError(error, form),
    });
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar promoción" : "Nueva promoción"}
      description={
        isEditing
          ? "Las ventas anteriores conservan el nombre y monto aplicados al momento de vender."
          : "Configurá el tipo, vigencia y productos o grupo alcanzado."
      }
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <FormField
            htmlFor="promo-nombre"
            label="Nombre"
            error={form.formState.errors.nombre?.message}
          >
            <Input id="promo-nombre" {...form.register("nombre")} />
          </FormField>
          <FormField
            htmlFor="promo-tipo"
            label="Tipo"
            description={
              isEditing ? "El tipo no se puede cambiar al editar." : undefined
            }
          >
            <Select
              id="promo-tipo"
              disabled={isEditing}
              {...form.register("tipo")}
            >
              {TIPOS_PROMOCION.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </Select>
          </FormField>

          {tipo === "PORCENTAJE" && (
            <FormField
              htmlFor="promo-pct"
              label="Porcentaje descuento (%)"
              error={form.formState.errors.porcentajeDescuento?.message}
            >
              <Controller
                control={form.control}
                name="porcentajeDescuento"
                render={({ field }) => (
                  <DecimalInput
                    id="promo-pct"
                    name={field.name}
                    ref={field.ref}
                    maxDecimals={2}
                    value={field.value ?? ""}
                    onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                    onBlur={field.onBlur}
                  />
                )}
              />
            </FormField>
          )}

          {(tipo === "LLEVA_PAGA" || tipo === "PRECIO_CANTIDAD") && (
            <FormField
              htmlFor="promo-req"
              label="Cantidad requerida"
              error={form.formState.errors.cantidadRequerida?.message}
            >
              <Controller
                control={form.control}
                name="cantidadRequerida"
                render={({ field }) => (
                  <DecimalInput
                    id="promo-req"
                    name={field.name}
                    ref={field.ref}
                    maxDecimals={3}
                    value={field.value ?? ""}
                    onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                    onBlur={field.onBlur}
                  />
                )}
              />
            </FormField>
          )}

          {tipo === "LLEVA_PAGA" && (
            <FormField
              htmlFor="promo-paga"
              label="Cantidad paga"
              error={form.formState.errors.cantidadPaga?.message}
            >
              <Controller
                control={form.control}
                name="cantidadPaga"
                render={({ field }) => (
                  <DecimalInput
                    id="promo-paga"
                    name={field.name}
                    ref={field.ref}
                    maxDecimals={3}
                    value={field.value ?? ""}
                    onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                    onBlur={field.onBlur}
                  />
                )}
              />
            </FormField>
          )}

          {(tipo === "PRECIO_CANTIDAD" || tipo === "COMBO") && (
            <FormField
              htmlFor="promo-precio"
              label="Precio promocional"
              error={form.formState.errors.precioPromocional?.message}
            >
              <Controller
                control={form.control}
                name="precioPromocional"
                render={({ field }) => (
                  <DecimalInput
                    id="promo-precio"
                    name={field.name}
                    ref={field.ref}
                    maxDecimals={2}
                    value={field.value ?? ""}
                    onValueChange={(num) => field.onChange(num ?? Number.NaN)}
                    onBlur={field.onBlur}
                  />
                )}
              />
            </FormField>
          )}

          <FormField htmlFor="promo-inicio" label="Fecha inicio (opcional)">
            <Input
              id="promo-inicio"
              type="datetime-local"
              {...form.register("fechaInicio")}
            />
          </FormField>
          <FormField htmlFor="promo-fin" label="Fecha fin (opcional)">
            <Input
              id="promo-fin"
              type="datetime-local"
              {...form.register("fechaFin")}
            />
          </FormField>
        </div>

        {tipo !== "COMBO" && (
          <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
            <FormField htmlFor="promo-alcance" label="Aplica a">
              <Select id="promo-alcance" {...form.register("alcance")}>
                <option value="PRODUCTOS">Productos específicos</option>
                <option value="CATEGORIA">Categoría completa</option>
                <option value="RUBRO">Rubro completo</option>
              </Select>
            </FormField>
            {alcance === "CATEGORIA" && (
              <FormField
                htmlFor="promo-cat"
                label="Categoría"
                error={form.formState.errors.categoriaId?.message}
              >
                <Select id="promo-cat" {...form.register("categoriaId")}>
                  <option value="">Seleccionar...</option>
                  {categorias.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.nombre}
                    </option>
                  ))}
                </Select>
              </FormField>
            )}
            {alcance === "RUBRO" && (
              <FormField
                htmlFor="promo-rubro"
                label="Rubro"
                error={form.formState.errors.rubroId?.message}
              >
                <Select id="promo-rubro" {...form.register("rubroId")}>
                  <option value="">Seleccionar...</option>
                  {rubros.map((r) => (
                    <option key={r.id} value={r.id}>
                      {r.nombre}
                    </option>
                  ))}
                </Select>
              </FormField>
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
                <div className="min-w-0 flex-1">
                  <Controller
                    control={form.control}
                    name={`productos.${index}.productoId`}
                    render={({ field: prodField }) => (
                      <SearchableSelect
                        aria-label={`Producto ${index + 1}`}
                        options={productos.map((p) => ({
                          value: String(p.id),
                          label: p.nombre,
                          description: formatCurrency(p.precioVenta),
                          keywords: `${p.sku ?? ""} ${p.plu ?? ""}`,
                        }))}
                        value={prodField.value ? String(prodField.value) : ""}
                        onValueChange={(val) =>
                          prodField.onChange(val ? Number(val) : 0)
                        }
                        placeholder="Seleccionar producto..."
                        searchPlaceholder="Buscar por nombre, SKU o PLU..."
                      />
                    )}
                  />
                </div>
                <Controller
                  control={form.control}
                  name={`productos.${index}.cantidadRequerida`}
                  render={({ field: prodField }) => (
                    <DecimalInput
                      name={prodField.name}
                      ref={prodField.ref}
                      maxDecimals={3}
                      aria-label="Cantidad"
                      className="w-24"
                      value={prodField.value}
                      onValueChange={(num) =>
                        prodField.onChange(num ?? Number.NaN)
                      }
                      onBlur={prodField.onBlur}
                    />
                  )}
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

        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear promoción"}
          loadingLabel={isEditing ? "Guardando..." : "Creando..."}
          loading={saving}
        />
      </form>
    </Modal>
  );
};
