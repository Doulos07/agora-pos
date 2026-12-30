import { zodResolver } from "@hookform/resolvers/zod";
import { AlertTriangle, Plus, Trash2 } from "lucide-react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { validarCodigoBarrasEan } from "@/shared/utils/barcode";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useAgregarCodigoMutation,
  useCodigosProductoQuery,
  useEliminarCodigoMutation,
} from "../hooks/useCatalogo";
import {
  productoCodigoSchema,
  type ProductoCodigoFormValues,
} from "../schemas/catalogo.schema";
import type { ProductoResponse } from "../types/catalogo.types";

interface CodigosModalProps {
  producto: ProductoResponse | null;
  onClose: () => void;
  canManage: boolean;
}

export const CodigosModal = ({
  producto,
  onClose,
  canManage,
}: CodigosModalProps) => {
  const { data: codigos = [], isLoading } = useCodigosProductoQuery(
    producto?.id ?? null,
  );
  const agregarMutation = useAgregarCodigoMutation();
  const eliminarMutation = useEliminarCodigoMutation();

  const form = useForm<ProductoCodigoFormValues>({
    resolver: zodResolver(productoCodigoSchema),
    defaultValues: { codigo: "", unidadesPorBulto: 1, precioEspecial: "" },
  });
  const codigoActual = useWatch({ control: form.control, name: "codigo" }) ?? "";
  const validacionEan = validarCodigoBarrasEan(codigoActual);

  const onSubmit = (values: ProductoCodigoFormValues) => {
    if (!producto) return;
    agregarMutation.mutate(
      {
        id: producto.id,
        payload: {
          codigo: values.codigo,
          unidadesPorBulto: values.unidadesPorBulto,
          precioEspecial: values.precioEspecial
            ? Number(values.precioEspecial)
            : null,
        },
      },
      {
        onSuccess: () => {
          toast.success("Código agregado");
          form.reset({ codigo: "", unidadesPorBulto: 1, precioEspecial: "" });
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(productoCodigoSchema.shape),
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
      title="Códigos de barras y bultos"
      description={producto?.nombre}
      size="lg"
    >
      <div className="flex flex-col gap-4">
        <div className="overflow-x-auto rounded-lg border border-border">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-border bg-muted/50 text-xs text-muted-foreground uppercase">
                <th className="px-3 py-2">Código</th>
                <th className="px-3 py-2 text-right">Unid. / bulto</th>
                <th className="px-3 py-2 text-right">Precio especial</th>
                <th className="px-3 py-2 text-right">Precio presentación</th>
                {canManage && <th className="w-12 px-3 py-2" />}
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {isLoading ? (
                <tr>
                  <td colSpan={canManage ? 5 : 4} className="px-3 py-4 text-center text-muted-foreground">
                    Cargando códigos...
                  </td>
                </tr>
              ) : codigos.length === 0 ? (
                <tr>
                  <td colSpan={canManage ? 5 : 4} className="px-3 py-4 text-center text-muted-foreground">
                    No tiene códigos registrados.
                  </td>
                </tr>
              ) : (
                codigos.map((c) => (
                  <tr key={c.id}>
                    <td className="px-3 py-2 font-mono">{c.codigo}</td>
                    <td className="px-3 py-2 text-right font-mono">
                      {c.unidadesPorBulto}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {c.precioEspecial !== null
                        ? formatCurrency(c.precioEspecial)
                        : "—"}
                    </td>
                    <td className="px-3 py-2 text-right font-mono font-medium">
                      {formatCurrency(c.precioPresentacion)}
                    </td>
                    {canManage && (
                      <td className="px-3 py-2 text-right">
                        <Button
                          variant="ghost"
                          size="icon-xs"
                          aria-label={`Eliminar código ${c.codigo}`}
                          onClick={() => {
                            if (!producto) return;
                            eliminarMutation.mutate(
                              { id: producto.id, codigoId: c.id },
                              {
                                onSuccess: () => toast.success("Código eliminado"),
                                onError: (error) => toastApiError(error),
                              },
                            );
                          }}
                        >
                          <Trash2 />
                        </Button>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {canManage && (
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="flex flex-col gap-3 rounded-lg border border-border bg-muted/20 p-4"
          >
            <h3 className="text-sm font-semibold">Agregar código / bulto</h3>
            <SchemaFields
              schema={productoCodigoSchema}
              form={form}
              className="grid grid-cols-1 gap-3 md:grid-cols-3"
            />
            {validacionEan.advertencia && (
              <p
                role="status"
                className="flex items-start gap-2 rounded-md border border-amber-500/40 bg-amber-500/10 px-3 py-2 text-xs text-amber-800 dark:text-amber-200"
              >
                <AlertTriangle className="mt-0.5 size-3.5 shrink-0" />
                <span>
                  {validacionEan.advertencia} Si es un código interno o de
                  balanza, podés guardarlo igual.
                </span>
              </p>
            )}
            <div className="flex justify-end">
              <Button
                type="submit"
                size="sm"
                disabled={agregarMutation.isPending}
              >
                <Plus />
                Agregar código
              </Button>
            </div>
          </form>
        )}
      </div>
    </Modal>
  );
};
