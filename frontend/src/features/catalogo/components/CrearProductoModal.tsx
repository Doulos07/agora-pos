import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useCrearProductoMutation } from "../hooks/useCatalogo";
import {
  crearProductoSchema,
  type CrearProductoFormValues,
} from "../schemas/catalogo.schema";
import type { CategoriaResponse, RubroResponse } from "../types/catalogo.types";
import { ProductoThumb } from "./ProductoThumb";

interface CrearProductoModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  categorias: readonly CategoriaResponse[];
  rubros: readonly RubroResponse[];
}

export const CrearProductoModal = ({
  open,
  onOpenChange,
  categorias,
  rubros,
}: CrearProductoModalProps) => {
  const crearMutation = useCrearProductoMutation();
  const form = useForm<CrearProductoFormValues>({
    resolver: zodResolver(crearProductoSchema),
    defaultValues: {
      nombre: "",
      sku: "",
      categoriaId: "",
      rubroId: "",
      plu: "",
      unidadMedida: "UNIDAD",
      precioCompra: 0,
      precioVenta: 0,
      stockMinimo: 0,
      imagenUrl: "",
      controlaStock: true,
    },
  });

  const [previewNombre, previewImagenUrl, previewCategoriaId] = useWatch({
    control: form.control,
    name: ["nombre", "imagenUrl", "categoriaId"],
  });
  const previewCategoria = categorias.find(
    (c) => String(c.id) === previewCategoriaId,
  )?.nombre;

  const dynamicOptions = useMemo(
    () => ({
      categoriaId: categorias.map((c) => ({ label: c.nombre, value: String(c.id) })),
      rubroId: rubros.map((r) => ({ label: r.nombre, value: String(r.id) })),
    }),
    [categorias, rubros],
  );

  const onSubmit = (values: CrearProductoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        sku: values.sku || null,
        categoriaId: Number(values.categoriaId),
        rubroId: Number(values.rubroId),
        plu: values.plu ? Number(values.plu) : null,
        unidadMedida: values.unidadMedida,
        precioCompra: values.precioCompra,
        precioVenta: values.precioVenta,
        controlaStock: values.controlaStock,
        stockMinimo: values.stockMinimo,
        imagenUrl: values.imagenUrl || null,
      },
      {
        onSuccess: () => {
          toast.success("Producto creado correctamente");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(crearProductoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal open={open} onOpenChange={onOpenChange} title="Nuevo producto" size="lg">
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="flex items-center gap-3 rounded-lg border border-border bg-muted/20 p-3">
          <ProductoThumb
            nombre={previewNombre || "Vista previa"}
            imagenUrl={previewImagenUrl}
            categoriaNombre={previewCategoria}
            size="lg"
          />
          <div className="text-xs text-muted-foreground">
            <p className="font-medium text-foreground">Vista previa</p>
            <p>
              Si no indicás imagen o falla la carga, se muestra el ícono de la
              categoría.
            </p>
          </div>
        </div>
        <SchemaFields
          schema={crearProductoSchema}
          form={form}
          dynamicOptions={dynamicOptions}
          className="grid grid-cols-1 gap-4 md:grid-cols-2"
        />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Crear producto"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
