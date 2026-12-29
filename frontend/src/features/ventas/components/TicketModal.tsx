import { Printer } from "lucide-react";
import { useState } from "react";
import type { ConfiguracionLocalResponse } from "@/features/configuracion";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import type { VentaResponse } from "../types/ventas.types";
import { TicketImprimible } from "./TicketImprimible";

interface TicketModalProps {
  venta: VentaResponse | null;
  configuracion?: ConfiguracionLocalResponse;
  onClose: () => void;
}

export const TicketModal = ({
  venta,
  configuracion,
  onClose,
}: TicketModalProps) => {
  const [widthMm, setWidthMm] = useState<58 | 80>(80);

  return (
    <Modal
      open={Boolean(venta)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Comprobante Venta #${venta.id}` : "Ticket"}
      size="sm"
    >
      {venta && (
        <div className="flex flex-col gap-4 print:block print:gap-0">
          <div className="no-print flex items-center justify-between gap-2">
            <div className="flex gap-1">
              <Button
                size="xs"
                variant={widthMm === 58 ? "default" : "outline"}
                onClick={() => setWidthMm(58)}
              >
                58mm
              </Button>
              <Button
                size="xs"
                variant={widthMm === 80 ? "default" : "outline"}
                onClick={() => setWidthMm(80)}
              >
                80mm
              </Button>
            </div>
            <Button size="sm" onClick={() => window.print()}>
              <Printer />
              Imprimir
            </Button>
          </div>

          <TicketImprimible
            venta={venta}
            configuracion={configuracion}
            widthMm={widthMm}
          />
        </div>
      )}
    </Modal>
  );
};
