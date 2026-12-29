import { Plus, ScanBarcode } from "lucide-react";
import { useMemo, useState, type RefObject } from "react";
import { ProductoThumb, type ProductoResponse } from "@/features/catalogo";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent } from "@/shared/components/ui/card";
import { Input } from "@/shared/components/ui/input";
import { formatCurrency } from "@/shared/utils/formatters";

interface PosSearchBarProps {
  scanInputRef: RefObject<HTMLInputElement | null>;
  productos: readonly ProductoResponse[];
  onScanSubmit: (code: string) => Promise<boolean>;
  onSelectProducto: (producto: ProductoResponse) => void;
  onOpenLibre: () => void;
}

export const PosSearchBar = ({
  scanInputRef,
  productos,
  onScanSubmit,
  onSelectProducto,
  onOpenLibre,
}: PosSearchBarProps) => {
  const [scanCode, setScanCode] = useState("");
  const [busqueda, setBusqueda] = useState("");

  const filtered = useMemo(() => {
    const term = busqueda.trim().toLowerCase();
    if (!term) return [];
    return productos
      .filter(
        (p) =>
          p.nombre.toLowerCase().includes(term) ||
          (p.sku?.toLowerCase().includes(term) ?? false) ||
          String(p.plu ?? "").includes(term),
      )
      .slice(0, 8);
  }, [productos, busqueda]);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    const ok = await onScanSubmit(scanCode);
    if (ok) setScanCode("");
  };

  return (
    <Card>
      <CardContent className="flex flex-col gap-3 pt-4">
        <form onSubmit={handleSubmit} className="flex flex-wrap gap-2">
          <div className="relative min-w-60 flex-1">
            <ScanBarcode className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
            <Input
              ref={scanInputRef}
              autoFocus
              value={scanCode}
              onChange={(event) => setScanCode(event.target.value)}
              placeholder="Escanear código de barras y presionar Enter (F2)"
              aria-label="Código de barras"
              className="pl-9 font-mono"
            />
          </div>
          <Button type="submit">Agregar</Button>
          <Button type="button" variant="outline" onClick={onOpenLibre}>
            <Plus />
            Ítem libre
          </Button>
        </form>

        <div className="relative">
          <Input
            value={busqueda}
            onChange={(event) => setBusqueda(event.target.value)}
            placeholder="Buscar producto por nombre, SKU o PLU..."
            aria-label="Buscar producto"
          />
          {filtered.length > 0 && (
            <div className="absolute z-10 mt-1 w-full rounded-lg border border-border bg-popover shadow-md">
              {filtered.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => {
                    onSelectProducto(p);
                    setBusqueda("");
                    scanInputRef.current?.focus();
                  }}
                  className="flex w-full items-center justify-between gap-2 px-3 py-2 text-left text-sm hover:bg-muted"
                >
                  <div className="flex min-w-0 items-center gap-2.5">
                    <ProductoThumb
                      nombre={p.nombre}
                      imagenUrl={p.imagenUrl}
                      categoriaNombre={p.categoriaNombre}
                    />
                    <span className="truncate">{p.nombre}</span>
                  </div>
                  <span className="shrink-0 font-mono text-xs text-muted-foreground">
                    {formatCurrency(p.precioVenta)}
                  </span>
                </button>
              ))}
            </div>
          )}
        </div>
      </CardContent>
    </Card>
  );
};
