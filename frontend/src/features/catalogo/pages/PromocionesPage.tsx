import { Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can } from "@/features/auth";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { CrearPromocionModal } from "../components/CrearPromocionModal";
import {
  usePromocionesQuery,
  useTogglePromocionMutation,
} from "../hooks/useCatalogo";
import type { PromocionResponse } from "../types/catalogo.types";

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

export const PromocionesPage = () => {
  const [soloVigentes, setSoloVigentes] = useState(false);
  const [crearOpen, setCrearOpen] = useState(false);
  const { data: promociones = [], isLoading } = usePromocionesQuery(soloVigentes);
  const toggleMutation = useTogglePromocionMutation();

  const columns: readonly ColumnDef<PromocionResponse>[] = [
    {
      key: "nombre",
      header: "Promoción",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.categoriaNombre
              ? `Categoría: ${row.categoriaNombre}`
              : row.rubroNombre
                ? `Rubro: ${row.rubroNombre}`
                : `${row.productos.length} producto(s)`}
          </span>
        </div>
      ),
    },
    {
      key: "tipo",
      header: "Tipo / Regla",
      cell: (row) => (
        <div className="flex flex-col gap-0.5">
          <Badge variant="outline" className="self-start">
            {row.tipo}
          </Badge>
          <span className="text-xs text-muted-foreground">
            {resumenRegla(row)}
          </span>
        </div>
      ),
    },
    {
      key: "vigencia",
      header: "Vigencia",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {row.fechaInicio ? formatDateTime(row.fechaInicio) : "Sin inicio"} —{" "}
          {row.fechaFin ? formatDateTime(row.fechaFin) : "Sin fin"}
        </span>
      ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <StatusBadge
          active={row.activo}
          activeLabel="Activa"
          inactiveLabel="Inactiva"
        />
      ),
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Can permission="productos:gestionar">
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`}
            onClick={() => {
              toggleMutation.mutate(
                { id: row.id, activar: !row.activo },
                {
                  onSuccess: () =>
                    toast.success(
                      row.activo ? "Promoción desactivada" : "Promoción activada",
                    ),
                  onError: (error) => toastApiError(error),
                },
              );
            }}
          >
            {row.activo ? <PowerOff /> : <Power />}
          </Button>
        </Can>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Promociones"
        description="Reglas de descuento y combos evaluadas por el backend (RN-PRO-01 a RN-PRO-05)."
        actions={
          <>
            <label className="flex cursor-pointer items-center gap-2 text-sm text-muted-foreground">
              <input
                type="checkbox"
                checked={soloVigentes}
                onChange={(event) => setSoloVigentes(event.target.checked)}
                className="size-4 accent-primary"
              />
              Solo vigentes
            </label>
            <Can permission="productos:gestionar">
              <Button onClick={() => setCrearOpen(true)}>
                <Plus />
                Nueva promoción
              </Button>
            </Can>
          </>
        }
      />

      <DataTable
        data={promociones}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay promociones registradas."
      />

      <CrearPromocionModal open={crearOpen} onOpenChange={setCrearOpen} />
    </section>
  );
};
