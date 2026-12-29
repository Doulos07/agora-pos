import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useCompraQuery, usePagosCompraQuery } from "../hooks/useCompras";
import type { EstadoPago } from "../types/compras.types";

const pagoBadgeVariant = (estado: EstadoPago) =>
  estado === "PAGADO" ? "success" : estado === "PARCIAL" ? "warning" : "secondary";

interface DetalleCompraModalProps {
  compraId: number | null;
  onClose: () => void;
}

export const DetalleCompraModal = ({
  compraId,
  onClose,
}: DetalleCompraModalProps) => {
  const { data: compra, isLoading } = useCompraQuery(compraId);
  const { data: pagos = [] } = usePagosCompraQuery(compraId);

  return (
    <Modal
      open={Boolean(compraId)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={compra ? `Compra #${compra.id}` : "Detalle de compra"}
      description={
        compra
          ? `${compra.proveedorRazonSocial} · ${compra.nroComprobante ?? "Sin comprobante"}`
          : undefined
      }
      size="xl"
    >
      {isLoading || !compra ? (
        <p className="text-sm text-muted-foreground">Cargando detalle...</p>
      ) : (
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <StatusBadge
              active={compra.estado === "CONFIRMADA"}
              activeLabel="CONFIRMADA"
              inactiveLabel="ANULADA"
            />
            <Badge variant={pagoBadgeVariant(compra.estadoPago)}>
              {compra.estadoPago}
            </Badge>
            <span className="text-muted-foreground">
              Total: {formatCurrency(compra.total)} · {formatDateTime(compra.fecha)}
            </span>
          </div>

          {compra.motivoAnulacion && (
            <p className="rounded-lg border border-destructive/30 bg-destructive/10 p-3 text-xs text-destructive">
              Anulada por {compra.anuladaPorUsuario}: {compra.motivoAnulacion}
            </p>
          )}

          <div className="overflow-x-auto rounded-lg border border-border">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                  <th className="px-3 py-2">Producto</th>
                  <th className="px-3 py-2 text-right">Bultos × U/B</th>
                  <th className="px-3 py-2 text-right">Unidades</th>
                  <th className="px-3 py-2 text-right">Costo</th>
                  <th className="px-3 py-2 text-right">Subtotal</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {compra.items.map((item) => (
                  <tr key={item.id}>
                    <td className="px-3 py-2">{item.productoNombre}</td>
                    <td className="px-3 py-2 text-right font-mono">
                      {item.cantidadBultos} × {item.unidadesPorBulto}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {item.cantidadUnidades}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {formatCurrency(item.costoUnitario)}
                    </td>
                    <td className="px-3 py-2 text-right font-mono font-medium">
                      {formatCurrency(item.subtotal)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div>
            <h3 className="mb-2 text-sm font-semibold">Pagos registrados</h3>
            {pagos.length === 0 ? (
              <p className="text-xs text-muted-foreground">Sin pagos registrados.</p>
            ) : (
              <div className="overflow-x-auto rounded-lg border border-border">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                      <th className="px-3 py-2">Fecha</th>
                      <th className="px-3 py-2">Fondo / Forma</th>
                      <th className="px-3 py-2 text-right">Monto</th>
                      <th className="px-3 py-2">Usuario</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {pagos.map((pago) => (
                      <tr key={pago.id}>
                        <td className="px-3 py-2 text-muted-foreground">
                          {formatDateTime(pago.fecha)}
                        </td>
                        <td className="px-3 py-2">
                          {pago.cuentaFondoNombre} · {pago.formaPago}
                        </td>
                        <td className="px-3 py-2 text-right font-mono">
                          {formatCurrency(pago.monto)}
                        </td>
                        <td className="px-3 py-2">{pago.usuarioNombre}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </Modal>
  );
};
