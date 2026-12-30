import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useProductosQuery } from "../hooks/useCatalogo";
import type { PromocionResponse } from "../types/catalogo.types";
import { ProductoThumb } from "./ProductoThumb";

interface DetallePromocionModalProps {
  promocion: PromocionResponse | null;
  onClose: () => void;
}

const resumenRegla = (promo: PromocionResponse): string => {
  switch (promo.tipo) {
    case "PORCENTAJE":
      return `${promo.porcentajeDescuento ?? 0}% OFF`;
    case "LLEVA_PAGA":
      return `Lleva ${promo.cantidadRequerida ?? 0} paga ${promo.cantidadPaga ?? 0}`;
    case "PRECIO_CANTIDAD":
      return `${promo.cantidadRequerida ?? 0} x ${formatCurrency(promo.precioPromocional ?? 0)}`;
    case "COMBO":
      return `Combo ${formatCurrency(promo.precioPromocional ?? 0)}`;
  }
};

export const DetallePromocionModal = ({
  promocion,
  onClose,
}: DetallePromocionModalProps) => {
  const esPorGrupo = Boolean(promocion?.categoriaId || promocion?.rubroId);
  const { data: productosGrupo = [], isLoading } = useProductosQuery(
    esPorGrupo && promocion
      ? {
          categoriaId: promocion.categoriaId ?? undefined,
          rubroId: promocion.rubroId ?? undefined,
          soloActivos: true,
        }
      : { soloActivos: true },
  );

  const alcanceTexto = promocion?.categoriaNombre
    ? `Categoría: ${promocion.categoriaNombre}`
    : promocion?.rubroNombre
      ? `Rubro: ${promocion.rubroNombre}`
      : "Productos específicos";

  return (
    <Modal
      open={Boolean(promocion)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={promocion?.nombre ?? "Detalle de promoción"}
      description={alcanceTexto}
      size="md"
    >
      {promocion && (
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap items-center gap-2 text-xs">
            <Badge variant="outline">{promocion.tipo}</Badge>
            <Badge variant="secondary">{resumenRegla(promocion)}</Badge>
            <StatusBadge
              active={promocion.activo}
              activeLabel="Activa"
              inactiveLabel="Inactiva"
            />
          </div>

          <p className="text-xs text-muted-foreground">
            Vigencia:{" "}
            {promocion.fechaInicio
              ? formatDateTime(promocion.fechaInicio)
              : "Sin inicio"}{" "}
            —{" "}
            {promocion.fechaFin
              ? formatDateTime(promocion.fechaFin)
              : "Sin fin"}
          </p>

          <div className="flex flex-col gap-2">
            <h3 className="text-sm font-semibold">
              Productos alcanzados{" "}
              <span className="font-normal text-muted-foreground">
                (
                {esPorGrupo
                  ? productosGrupo.length
                  : promocion.productos.length}
                )
              </span>
            </h3>

            {esPorGrupo ? (
              isLoading ? (
                <p className="text-sm text-muted-foreground">
                  Cargando productos...
                </p>
              ) : productosGrupo.length === 0 ? (
                <p className="rounded-lg border border-border bg-muted/20 p-3 text-sm text-muted-foreground">
                  No hay productos activos en este grupo.
                </p>
              ) : (
                <ul className="max-h-72 divide-y divide-border overflow-y-auto rounded-lg border border-border">
                  {productosGrupo.map((p) => (
                    <li
                      key={p.id}
                      className="flex items-center justify-between gap-3 px-3 py-2 text-sm"
                    >
                      <div className="flex min-w-0 items-center gap-2.5">
                        <ProductoThumb
                          nombre={p.nombre}
                          imagenUrl={p.imagenUrl}
                          categoriaNombre={p.categoriaNombre}
                        />
                        <span className="truncate font-medium">{p.nombre}</span>
                      </div>
                      <span className="shrink-0 font-mono text-xs text-muted-foreground">
                        {formatCurrency(p.precioVenta)}
                      </span>
                    </li>
                  ))}
                </ul>
              )
            ) : promocion.productos.length === 0 ? (
              <p className="rounded-lg border border-border bg-muted/20 p-3 text-sm text-muted-foreground">
                Sin productos asignados.
              </p>
            ) : (
              <ul className="max-h-72 divide-y divide-border overflow-y-auto rounded-lg border border-border">
                {promocion.productos.map((p) => (
                  <li
                    key={p.productoId}
                    className="flex items-center justify-between gap-3 px-3 py-2 text-sm"
                  >
                    <span className="font-medium">{p.productoNombre}</span>
                    {promocion.tipo === "COMBO" && (
                      <Badge variant="outline" className="font-mono">
                        x{p.cantidadRequerida}
                      </Badge>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </Modal>
  );
};
