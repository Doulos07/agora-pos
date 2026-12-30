import { Printer, RefreshCw } from "lucide-react";
import { useMemo } from "react";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { usePromocionesQuery } from "../hooks/useCatalogo";
import type {
  ProductoResponse,
  PromocionResponse,
} from "../types/catalogo.types";

interface EtiquetasModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  productos: readonly ProductoResponse[];
}

const promoShortBadge = (promo: PromocionResponse): string => {
  switch (promo.tipo) {
    case "PORCENTAJE":
      return `${promo.porcentajeDescuento ?? 0}% OFF`;
    case "LLEVA_PAGA":
      return `${promo.cantidadRequerida ?? 0}x${promo.cantidadPaga ?? 0}`;
    case "PRECIO_CANTIDAD":
      return `${promo.cantidadRequerida ?? 0} x ${formatCurrency(promo.precioPromocional ?? 0)}`;
    case "COMBO":
      return `En combo ${formatCurrency(promo.precioPromocional ?? 0)}`;
  }
};

const getPromosForProducto = (
  producto: ProductoResponse,
  promociones: readonly PromocionResponse[],
): PromocionResponse[] =>
  promociones.filter((promo) => {
    if (!promo.activo) return false;
    if (promo.productos.some((p) => p.productoId === producto.id)) return true;
    if (promo.categoriaId !== null && promo.categoriaId === producto.categoriaId) {
      return true;
    }
    if (promo.rubroId !== null && promo.rubroId === producto.rubroId) {
      return true;
    }
    return false;
  });

export const EtiquetasModal = ({
  open,
  onOpenChange,
  productos,
}: EtiquetasModalProps) => {
  const {
    data: promosVigentes = [],
    isFetching,
    refetch,
  } = usePromocionesQuery(true, { enabled: open });

  const generatedAt = useMemo(
    () => formatDateTime(new Date().toISOString()),
    [open, promosVigentes], // eslint-disable-line react-hooks/exhaustive-deps
  );

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={`Etiquetas de góndola (${productos.length})`}
      description="Precios y promociones vigentes al momento de imprimir. Si cambia un precio o promo, volvé a imprimir la etiqueta."
      size="xl"
    >
      <div className="flex flex-col gap-4">
        <div className="no-print flex flex-wrap items-center justify-between gap-2">
          <span className="text-xs text-muted-foreground">
            Generado: {generatedAt}
          </span>
          <div className="flex gap-2">
            <Button
              type="button"
              variant="outline"
              size="sm"
              disabled={isFetching}
              onClick={() => void refetch()}
            >
              <RefreshCw className={isFetching ? "animate-spin" : undefined} />
              Actualizar promos
            </Button>
            <Button
              type="button"
              size="sm"
              disabled={productos.length === 0}
              onClick={() => window.print()}
            >
              <Printer />
              Imprimir etiquetas
            </Button>
          </div>
        </div>

        {productos.length === 0 ? (
          <p className="py-6 text-center text-sm text-muted-foreground">
            No hay productos seleccionados para imprimir.
          </p>
        ) : (
          <div className="labels-print-area grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {productos.map((prod) => {
              const promos = getPromosForProducto(prod, promosVigentes);
              const mainPromo = promos[0];

              return (
                <article
                  key={prod.id}
                  className="flex flex-col justify-between gap-2 rounded-lg border-2 border-foreground/80 bg-white p-3 text-black break-inside-avoid"
                >
                  <div className="flex items-start justify-between gap-2">
                    <h3 className="line-clamp-2 text-sm leading-tight font-bold uppercase">
                      {prod.nombre}
                    </h3>
                    {mainPromo && (
                      <span className="shrink-0 rounded bg-black px-1.5 py-0.5 text-[10px] font-bold text-white uppercase">
                        {promoShortBadge(mainPromo)}
                      </span>
                    )}
                  </div>

                  <div className="flex items-baseline justify-between gap-2 border-t border-black/20 pt-2">
                    <div className="font-mono text-2xl font-extrabold tracking-tight tabular-nums">
                      {formatCurrency(prod.precioVenta)}
                    </div>
                    <span className="text-[11px] font-medium text-neutral-600 uppercase">
                      / {prod.unidadMedida}
                    </span>
                  </div>

                  <div className="flex items-center justify-between gap-2 text-[10px] text-neutral-600">
                    <span className="font-mono">
                      {prod.plu
                        ? `PLU ${prod.plu}`
                        : prod.sku
                          ? `SKU ${prod.sku}`
                          : `#${prod.id}`}
                    </span>
                    {promos.length > 1 && (
                      <span>+{promos.length - 1} promo más</span>
                    )}
                    <span>{generatedAt.split(",")[0]}</span>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </div>
    </Modal>
  );
};
