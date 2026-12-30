import { Printer } from "lucide-react";
import { useConfiguracionQuery } from "@/features/configuracion";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { MOTIVO_DEVOLUCION_LABELS } from "../constants/motivosDevolucion";
import { useDevolucionesVentaQuery, useVentaQuery } from "../hooks/useVentas";
import { TicketImprimible } from "./TicketImprimible";

interface DetalleVentaModalProps {
  ventaId: number | null;
  onClose: () => void;
}

export const DetalleVentaModal = ({
  ventaId,
  onClose,
}: DetalleVentaModalProps) => {
  const { data: venta, isLoading } = useVentaQuery(ventaId);
  const { data: devoluciones = [] } = useDevolucionesVentaQuery(ventaId);
  const { data: configuracion } = useConfiguracionQuery();

  return (
    <Modal
      open={Boolean(ventaId)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Venta #${venta.id}` : "Detalle de venta"}
      size="xl"
    >
      {isLoading || !venta ? (
        <p className="text-sm text-muted-foreground">Cargando venta...</p>
      ) : (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2 print:block">
          <div className="no-print flex flex-col gap-3">
            <div className="flex flex-wrap items-center gap-2 text-xs">
              <StatusBadge
                active={venta.estado === "CONFIRMADA"}
                activeLabel="CONFIRMADA"
                inactiveLabel="ANULADA"
              />
              <span className="text-muted-foreground">
                {formatDateTime(venta.fecha, configuracion?.zonaHoraria)}
              </span>
            </div>

            {venta.motivoAnulacion && (
              <p className="rounded-lg border border-destructive/30 bg-destructive/10 p-2 text-xs text-destructive">
                Anulada por {venta.anuladaPorUsuario}: {venta.motivoAnulacion}
              </p>
            )}

            <div className="overflow-x-auto rounded-lg border border-border">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                    <th className="px-3 py-1.5">Devoluciones previas</th>
                    <th className="px-3 py-1.5 text-right">Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {devoluciones.length === 0 ? (
                    <tr>
                      <td colSpan={2} className="px-3 py-2 text-muted-foreground">
                        Sin devoluciones.
                      </td>
                    </tr>
                  ) : (
                    devoluciones.map((d) => (
                      <tr key={d.id}>
                        <td className="px-3 py-2">
                          #{d.id} ·{" "}
                          {MOTIVO_DEVOLUCION_LABELS[d.motivoCategoria ?? "OTRO"]}{" "}
                          — {d.motivo} ({d.medioPagoNombre})
                        </td>
                        <td className="px-3 py-2 text-right font-mono">
                          {formatCurrency(d.total)}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            <Button
              className="no-print self-start"
              variant="outline"
              size="sm"
              onClick={() => window.print()}
            >
              <Printer />
              Imprimir ticket
            </Button>
          </div>
          <TicketImprimible venta={venta} configuracion={configuracion} />
        </div>
      )}
    </Modal>
  );
};
