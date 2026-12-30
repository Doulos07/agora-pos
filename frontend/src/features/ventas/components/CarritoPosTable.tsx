import { RotateCcw, ShoppingCart, Trash2 } from "lucide-react";
import { ProductoThumb } from "@/features/catalogo";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { formatCurrency } from "@/shared/utils/formatters";
import type { CartLine } from "../hooks/usePosCarrito";
import type { SimularVentaResponse } from "../types/ventas.types";

interface CarritoPosTableProps {
  cart: readonly CartLine[];
  simulacion: SimularVentaResponse | null;
  onUpdateCantidad: (uid: string, cantidad: number) => void;
  onRemoveLine: (uid: string) => void;
  onClear: () => void;
}

export const CarritoPosTable = ({
  cart,
  simulacion,
  onUpdateCantidad,
  onRemoveLine,
  onClear,
}: CarritoPosTableProps) => (
  <Card className="flex-1">
    <CardHeader className="flex flex-row items-center justify-between pb-2">
      <CardTitle className="flex items-center gap-2">
        <ShoppingCart className="size-4" />
        Carrito ({cart.length})
      </CardTitle>
      {cart.length > 0 && (
        <Button variant="ghost" size="xs" onClick={onClear}>
          <RotateCcw />
          Vaciar
        </Button>
      )}
    </CardHeader>
    <CardContent className="p-0">
      <div className="overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-y border-border bg-muted/50 text-xs text-muted-foreground uppercase">
              <th className="px-4 py-2">Descripción</th>
              <th className="w-28 px-4 py-2 text-right">Cantidad</th>
              <th className="w-28 px-4 py-2 text-right">P. Unit.</th>
              <th className="w-28 px-4 py-2 text-right">Subtotal</th>
              <th className="w-12 px-4 py-2" />
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {cart.length === 0 ? (
              <tr>
                <td
                  colSpan={5}
                  className="px-4 py-10 text-center text-muted-foreground"
                >
                  Escaneá un producto o buscá por nombre para comenzar la venta.
                </td>
              </tr>
            ) : (
              cart.map((line, index) => {
                const simItem = simulacion?.items[index];
                return (
                  <tr key={line.uid}>
                    <td className="px-4 py-2.5">
                      <div className="flex items-center gap-2.5">
                        <ProductoThumb
                          nombre={simItem?.descripcion ?? line.descripcion}
                          imagenUrl={line.imagenUrl}
                          categoriaNombre={line.categoriaNombre}
                        />
                        <div className="min-w-0">
                          <div className="font-medium">
                            {simItem?.descripcion ?? line.descripcion}
                          </div>
                          {simItem?.promocionNombre && (
                            <Badge variant="success" className="mt-1">
                              Promo: {simItem.promocionNombre} (-
                              {formatCurrency(simItem.descuentoMonto)})
                            </Badge>
                          )}
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-2.5">
                      <DecimalInput
                        maxDecimals={3}
                        aria-label={`Cantidad ${line.descripcion}`}
                        value={line.cantidad}
                        onValueChange={(numeric) => {
                          if (numeric !== null && numeric > 0) {
                            onUpdateCantidad(line.uid, numeric);
                          }
                        }}
                        className="h-8 text-right font-mono"
                      />
                    </td>
                    <td className="px-4 py-2.5 text-right font-mono text-xs tabular-nums">
                      {simItem ? formatCurrency(simItem.precioUnitario) : "—"}
                    </td>
                    <td className="px-4 py-2.5 text-right font-mono font-medium tabular-nums">
                      {simItem ? formatCurrency(simItem.subtotal) : "—"}
                    </td>
                    <td className="px-4 py-2.5 text-right">
                      <Button
                        variant="ghost"
                        size="icon-xs"
                        aria-label={`Quitar ${line.descripcion}`}
                        onClick={() => onRemoveLine(line.uid)}
                      >
                        <Trash2 />
                      </Button>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </CardContent>
  </Card>
);
