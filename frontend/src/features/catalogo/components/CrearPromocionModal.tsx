import { zodResolver } from "@hookform/resolvers/zod";
import { Plus, Trash2 } from "lucide-react";
import { useFieldArray, useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCategoriasQuery,
  useCrearPromocionMutation,
  useProductosQuery,
  useRubrosQuery,
} from "../hooks/useCatalogo";
import {
  crearPromocionSchema,
  TIPOS_PROMOCION,
  type CrearPromocionFormValues,
} from "../schemas/catalogo.schema";

interface CrearPromocionModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

const toIsoOrNull = (localValue: string): string | null => {
  if (!localValue) return null;
  const date = new Date(localValue);
  return Number.isNaN(date.getTime()) ? null : date.toISOString();
};

export const CrearPromocionModal = ({
  open,
  onOpenChange,
}: CrearPromocionModalProps) => {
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
      },
      {
        onSuccess: () => {
          toast.success("Promoción creada correctamente");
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
          <FormField
            htmlFor="promo-nombre"
            label="Nombre"
            error={form.formState.errors.nombre?.message}
          >
            <Input id="promo-nombre" {...form.register("nombre")} />
          </FormField>
          <FormField htmlFor="promo-tipo" label="Tipo">
            <Select id="promo-tipo" {...form.register("tipo")}>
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
              <Input
                id="promo-pct"
                type="number"
                step="0.01"
                {...form.register("porcentajeDescuento", { valueAsNumber: true })}
              />
            </FormField>
          )}

          {(tipo === "LLEVA_PAGA" || tipo === "PRECIO_CANTIDAD") && (
            <FormField
              htmlFor="promo-req"
              label="Cantidad requerida"
              error={form.formState.errors.cantidadRequerida?.message}
            >
              <Input
                id="promo-req"
                type="number"
                {...form.register("cantidadRequerida", { valueAsNumber: true })}
              />
            </FormField>
          )}

          {tipo === "LLEVA_PAGA" && (
            <FormField
              htmlFor="promo-paga"
              label="Cantidad paga"
              error={form.formState.errors.cantidadPaga?.message}
            >
              <Input
                id="promo-paga"
                type="number"
                {...form.register("cantidadPaga", { valueAsNumber: true })}
              />
            </FormField>
          )}

          {(tipo === "PRECIO_CANTIDAD" || tipo === "COMBO") && (
            <FormField
              htmlFor="promo-precio"
              label="Precio promocional"
              error={form.formState.errors.precioPromocional?.message}
            >
              <Input
                id="promo-precio"
                type="number"
                step="0.01"
                {...form.register("precioPromocional", { valueAsNumber: true })}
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

        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Crear promoción"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
