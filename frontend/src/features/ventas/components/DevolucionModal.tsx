import { useState } from "react";
import { toast } from "sonner";
import {
  useMediosPagoQuery,
  useSesionCajaOperativaQuery,
} from "@/features/cajas";
import { toastApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { MOTIVO_DEVOLUCION_OPTIONS } from "../constants/motivosDevolucion";
import { useCrearDevolucionMutation, useVentaQuery } from "../hooks/useVentas";
import type { MotivoDevolucionCategoria } from "../types/ventas.types";

interface DevolucionModalProps {
  ventaId: number | null;
  onClose: () => void;
}

export const DevolucionModal = ({ ventaId, onClose }: DevolucionModalProps) => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: venta } = useVentaQuery(ventaId);
  const { sesionActiva } = useSesionCajaOperativaQuery(Boolean(ventaId));
  const { data: mediosPago = [] } = useMediosPagoQuery(true, {
    enabled: Boolean(ventaId),
  });
  const devolverMutation = useCrearDevolucionMutation();

  const [medioPagoId, setMedioPagoId] = useState("");
  const [motivoCategoria, setMotivoCategoria] = useState<
    MotivoDevolucionCategoria | ""
  >("");
  const [motivo, setMotivo] = useState("");
  const [cantidades, setCantidades] = useState<Record<number, string>>({});
  const [reingresan, setReingresan] = useState<Record<number, boolean>>({});

  const resetAndClose = () => {
    setMedioPagoId("");
    setMotivoCategoria("");
    setMotivo("");
    setCantidades({});
    setReingresan({});
    rotateKey();
    onClose();
  };

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (
      !venta ||
      !sesionActiva ||
      !medioPagoId ||
      !motivoCategoria ||
      !motivo.trim()
    ) {
      toast.error(
        "Necesitás sesión abierta, medio de pago de reintegro, categoría y detalle del motivo.",
      );
      return;
    }

    const items = venta.items
      .filter((item) => item.id !== null)
      .map((item) => ({
        ventaItemId: item.id as number,
        cantidad: Number(cantidades[item.id as number] ?? 0),
        reingresaStock: reingresan[item.id as number] ?? true,
      }))
      .filter((item) => item.cantidad > 0);

    if (items.length === 0) {
      toast.error("Indicá una cantidad mayor a cero en al menos un ítem.");
      return;
    }

    devolverMutation.mutate(
      {
        idempotencyKey,
        ventaId: venta.id,
        sesionCajaId: sesionActiva.id,
        medioPagoId: Number(medioPagoId),
        motivoCategoria,
        motivo: motivo.trim(),
        items,
      },
      {
        onSuccess: (dev) => {
          toast.success(`Devolución #${dev.id} registrada`);
          resetAndClose();
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <Modal
      open={Boolean(ventaId)}
      onOpenChange={(open) => {
        if (!open) resetAndClose();
      }}
      title={venta ? `Devolución Venta #${venta.id}` : "Devolución"}
      description="Indicá las cantidades a devolver y si reingresan al stock."
      size="lg"
    >
      {!venta ? (
        <p className="text-sm text-muted-foreground">Cargando ítems...</p>
      ) : (
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          {!sesionActiva && (
            <p className="rounded-lg border border-amber-500/40 bg-amber-500/10 p-2 text-xs text-amber-800 dark:text-amber-300">
              No tenés una sesión de caja abierta. Abrí un turno para registrar
              devoluciones.
            </p>
          )}
          <div className="overflow-x-auto rounded-lg border border-border">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                  <th className="px-3 py-2">Ítem</th>
                  <th className="px-3 py-2 text-right">Vendido</th>
                  <th className="w-24 px-3 py-2 text-right">Devolver</th>
                  <th className="px-3 py-2 text-center">Reingresa stock</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {venta.items.map((item) => {
                  const itemId = item.id ?? 0;
                  return (
                    <tr key={itemId}>
                      <td className="px-3 py-2">{item.descripcion}</td>
                      <td className="px-3 py-2 text-right font-mono">
                        {item.cantidad}
                      </td>
                      <td className="px-3 py-2">
                        <DecimalInput
                          maxDecimals={3}
                          aria-label={`Devolver ${item.descripcion}`}
                          value={cantidades[itemId] ?? ""}
                          onValueChange={(_numeric, normalized) => {
                            setCantidades((prev) => ({
                              ...prev,
                              [itemId]: normalized,
                            }));
                            rotateKey();
                          }}
                          className="h-7 text-right font-mono"
                        />
                      </td>
                      <td className="px-3 py-2 text-center">
                        <input
                          type="checkbox"
                          aria-label={`Reingresa stock ${item.descripcion}`}
                          disabled={item.productoId === null}
                          checked={
                            item.productoId !== null &&
                            (reingresan[itemId] ?? true)
                          }
                          onChange={(event) => {
                            setReingresan((prev) => ({
                              ...prev,
                              [itemId]: event.target.checked,
                            }));
                            rotateKey();
                          }}
                          className="size-4 accent-primary disabled:opacity-40"
                        />
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <FormField htmlFor="dev-mp" label="Medio de pago de reintegro">
              <Select
                id="dev-mp"
                value={medioPagoId}
                onChange={(event) => {
                  setMedioPagoId(event.target.value);
                  rotateKey();
                }}
              >
                <option value="">Seleccionar...</option>
                {mediosPago.map((mp) => (
                  <option key={mp.id} value={mp.id}>
                    {mp.nombre}
                  </option>
                ))}
              </Select>
            </FormField>
            <FormField htmlFor="dev-cat" label="Categoría del motivo">
              <Select
                id="dev-cat"
                value={motivoCategoria}
                onChange={(event) => {
                  setMotivoCategoria(
                    event.target.value as MotivoDevolucionCategoria | "",
                  );
                  rotateKey();
                }}
              >
                <option value="">Seleccionar categoría...</option>
                {MOTIVO_DEVOLUCION_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </Select>
            </FormField>
            <div className="sm:col-span-2">
              <FormField htmlFor="dev-motivo" label="Detalle del motivo">
                <Input
                  id="dev-motivo"
                  placeholder="Ej. Envase golpeado al abrir el bulto"
                  value={motivo}
                  onChange={(event) => {
                    setMotivo(event.target.value);
                    rotateKey();
                  }}
                />
              </FormField>
            </div>
          </div>

          <FormActions
            onCancel={resetAndClose}
            submitLabel="Registrar devolución"
            loadingLabel="Registrando..."
            loading={devolverMutation.isPending}
            submitDisabled={!sesionActiva}
          />
        </form>
      )}
    </Modal>
  );
};
