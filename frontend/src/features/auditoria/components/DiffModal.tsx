import { Modal } from "@/shared/components/ui/modal";
import { formatDateTime } from "@/shared/utils/formatters";
import type { AuditoriaEventoResponse } from "../types/auditoria.types";

const formatDiffValue = (value: unknown): string => {
  if (value === undefined) return "—";
  if (value === null) return "null";
  if (typeof value === "object") return JSON.stringify(value, null, 2);
  return String(value);
};

interface DiffModalProps {
  evento: AuditoriaEventoResponse | null;
  onClose: () => void;
}

export const DiffModal = ({ evento, onClose }: DiffModalProps) => {
  const keys = Array.from(
    new Set([
      ...Object.keys(evento?.datosAnteriores ?? {}),
      ...Object.keys(evento?.datosNuevos ?? {}),
    ]),
  ).sort();

  return (
    <Modal
      open={Boolean(evento)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Detalle de evento de auditoría"
      description={
        evento
          ? `${evento.entidad} #${evento.entidadId} · ${evento.accion} por ${evento.usuarioEmail}`
          : undefined
      }
      size="lg"
    >
      {evento && (
        <div className="flex flex-col gap-3">
          <div className="text-xs text-muted-foreground">
            Fecha: {formatDateTime(evento.fecha)}
          </div>
          {keys.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              Este evento no registró snapshot de campos.
            </p>
          ) : (
            <div className="overflow-x-auto rounded-lg border border-border">
              <table className="w-full border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-border bg-muted/50">
                    <th className="px-3 py-2 font-semibold">Campo</th>
                    <th className="px-3 py-2 font-semibold">Antes</th>
                    <th className="px-3 py-2 font-semibold">Después</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border font-mono">
                  {keys.map((key) => {
                    const before = evento.datosAnteriores?.[key];
                    const after = evento.datosNuevos?.[key];
                    const changed =
                      JSON.stringify(before) !== JSON.stringify(after);

                    return (
                      <tr
                        key={key}
                        className={changed ? "bg-amber-500/5" : undefined}
                      >
                        <td className="px-3 py-2 font-medium text-foreground">
                          {key}
                        </td>
                        <td className="px-3 py-2 break-all text-muted-foreground">
                          {formatDiffValue(before)}
                        </td>
                        <td className="px-3 py-2 break-all text-foreground">
                          {formatDiffValue(after)}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </Modal>
  );
};
