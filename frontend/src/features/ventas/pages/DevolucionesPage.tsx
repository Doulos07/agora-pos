import { Download, Eye } from "lucide-react";
import { useMemo, useState } from "react";
import { useConfiguracionQuery } from "@/features/configuracion";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatCard } from "@/shared/components/StatCard";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { exportToCsv } from "@/shared/utils/csvExport";
import {
  formatCurrency,
  formatDateTime,
  formatPercent,
} from "@/shared/utils/formatters";
import { DetalleVentaModal } from "../components/DetalleVentaModal";
import { useDevolucionesRangoQuery } from "../hooks/useVentas";
import type { DevolucionResponse } from "../types/ventas.types";

const getDefaultDates = () => {
  const today = new Date();
  const from = new Date(today);
  from.setDate(today.getDate() - 29);
  return {
    desde: from.toISOString().slice(0, 10),
    hasta: today.toISOString().slice(0, 10),
  };
};

export const DevolucionesPage = () => {
  const defaults = getDefaultDates();
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const [detailVentaId, setDetailVentaId] = useState<number | null>(null);

  const { data: configuracion } = useConfiguracionQuery();
  const { data: devoluciones = [], isLoading } = useDevolucionesRangoQuery(
    desde,
    hasta,
  );

  const stats = useMemo(() => {
    const totalMonto = devoluciones.reduce((sum, d) => sum + d.total, 0);
    let totalItems = 0;
    let itemsSinReingreso = 0;

    for (const dev of devoluciones) {
      for (const item of dev.items) {
        totalItems += 1;
        if (!item.reingresaStock) itemsSinReingreso += 1;
      }
    }

    return {
      totalMonto,
      totalItems,
      itemsSinReingreso,
      promedio: devoluciones.length > 0 ? totalMonto / devoluciones.length : 0,
      pctPerdida: totalItems > 0 ? itemsSinReingreso / totalItems : 0,
    };
  }, [devoluciones]);

  const handleExportCsv = () => {
    exportToCsv(
      `devoluciones-${desde}-a-${hasta}.csv`,
      [
        { header: "Devolución", value: (r) => r.id },
        { header: "Venta", value: (r) => r.ventaId },
        {
          header: "Fecha",
          value: (r) => formatDateTime(r.fecha, configuracion?.zonaHoraria),
        },
        { header: "Motivo", value: (r) => r.motivo },
        { header: "Medio reintegro", value: (r) => r.medioPagoNombre },
        { header: "Ítems", value: (r) => r.items.length },
        {
          header: "Ítems sin reingreso",
          value: (r) => r.items.filter((i) => !i.reingresaStock).length,
        },
        { header: "Total", value: (r) => r.total },
        { header: "Usuario", value: (r) => r.usuarioNombre },
      ],
      devoluciones,
    );
  };

  const columns: readonly ColumnDef<DevolucionResponse>[] = [
    {
      key: "id",
      header: "Devolución",
      sortValue: (row) => row.id,
      cell: (row) => (
        <div className="flex flex-col font-mono text-xs">
          <span className="font-medium">#{row.id}</span>
          <span className="text-muted-foreground">Venta #{row.ventaId}</span>
        </div>
      ),
    },
    {
      key: "fecha",
      header: "Fecha",
      sortValue: (row) => row.fecha,
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha, configuracion?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "motivo",
      header: "Motivo",
      sortValue: (row) => row.motivo,
      cell: (row) => <span className="font-medium">{row.motivo}</span>,
    },
    {
      key: "stock",
      header: "Stock",
      cell: (row) => {
        const sinReingreso = row.items.filter((i) => !i.reingresaStock).length;
        if (sinReingreso === 0) {
          return <Badge variant="success">Reingresó</Badge>;
        }
        if (sinReingreso === row.items.length) {
          return <Badge variant="destructive">Pérdida</Badge>;
        }
        return <Badge variant="warning">Parcial</Badge>;
      },
    },
    {
      key: "medio",
      header: "Medio",
      sortValue: (row) => row.medioPagoNombre,
      cell: (row) => row.medioPagoNombre,
    },
    {
      key: "usuario",
      header: "Usuario",
      sortValue: (row) => row.usuarioNombre,
      cell: (row) => row.usuarioNombre,
    },
    {
      key: "total",
      header: "Total",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      sortValue: (row) => row.total,
      cell: (row) => formatCurrency(row.total),
    },
    {
      key: "acciones",
      header: "Venta",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Ver venta ${row.ventaId}`}
          onClick={() => setDetailVentaId(row.ventaId)}
        >
          <Eye />
        </Button>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Devoluciones"
        description="Seguimiento de reintegros, detalle de motivos y productos que no pudieron volver al stock."
        actions={
          <Button
            variant="outline"
            size="sm"
            disabled={devoluciones.length === 0}
            onClick={handleExportCsv}
          >
            <Download />
            Exportar CSV
          </Button>
        }
      />

      <FilterBar>
        <FormField htmlFor="dev-desde" label="Desde">
          <Input
            id="dev-desde"
            type="date"
            value={desde}
            onChange={(event) => setDesde(event.target.value)}
          />
        </FormField>
        <FormField htmlFor="dev-hasta" label="Hasta">
          <Input
            id="dev-hasta"
            type="date"
            value={hasta}
            onChange={(event) => setHasta(event.target.value)}
          />
        </FormField>
      </FilterBar>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total devuelto"
          value={formatCurrency(stats.totalMonto)}
        />
        <StatCard label="Devoluciones" value={devoluciones.length} />
        <StatCard
          label="Reintegro promedio"
          value={formatCurrency(stats.promedio)}
        />
        <StatCard
          label="Ítems sin reingreso"
          value={`${stats.itemsSinReingreso} / ${stats.totalItems}`}
          footer={
            <span className="text-xs text-muted-foreground">
              {formatPercent(stats.pctPerdida)} como pérdida
            </span>
          }
        />
      </div>

      <DataTable
        data={devoluciones}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        searchPlaceholder="Buscar por motivo, medio, usuario o ticket..."
        searchText={(row) =>
          `${row.id} ${row.ventaId} ${row.motivo} ${row.medioPagoNombre} ${row.usuarioNombre}`
        }
        emptyMessage="No hay devoluciones registradas en el período."
      />

      <DetalleVentaModal
        ventaId={detailVentaId}
        onClose={() => setDetailVentaId(null)}
      />
    </section>
  );
};
