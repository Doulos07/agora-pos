import { ProductoThumb, type ProductoResponse } from "@/features/catalogo";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { formatCurrency } from "@/shared/utils/formatters";

interface PosPluRapidosProps {
  productos: readonly ProductoResponse[];
  onSelect: (producto: ProductoResponse) => void;
}

/**
 * Accesos rápidos visuales para productos con PLU (sin código de barras,
 * como panadería, carnicería o verdulería).
 */
export const PosPluRapidos = ({ productos, onSelect }: PosPluRapidosProps) => {
  const pluProductos = productos
    .filter((p) => p.plu !== null)
    .sort((a, b) => (a.plu ?? 0) - (b.plu ?? 0));

  if (pluProductos.length === 0) return null;

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardTitle className="text-sm">Acceso rápido (PLU)</CardTitle>
      </CardHeader>
      <CardContent className="grid grid-cols-2 gap-2 sm:grid-cols-3 md:grid-cols-4">
        {pluProductos.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => onSelect(p)}
            className="flex items-center gap-2.5 rounded-lg border border-border bg-background p-2 text-left transition-colors hover:bg-muted"
          >
            <ProductoThumb
              nombre={p.nombre}
              imagenUrl={p.imagenUrl}
              categoriaNombre={p.categoriaNombre}
              size="md"
            />
            <div className="min-w-0 flex-1">
              <div className="truncate text-xs font-medium">{p.nombre}</div>
              <div className="flex items-center justify-between gap-1 text-[11px] text-muted-foreground">
                <span className="font-mono">#{p.plu}</span>
                <span className="font-mono tabular-nums">
                  {formatCurrency(p.precioVenta)}
                </span>
              </div>
            </div>
          </button>
        ))}
      </CardContent>
    </Card>
  );
};
