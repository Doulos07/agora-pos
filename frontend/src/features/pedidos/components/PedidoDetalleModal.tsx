import { CheckCircle2, Printer, ShoppingCart, XCircle } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { useConfiguracionQuery } from "@/features/configuracion";
import { toastApiError } from "@/shared/api/apiError";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useCancelarPedidoMutation,
  useMarcarPedidoListoMutation,
} from "../hooks/usePedidos";
import type { PedidoResponse } from "../types/pedidos.types";
import { PedidoEstadoBadge } from "./PedidoEstadoBadge";

interface PedidoDetalleModalProps {
  pedido: PedidoResponse | null;
  onClose: () => void;
  onCargarEnPos: (pedido: PedidoResponse) => void;
}

export const PedidoDetalleModal = ({
  pedido,
  onClose,
  onCargarEnPos,
}: PedidoDetalleModalProps) => {
  const { data: configuracion } = useConfiguracionQuery();
  const listoMutation = useMarcarPedidoListoMutation();
  const cancelarMutation = useCancelarPedidoMutation();
  const [motivoCancelacion, setMotivoCancelacion] = useState("");
  const [confirmCancel, setConfirmCancel] = useState(false);

  const handleClose = () => {
    setConfirmCancel(false);
    setMotivoCancelacion("");
    onClose();
  };

  if (!pedido) return null;

  const activo = pedido.estado === "PENDIENTE" || pedido.estado === "LISTO";
  const totalEstimado = pedido.items.reduce(
    (sum, i) => sum + i.cantidad * i.precioVentaActual,
    0,
  );

  const handleMarcarListo = () => {
    listoMutation.mutate(pedido.id, {
      onSuccess: () => {
        toast.success(`Pedido #${pedido.id} marcado como LISTO`);
        handleClose();
      },
      onError: (err) => toastApiError(err, "No se pudo actualizar el pedido."),
    });
  };

  const handleCancelar = () => {
    cancelarMutation.mutate(
      {
        id: pedido.id,
        payload: { motivo: motivoCancelacion.trim() || null },
      },
      {
        onSuccess: () => {
          toast.success(
            `Pedido #${pedido.id} cancelado y stock liberado`,
          );
          handleClose();
        },
        onError: (err) => toastApiError(err, "No se pudo cancelar el pedido."),
      },
    );
  };

  return (
    <Modal
      open={Boolean(pedido)}
      onOpenChange={(open) => {
        if (!open) handleClose();
      }}
      title={`Pedido #${pedido.id}`}
      description={`${pedido.clienteNombre} · DNI ${pedido.clienteDni}`}
      className="max-w-xl"
    >
      <div className="flex flex-col gap-4">
        <div className="flex flex-wrap items-center justify-between gap-2 text-sm">
          <PedidoEstadoBadge estado={pedido.estado} />
          <span className="text-xs text-muted-foreground">
            Creado:{" "}
            {formatDateTime(pedido.fechaCreacion, configuracion?.zonaHoraria)} ·{" "}
            {pedido.usuarioNombre}
          </span>
        </div>

        <div className="overflow-x-auto rounded-lg border border-border">
          <table className="w-full text-sm">
            <thead className="bg-muted/50 text-xs text-muted-foreground">
              <tr>
                <th className="px-3 py-2 text-left font-medium">Producto</th>
                <th className="px-3 py-2 text-right font-medium">Cant.</th>
                <th className="px-3 py-2 text-right font-medium">Est.</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {pedido.items.map((item) => (
                <tr key={item.id}>
                  <td className="px-3 py-2">
                    <div className="font-medium">{item.productoNombre}</div>
                    <div className="text-xs text-muted-foreground">
                      {item.unidadMedida}
                    </div>
                  </td>
                  <td className="px-3 py-2 text-right font-mono tabular-nums">
                    {item.cantidad}
                  </td>
                  <td className="px-3 py-2 text-right font-mono tabular-nums">
                    {formatCurrency(item.cantidad * item.precioVentaActual)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div className="flex justify-between border-t border-border bg-muted/30 px-3 py-2 text-sm">
            <span className="text-muted-foreground">Total estimado hoy</span>
            <span className="font-mono font-semibold tabular-nums">
              {formatCurrency(totalEstimado)}
            </span>
          </div>
        </div>

        {pedido.nota && (
          <div className="rounded-lg border border-border bg-muted/30 p-3 text-sm">
            <div className="mb-1 text-xs font-medium text-muted-foreground">
              Nota
            </div>
            <p className="whitespace-pre-wrap">{pedido.nota}</p>
          </div>
        )}

        {pedido.estado === "ENTREGADO" && pedido.ventaId && (
          <div className="rounded-lg border border-border bg-muted/30 p-3 text-xs text-muted-foreground">
            Entregado y facturado en Venta #{pedido.ventaId}{" "}
            {pedido.fechaEntrega
              ? `el ${formatDateTime(pedido.fechaEntrega, configuracion?.zonaHoraria)}`
              : ""}
            .
          </div>
        )}

        {pedido.estado === "CANCELADO" && (
          <div className="rounded-lg border border-destructive/40 bg-destructive/5 p-3 text-xs text-destructive">
            Cancelado
            {pedido.motivoCancelacion ? `: ${pedido.motivoCancelacion}` : "."}
          </div>
        )}

        {confirmCancel && activo && (
          <div className="flex flex-col gap-2 rounded-lg border border-destructive/40 bg-destructive/5 p-3">
            <label className="text-xs font-medium text-destructive">
              Motivo de cancelación (opcional). Al cancelar se libera el stock
              reservado.
            </label>
            <Input
              value={motivoCancelacion}
              maxLength={500}
              onChange={(e) => setMotivoCancelacion(e.target.value)}
              placeholder="Ej. El cliente avisó que no lo retira"
            />
            <div className="flex justify-end gap-2">
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => setConfirmCancel(false)}
              >
                Volver
              </Button>
              <Button
                type="button"
                variant="destructive"
                size="sm"
                disabled={cancelarMutation.isPending}
                onClick={handleCancelar}
              >
                {cancelarMutation.isPending
                  ? "Cancelando..."
                  : "Confirmar cancelación"}
              </Button>
            </div>
          </div>
        )}

        <div className="no-print flex flex-wrap items-center justify-between gap-2 border-t border-border pt-3">
          <div className="flex flex-wrap gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={() => window.print()}
            >
              <Printer />
              Imprimir
            </Button>
            {activo && !confirmCancel && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => setConfirmCancel(true)}
              >
                <XCircle />
                Cancelar pedido
              </Button>
            )}
          </div>

          <div className="flex flex-wrap gap-2">
            {pedido.estado === "PENDIENTE" && (
              <Button
                type="button"
                variant="secondary"
                size="sm"
                disabled={listoMutation.isPending}
                onClick={handleMarcarListo}
              >
                <CheckCircle2 />
                Marcar listo
              </Button>
            )}
            {activo && (
              <Button
                type="button"
                size="sm"
                onClick={() => onCargarEnPos(pedido)}
              >
                <ShoppingCart />
                Cargar en POS
              </Button>
            )}
          </div>
        </div>
      </div>
    </Modal>
  );
};
