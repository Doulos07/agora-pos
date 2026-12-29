import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useCobrosClienteQuery } from "../hooks/useClientes";
import type { ClienteResponse } from "../types/clientes.types";

interface HistorialCobrosModalProps {
  cliente: ClienteResponse | null;
  onClose: () => void;
}

export const HistorialCobrosModal = ({
  cliente,
  onClose,
}: HistorialCobrosModalProps) => {
  const { data: cobros = [], isLoading } = useCobrosClienteQuery(
    cliente?.id ?? null,
  );

  return (
    <Modal
      open={Boolean(cliente)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Historial de cobros"
      description={cliente?.nombreCompleto}
      size="lg"
    >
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
            {isLoading ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Cargando cobros...
                </td>
              </tr>
            ) : cobros.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  No registra cobros.
                </td>
              </tr>
            ) : (
              cobros.map((cobro) => (
                <tr key={cobro.id}>
                  <td className="px-3 py-2 text-muted-foreground">
                    {formatDateTime(cobro.fecha)}
                  </td>
                  <td className="px-3 py-2">
                    {cobro.cuentaFondoNombre} · {cobro.formaPago}
                  </td>
                  <td className="px-3 py-2 text-right font-mono font-medium">
                    {formatCurrency(cobro.monto)}
                  </td>
                  <td className="px-3 py-2">{cobro.usuarioNombre}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </Modal>
  );
};
