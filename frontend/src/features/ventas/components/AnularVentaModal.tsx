import { useState } from "react";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { toastApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Select, Textarea } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import { useAnularVentaMutation } from "../hooks/useVentas";
import type { VentaResponse } from "../types/ventas.types";

interface AnularVentaModalProps {
  venta: VentaResponse | null;
  onClose: () => void;
}

export const AnularVentaModal = ({ venta, onClose }: AnularVentaModalProps) => {
  const canVerFondos = usePermission({
    anyPermission: [
      "cajas:operar",
      "cajas:gestionar",
      "contabilidad:gestionar",
      "compras:gestionar",
      "clientes:cobrar",
      "clientes:gestionar",
    ],
  });
  const [motivo, setMotivo] = useState("");
  const [fondoId, setFondoId] = useState("");
  const { data: fondos = [] } = useCuentasFondoQuery(true, {
    enabled: Boolean(venta) && canVerFondos,
  });
  const anularMutation = useAnularVentaMutation();

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!venta || !motivo.trim()) {
      toast.error("El motivo de anulación es obligatorio.");
      return;
    }

    anularMutation.mutate(
      {
        id: venta.id,
        payload: {
          motivo: motivo.trim(),
          cuentaFondoReversaId: fondoId ? Number(fondoId) : null,
        },
      },
      {
        onSuccess: () => {
          toast.success(`Venta #${venta.id} anulada`);
          setMotivo("");
          setFondoId("");
          onClose();
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <Modal
      open={Boolean(venta)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Anular venta #${venta.id}` : "Anular venta"}
      description="Anula la venta y revierte stock y saldos asociados."
      size="sm"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <FormField htmlFor="av-motivo" label="Motivo">
          <Textarea
            id="av-motivo"
            value={motivo}
            onChange={(event) => setMotivo(event.target.value)}
          />
        </FormField>
        <FormField
          htmlFor="av-fondo"
          label="Fondo de reversa alternativo (opcional)"
        >
          <Select
            id="av-fondo"
            value={fondoId}
            onChange={(event) => setFondoId(event.target.value)}
          >
            <option value="">Usar sesión abierta actual</option>
            {fondos.map((f) => (
              <option key={f.id} value={f.id}>
                {f.nombre}
                {f.saldoActual !== null
                  ? ` (${formatCurrency(f.saldoActual)})`
                  : ""}
              </option>
            ))}
          </Select>
        </FormField>
        <FormActions
          onCancel={onClose}
          submitLabel="Anular venta"
          loadingLabel="Anulando..."
          loading={anularMutation.isPending}
          destructive
        />
      </form>
    </Modal>
  );
};
