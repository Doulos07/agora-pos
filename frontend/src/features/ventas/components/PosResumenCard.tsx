import { Banknote } from "lucide-react";
import { useMemo } from "react";
import type { ClienteResponse } from "@/features/clientes";
import { FormField } from "@/shared/components/FormField";
import {
  SearchableSelect,
  type SearchableSelectOption,
} from "@/shared/components/SearchableSelect";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { formatCurrency } from "@/shared/utils/formatters";
import type { SimularVentaResponse } from "../types/ventas.types";

interface PosResumenCardProps {
  cajaNombre: string;
  clientes: readonly ClienteResponse[];
  clienteId: string;
  onClienteChange: (id: string) => void;
  simulacion: SimularVentaResponse | null;
  canCobrar: boolean;
  onCobrar: () => void;
}

export const PosResumenCard = ({
  cajaNombre,
  clientes,
  clienteId,
  onClienteChange,
  simulacion,
  canCobrar,
  onCobrar,
}: PosResumenCardProps) => {
  const clienteOptions = useMemo<SearchableSelectOption[]>(
    () =>
      clientes.map((c) => ({
        value: String(c.id),
        label: c.nombreCompleto,
        description: `DNI ${c.dni} · Disp: ${formatCurrency(c.creditoDisponible)}`,
        keywords: c.dni,
      })),
    [clientes],
  );

  return (
    <Card>
      <CardHeader>
        <CardTitle>Resumen de venta</CardTitle>
      </CardHeader>
      <CardContent className="flex flex-col gap-4">
        <FormField htmlFor="pos-cliente" label="Cliente (opcional / Fiado)">
          <SearchableSelect
            id="pos-cliente"
            options={clienteOptions}
            value={clienteId}
            onValueChange={onClienteChange}
            emptyOptionLabel="Consumidor final"
            searchPlaceholder="Buscar por nombre o DNI..."
          />
        </FormField>

        <div className="space-y-2 border-t border-border pt-3 text-sm">
          <div className="flex justify-between text-muted-foreground">
            <span>Subtotal bruto</span>
            <span className="font-mono tabular-nums">
              {formatCurrency(simulacion?.subtotalBruto ?? 0)}
            </span>
          </div>
          {(simulacion?.ahorroPromociones ?? 0) > 0 && (
            <div className="flex justify-between text-emerald-700 dark:text-emerald-400">
              <span>Ahorro promociones</span>
              <span className="font-mono tabular-nums">
                -{formatCurrency(simulacion?.ahorroPromociones ?? 0)}
              </span>
            </div>
          )}
          <div className="flex justify-between border-t border-border pt-2 text-lg font-semibold">
            <span>Total a cobrar</span>
            <span className="font-mono tabular-nums">
              {formatCurrency(simulacion?.subtotal ?? 0)}
            </span>
          </div>
        </div>

        <div className="rounded-lg bg-muted/40 p-2 text-xs text-muted-foreground">
          Caja activa:{" "}
          <span className="font-medium text-foreground">{cajaNombre}</span>
        </div>

        <Button
          size="lg"
          disabled={!canCobrar}
          onClick={onCobrar}
          className="w-full"
        >
          <Banknote />
          Cobrar (F4)
        </Button>
      </CardContent>
    </Card>
  );
};
