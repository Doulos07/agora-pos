import { usePermission } from "@/features/auth";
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
  const canSeeCost = usePermission({
    anyPermission: ["productos:gestionar", "compras:gestionar"],
  });
  const { data: historial = [], isLoading } = useHistorialPreciosQuery(
    producto?.id ?? null,
  );
  const colSpan = canSeeCost ? 4 : 3;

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
              {canSeeCost && <th className="px-3 py-2 text-right">Compra</th>}
              <th className="px-3 py-2 text-right">Venta</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {isLoading ? (
              <tr>
                <td colSpan={colSpan} className="px-3 py-4 text-center text-muted-foreground">
                  Cargando historial...
                </td>
              </tr>
            ) : historial.length === 0 ? (
              <tr>
                <td colSpan={colSpan} className="px-3 py-4 text-center text-muted-foreground">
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
                  {canSeeCost && (
                    <td className="px-3 py-2 text-right font-mono">
                      {h.precioCompraAnterior !== null &&
                      h.precioCompraNuevo !== null ? (
                        <>
                          {formatCurrency(h.precioCompraAnterior)} →{" "}
                          <span className="font-semibold">
                            {formatCurrency(h.precioCompraNuevo)}
                          </span>
                        </>
                      ) : (
                        "—"
                      )}
                    </td>
                  )}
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
