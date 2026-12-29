import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useHistorialPreciosQuery } from "../hooks/useCatalogo";
import type { ProductoResponse } from "../types/catalogo.types";

interface HistorialPreciosModalProps {
  producto: ProductoResponse | null;
  onClose: () => void;
}

export const HistorialPreciosModal = ({
  producto,
  onClose,
}: HistorialPreciosModalProps) => {
  const { data: historial = [], isLoading } = useHistorialPreciosQuery(
    producto?.id ?? null,
  );

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Historial de precios"
      description={producto?.nombre}
      size="lg"
    >
      <div className="overflow-x-auto rounded-lg border border-border">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
              <th className="px-3 py-2">Fecha</th>
              <th className="px-3 py-2">Usuario</th>
              <th className="px-3 py-2 text-right">Compra</th>
              <th className="px-3 py-2 text-right">Venta</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {isLoading ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Cargando historial...
                </td>
              </tr>
            ) : historial.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Sin cambios de precio registrados.
                </td>
              </tr>
            ) : (
              historial.map((h) => (
                <tr key={h.id}>
                  <td className="px-3 py-2 text-muted-foreground">
                    {formatDateTime(h.fecha)}
                  </td>
                  <td className="px-3 py-2">{h.usuarioNombre}</td>
                  <td className="px-3 py-2 text-right font-mono">
                    {formatCurrency(h.precioCompraAnterior)} →{" "}
                    <span className="font-semibold">
                      {formatCurrency(h.precioCompraNuevo)}
                    </span>
                  </td>
                  <td className="px-3 py-2 text-right font-mono">
                    {formatCurrency(h.precioVentaAnterior)} →{" "}
                    <span className="font-semibold">
                      {formatCurrency(h.precioVentaNuevo)}
                    </span>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </Modal>
  );
};
