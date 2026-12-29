import { zodResolver } from "@hookform/resolvers/zod";
import { useMemo } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import { useEditarProductoMutation } from "../hooks/useCatalogo";
import {
  editarProductoSchema,
  type EditarProductoFormValues,
} from "../schemas/catalogo.schema";
import type {
  CategoriaResponse,
  ProductoResponse,
  RubroResponse,
} from "../types/catalogo.types";
import { ProductoThumb } from "./ProductoThumb";

interface EditarProductoModalProps {
  producto: ProductoResponse | null;
  onClose: () => void;
  categorias: readonly CategoriaResponse[];
  rubros: readonly RubroResponse[];
}

export const EditarProductoModal = ({
  producto,
  onClose,
  categorias,
  rubros,
}: EditarProductoModalProps) => {
  const editarMutation = useEditarProductoMutation();
  const form = useForm<EditarProductoFormValues>({
    resolver: zodResolver(editarProductoSchema),
    values: producto
      ? {
          nombre: producto.nombre,
          sku: producto.sku ?? "",
          categoriaId: String(producto.categoriaId),
          rubroId: String(producto.rubroId),
          plu: producto.plu ? String(producto.plu) : "",
          unidadMedida: producto.unidadMedida,
          stockMinimo: producto.stockMinimo,
          imagenUrl: producto.imagenUrl ?? "",
          controlaStock: producto.controlaStock,
        }
      : undefined,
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

  const onSubmit = (values: EditarProductoFormValues) => {
    if (!producto) return;
    editarMutation.mutate(
      {
        id: producto.id,
        payload: {
          nombre: values.nombre,
          sku: values.sku || null,
          categoriaId: Number(values.categoriaId),
          rubroId: Number(values.rubroId),
          plu: values.plu ? Number(values.plu) : null,
          unidadMedida: values.unidadMedida,
          controlaStock: values.controlaStock,
          stockMinimo: values.stockMinimo,
          imagenUrl: values.imagenUrl || null,
        },
      },
      {
        onSuccess: () => {
          toast.success("Producto actualizado");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarProductoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar producto"
      description={producto?.nombre}
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="flex items-center gap-3 rounded-lg border border-border bg-muted/20 p-3">
          <ProductoThumb
            nombre={previewNombre || producto?.nombre || "Vista previa"}
            imagenUrl={previewImagenUrl}
            categoriaNombre={previewCategoria ?? producto?.categoriaNombre}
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
          schema={editarProductoSchema}
          form={form}
          dynamicOptions={dynamicOptions}
          className="grid grid-cols-1 gap-4 md:grid-cols-2"
        />
        <FormActions
          onCancel={onClose}
          submitLabel="Guardar cambios"
          loading={editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
