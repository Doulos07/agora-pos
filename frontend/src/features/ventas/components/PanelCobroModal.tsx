import { Plus, Trash2 } from "lucide-react";
import type { MedioPagoResponse } from "@/features/cajas";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormField } from "@/shared/components/FormField";
import { Button } from "@/shared/components/ui/button";
import { Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import type { PaymentLine } from "../hooks/usePosCarrito";
import type { SimularVentaResponse } from "../types/ventas.types";

const BILLETES_RAPIDOS = [1000, 2000, 5000, 10000, 20000] as const;

interface PanelCobroModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  mediosPago: readonly MedioPagoResponse[];
  pagos: readonly PaymentLine[];
  sumPagosBaseCents: number;
  pagosCubrenSubtotal: boolean;
  simulacion: SimularVentaResponse | null;
  canOmitirAjuste: boolean;
  totalEfectivoPagos: number;
  efectivoRecibido: string;
  onEfectivoRecibidoChange: (val: string) => void;
  vuelto: number;
  loading: boolean;
  confirmDisabled?: boolean;
  onAddPago: () => void;
  onUpdatePago: (uid: string, patch: Partial<PaymentLine>) => void;
  onRemovePago: (uid: string) => void;
  onConfirm: () => void;
}

export const PanelCobroModal = ({
  open,
  onOpenChange,
  mediosPago,
  pagos,
  sumPagosBaseCents,
  pagosCubrenSubtotal,
  simulacion,
  canOmitirAjuste,
  totalEfectivoPagos,
  efectivoRecibido,
  onEfectivoRecibidoChange,
  vuelto,
  loading,
  confirmDisabled = false,
  onAddPago,
  onUpdatePago,
  onRemovePago,
  onConfirm,
}: PanelCobroModalProps) => (
  <Modal
    open={open}
    onOpenChange={onOpenChange}
    title="Confirmar cobro"
    description={`Subtotal del ticket: ${formatCurrency(simulacion?.subtotal ?? 0)}`}
    size="lg"
  >
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-2">
        <div className="flex items-center justify-between">
          <span className="text-sm font-medium">Medios de pago</span>
          <Button type="button" variant="outline" size="xs" onClick={onAddPago}>
            <Plus />
            Agregar pago
          </Button>
        </div>

        {pagos.map((pago) => (
          <div
            key={pago.uid}
            className="flex flex-wrap items-center gap-2 rounded-lg border border-border p-2.5"
          >
            <Select
              value={pago.medioPagoId}
              onChange={(event) =>
                onUpdatePago(pago.uid, { medioPagoId: event.target.value })
              }
              className="min-w-44 flex-1"
              aria-label="Medio de pago"
            >
              <option value="">Seleccionar...</option>
              {mediosPago.map((mp) => (
                <option key={mp.id} value={mp.id}>
                  {mp.nombre}
                  {mp.recargoPorcentaje > 0
                    ? ` (+${mp.recargoPorcentaje}%)`
                    : mp.descuentoPorcentaje > 0
                      ? ` (-${mp.descuentoPorcentaje}%)`
                      : ""}
                </option>
              ))}
            </Select>
            <DecimalInput
              maxDecimals={2}
              aria-label="Monto base"
              value={pago.montoBase}
              onValueChange={(numeric) =>
                onUpdatePago(pago.uid, {
                  montoBase: numeric ?? 0,
                })
              }
              className="w-32 text-right font-mono"
            />
            {canOmitirAjuste && (
              <label className="flex cursor-pointer items-center gap-1.5 text-xs">
                <input
                  type="checkbox"
                  checked={pago.omitirAjuste}
                  onChange={(event) =>
                    onUpdatePago(pago.uid, {
                      omitirAjuste: event.target.checked,
                    })
                  }
                  className="size-3.5 accent-primary"
                />
                Omitir ajuste
              </label>
            )}
            <Button
              type="button"
              variant="ghost"
              size="icon-xs"
              aria-label="Quitar pago"
              disabled={pagos.length <= 1}
              onClick={() => onRemovePago(pago.uid)}
            >
              <Trash2 />
            </Button>
          </div>
        ))}

        {!pagosCubrenSubtotal && (
          <p className="text-xs text-destructive">
            La suma base ({formatCurrency(sumPagosBaseCents / 100)}) debe
            igualar el subtotal ({formatCurrency(simulacion?.subtotal ?? 0)}).
          </p>
        )}
      </div>

      <div className="space-y-1 rounded-lg border border-border bg-muted/30 p-3 text-sm">
        <div className="flex justify-between">
          <span>Subtotal</span>
          <span className="font-mono">
            {formatCurrency(simulacion?.subtotal ?? 0)}
          </span>
        </div>
        {(simulacion?.descuentoTotal ?? 0) > 0 && (
          <div className="flex justify-between text-emerald-700 dark:text-emerald-400">
            <span>Descuentos por medio</span>
            <span className="font-mono">
              -{formatCurrency(simulacion?.descuentoTotal ?? 0)}
            </span>
          </div>
        )}
        {(simulacion?.recargoTotal ?? 0) > 0 && (
          <div className="flex justify-between text-amber-700 dark:text-amber-400">
            <span>Recargos por medio</span>
            <span className="font-mono">
              +{formatCurrency(simulacion?.recargoTotal ?? 0)}
            </span>
          </div>
        )}
        <div className="flex justify-between border-t border-border pt-1.5 text-base font-bold">
          <span>Total final</span>
          <span className="font-mono">
            {formatCurrency(simulacion?.total ?? 0)}
          </span>
        </div>
      </div>

      {totalEfectivoPagos > 0 && (
        <div className="flex flex-col gap-2">
          <div className="grid grid-cols-1 items-end gap-3 sm:grid-cols-2">
            <FormField
              htmlFor="pos-efectivo-recibido"
              label="Efectivo recibido (vuelto)"
            >
              <DecimalInput
                id="pos-efectivo-recibido"
                maxDecimals={2}
                value={efectivoRecibido}
                onValueChange={(_numeric, normalized) =>
                  onEfectivoRecibidoChange(normalized)
                }
              />
            </FormField>
            <div className="rounded-lg border border-border bg-background p-2 text-right">
              <div className="text-xs text-muted-foreground">Vuelto</div>
              <div className="font-mono text-lg font-bold text-primary">
                {formatCurrency(vuelto)}
              </div>
            </div>
          </div>

          <div className="flex flex-wrap gap-1.5" aria-label="Billetes rápidos">
            <Button
              type="button"
              variant="outline"
              size="xs"
              onClick={() =>
                onEfectivoRecibidoChange(String(totalEfectivoPagos))
              }
            >
              Exacto ({formatCurrency(totalEfectivoPagos)})
            </Button>
            {BILLETES_RAPIDOS.map((billete) => (
              <Button
                key={billete}
                type="button"
                variant="outline"
                size="xs"
                onClick={() => onEfectivoRecibidoChange(String(billete))}
              >
                {formatCurrency(billete)}
              </Button>
            ))}
          </div>
        </div>
      )}

      <div className="flex justify-end gap-2 border-t border-border pt-4">
        <Button variant="outline" onClick={() => onOpenChange(false)}>
          Cancelar
        </Button>
        <Button
          disabled={!pagosCubrenSubtotal || loading || confirmDisabled}
          onClick={onConfirm}
        >
          {loading ? "Confirmando..." : "Confirmar venta"}
        </Button>
      </div>
    </div>
  </Modal>
);
