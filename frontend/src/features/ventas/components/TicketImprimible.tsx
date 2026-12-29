import type { ConfiguracionLocalResponse } from "@/features/configuracion";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import type { VentaResponse } from "../types/ventas.types";

interface TicketImprimibleProps {
  venta: VentaResponse;
  configuracion?: ConfiguracionLocalResponse;
  widthMm?: 58 | 80;
}

/**
 * Comprobante térmico imprimible vía `window.print()` con CSS `@media print`.
 */
export const TicketImprimible = ({
  venta,
  configuracion,
  widthMm = 80,
}: TicketImprimibleProps) => {
  return (
    <article
      className={
        widthMm === 58
          ? "ticket-print-area mx-auto rounded-lg border border-dashed border-border bg-white p-3 font-mono text-[11px] leading-snug text-black break-words"
          : "ticket-print-area mx-auto rounded-lg border border-dashed border-border bg-white p-4 font-mono text-xs leading-snug text-black break-words"
      }
      style={
        {
          width: `${widthMm}mm`,
          "--ticket-width": `${widthMm}mm`,
        } as React.CSSProperties
      }
    >
      <header className="mb-2 border-b border-dashed border-black/40 pb-2 text-center">
        <div className="text-sm font-bold">
          {configuracion?.nombreFantasia ?? "Ágora POS"}
        </div>
        {configuracion?.razonSocial && <div>{configuracion.razonSocial}</div>}
        {configuracion?.cuit && <div>CUIT: {configuracion.cuit}</div>}
        {configuracion?.direccion && <div>{configuracion.direccion}</div>}
        {configuracion?.telefono && <div>Tel: {configuracion.telefono}</div>}
      </header>

      <div className="mb-2 space-y-0.5 border-b border-dashed border-black/40 pb-2">
        <div>Ticket #{venta.id}</div>
        <div>
          Fecha: {formatDateTime(venta.fecha, configuracion?.zonaHoraria)}
        </div>
        {venta.cajaNombre && <div>Caja: {venta.cajaNombre}</div>}
        <div>Cajero: {venta.usuarioNombre}</div>
        {venta.clienteNombre && <div>Cliente: {venta.clienteNombre}</div>}
      </div>

      <table className="mb-2 w-full border-collapse">
        <thead>
          <tr className="border-b border-dashed border-black/40 text-left">
            <th className="py-1">Cant/Item</th>
            <th className="py-1 text-right">Importe</th>
          </tr>
        </thead>
        <tbody>
          {venta.items.map((item, idx) => (
            <tr key={item.id ?? idx} className="align-top">
              <td className="py-1 pr-1">
                <div>{item.descripcion}</div>
                <div className="text-[10px]">
                  {item.cantidad} x {formatCurrency(item.precioUnitario)}
                </div>
                {item.descuentoMonto > 0 && (
                  <div className="text-[10px]">
                    Promo {item.promocionNombre ?? ""}: -
                    {formatCurrency(item.descuentoMonto)}
                  </div>
                )}
              </td>
              <td className="py-1 text-right whitespace-nowrap">
                {formatCurrency(item.subtotal)}
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      <div className="space-y-0.5 border-t border-dashed border-black/40 pt-2">
        <div className="flex justify-between">
          <span>Subtotal</span>
          <span>{formatCurrency(venta.subtotal)}</span>
        </div>
        {venta.descuentoTotal > 0 && (
          <div className="flex justify-between">
            <span>Descuentos pago</span>
            <span>-{formatCurrency(venta.descuentoTotal)}</span>
          </div>
        )}
        {venta.recargoTotal > 0 && (
          <div className="flex justify-between">
            <span>Recargos pago</span>
            <span>+{formatCurrency(venta.recargoTotal)}</span>
          </div>
        )}
        <div className="flex justify-between border-t border-black/40 pt-1 text-sm font-bold">
          <span>TOTAL</span>
          <span>{formatCurrency(venta.total)}</span>
        </div>
      </div>

      {venta.pagos.length > 0 && (
        <div className="mt-2 border-t border-dashed border-black/40 pt-2">
          <div className="font-semibold">Pagos:</div>
          {venta.pagos.map((pago, idx) => (
            <div key={pago.id ?? idx} className="flex justify-between">
              <span>{pago.medioPagoNombre}</span>
              <span>{formatCurrency(pago.monto)}</span>
            </div>
          ))}
        </div>
      )}

      <footer className="mt-3 border-t border-dashed border-black/40 pt-2 text-center text-[10px]">
        ¡Gracias por su compra!
        {venta.estado === "ANULADA" && (
          <div className="mt-1 font-bold">*** COMPROBANTE ANULADO ***</div>
        )}
      </footer>
    </article>
  );
};
