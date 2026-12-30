import { Eye, Pencil, Plus, Power, PowerOff } from "lucide-react";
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
import { DetallePromocionModal } from "../components/DetallePromocionModal";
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

const resumenAlcance = (promo: PromocionResponse): string => {
  if (promo.categoriaNombre) return `Categoría: ${promo.categoriaNombre}`;
  if (promo.rubroNombre) return `Rubro: ${promo.rubroNombre}`;
  if (promo.productos.length === 0) return "Sin productos";
  const first = promo.productos[0]?.productoNombre ?? "";
  if (promo.productos.length === 1) return first;
  return `${first} + ${promo.productos.length - 1} más`;
};

export const PromocionesPage = () => {
  const [soloVigentes, setSoloVigentes] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<PromocionResponse | null>(null);
  const [detailTarget, setDetailTarget] = useState<PromocionResponse | null>(
    null,
  );

  const { data: promociones = [], isLoading } =
    usePromocionesQuery(soloVigentes);
  const toggleMutation = useTogglePromocionMutation();

  const columns: readonly ColumnDef<PromocionResponse>[] = [
    {
      key: "nombre",
      header: "Promoción",
      sortValue: (row) => row.nombre,
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {resumenAlcance(row)}
          </span>
        </div>
      ),
    },
    {
      key: "tipo",
      header: "Tipo / Regla",
      sortValue: (row) => row.tipo,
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
      sortValue: (row) => row.fechaInicio ?? "",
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
      sortValue: (row) => (row.activo ? 1 : 0),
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
        <div className="flex justify-end gap-1">
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={`Ver productos de ${row.nombre}`}
            onClick={() => setDetailTarget(row)}
          >
            <Eye />
          </Button>
          <Can permission="productos:gestionar">
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Editar ${row.nombre}`}
              onClick={() => {
                setEditing(row);
                setModalOpen(true);
              }}
            >
              <Pencil />
            </Button>
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={
                row.activo
                  ? `Desactivar ${row.nombre}`
                  : `Activar ${row.nombre}`
              }
              onClick={() => {
                toggleMutation.mutate(
                  { id: row.id, activar: !row.activo },
                  {
                    onSuccess: () =>
                      toast.success(
                        row.activo
                          ? "Promoción desactivada"
                          : "Promoción activada",
                      ),
                    onError: (error) => toastApiError(error),
                  },
                );
              }}
            >
              {row.activo ? <PowerOff /> : <Power />}
            </Button>
          </Can>
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Promociones"
        description="Reglas de descuento y combos evaluadas por el backend (con snapshot histórico en ventas)."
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
              <Button
                onClick={() => {
                  setEditing(null);
                  setModalOpen(true);
                }}
              >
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
        searchPlaceholder="Buscar por promoción, categoría, rubro o producto..."
        searchText={(row) =>
          [
            row.nombre,
            row.tipo,
            row.categoriaNombre ?? "",
            row.rubroNombre ?? "",
            ...row.productos.map((p) => p.productoNombre),
          ].join(" ")
        }
        emptyMessage="No hay promociones registradas."
      />

      <CrearPromocionModal
        open={modalOpen}
        onOpenChange={(open) => {
          setModalOpen(open);
          if (!open) setEditing(null);
        }}
        promocion={editing}
      />

      <DetallePromocionModal
        promocion={detailTarget}
        onClose={() => setDetailTarget(null)}
      />
    </section>
  );
};
