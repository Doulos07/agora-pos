import { Download, Eye } from "lucide-react";
import { useMemo, useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { useConfiguracionQuery } from "@/features/configuracion";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatCard } from "@/shared/components/StatCard";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { Input, Select } from "@/shared/components/ui/input";
import { exportToCsv } from "@/shared/utils/csvExport";
import { getDefaultDateRange } from "@/shared/utils/dateRange";
import {
  formatCompactCurrency,
  formatCurrency,
  formatDateTime,
  formatPercent,
} from "@/shared/utils/formatters";
import { DetalleVentaModal } from "../components/DetalleVentaModal";
import {
  MOTIVO_DEVOLUCION_LABELS,
  MOTIVO_DEVOLUCION_OPTIONS,
} from "../constants/motivosDevolucion";
import { useDevolucionesRangoQuery } from "../hooks/useVentas";
import type {
  DevolucionResponse,
  MotivoDevolucionCategoria,
} from "../types/ventas.types";

const CHART_COLORS = [
  "var(--color-chart-1)",
  "var(--color-chart-2)",
  "var(--color-chart-3)",
  "var(--color-chart-4)",
  "var(--color-chart-5)",
] as const;

const getDefaultDates = () => getDefaultDateRange(29);

export const DevolucionesPage = () => {
  const defaults = getDefaultDates();
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const [categoriaFiltro, setCategoriaFiltro] = useState<
    MotivoDevolucionCategoria | ""
  >("");
  const [detailVentaId, setDetailVentaId] = useState<number | null>(null);

  const { data: configuracion } = useConfiguracionQuery();
  const { data: devolucionesRaw = [], isLoading } = useDevolucionesRangoQuery(
    desde,
    hasta,
  );

  const devoluciones = useMemo(
    () =>
      categoriaFiltro
        ? devolucionesRaw.filter((d) => d.motivoCategoria === categoriaFiltro)
        : devolucionesRaw,
    [devolucionesRaw, categoriaFiltro],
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

  const impactoPorCategoria = useMemo(() => {
    const map = new Map<MotivoDevolucionCategoria, { total: number; cantidad: number }>();
    for (const dev of devoluciones) {
      const cat = dev.motivoCategoria ?? "OTRO";
      const prev = map.get(cat) ?? { total: 0, cantidad: 0 };
      map.set(cat, { total: prev.total + dev.total, cantidad: prev.cantidad + 1 });
    }
    return [...map.entries()]
      .map(([categoria, agg]) => ({
        categoria,
        label: MOTIVO_DEVOLUCION_LABELS[categoria],
        total: Number(agg.total.toFixed(2)),
        cantidad: agg.cantidad,
      }))
      .sort((a, b) => b.total - a.total);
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
        {
          header: "Categoría",
          value: (r) => MOTIVO_DEVOLUCION_LABELS[r.motivoCategoria ?? "OTRO"],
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
      key: "categoria",
      header: "Categoría",
      sortValue: (row) => MOTIVO_DEVOLUCION_LABELS[row.motivoCategoria ?? "OTRO"],
      cell: (row) => (
        <Badge variant="outline">
          {MOTIVO_DEVOLUCION_LABELS[row.motivoCategoria ?? "OTRO"]}
        </Badge>
      ),
    },
    {
      key: "motivo",
      header: "Detalle",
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
        description="Seguimiento de reintegros, impacto por categoría y productos que no pudieron volver al stock."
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
        <FormField htmlFor="dev-categoria" label="Categoría">
          <Select
            id="dev-categoria"
            value={categoriaFiltro}
            onChange={(event) =>
              setCategoriaFiltro(
                event.target.value as MotivoDevolucionCategoria | "",
              )
            }
          >
            <option value="">Todas las categorías</option>
            {MOTIVO_DEVOLUCION_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </Select>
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

      <Card>
        <CardHeader>
          <CardTitle>Impacto por categoría</CardTitle>
          <CardDescription>
            Monto reintegrado agrupado por causa normalizada.
          </CardDescription>
        </CardHeader>
        <CardContent className={impactoPorCategoria.length > 0 ? "h-60" : ""}>
          {impactoPorCategoria.length === 0 ? (
            <p className="py-6 text-center text-sm text-muted-foreground">
              Sin devoluciones en el período seleccionado.
            </p>
          ) : (
            <ResponsiveContainer width="100%" height="100%">
              <BarChart
                data={impactoPorCategoria}
                layout="vertical"
                margin={{ top: 4, right: 20, left: 12, bottom: 4 }}
              >
                <CartesianGrid
                  strokeDasharray="3 3"
                  className="stroke-border"
                  horizontal={false}
                />
                <XAxis
                  type="number"
                  tickFormatter={(v: number) => formatCompactCurrency(v)}
                  className="text-xs"
                />
                <YAxis
                  type="category"
                  dataKey="label"
                  width={120}
                  className="text-xs"
                />
                <Tooltip
                  formatter={(value: unknown) => [
                    formatCurrency(Number(value ?? 0)),
                    "Reintegrado",
                  ]}
                />
                <Bar dataKey="total" radius={[0, 4, 4, 0]}>
                  {impactoPorCategoria.map((entry, idx) => (
                    <Cell
                      key={entry.categoria}
                      fill={CHART_COLORS[idx % CHART_COLORS.length]}
                    />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          )}
        </CardContent>
      </Card>

      <DataTable
        data={devoluciones}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        searchPlaceholder="Buscar por categoría, detalle, medio, usuario o ticket..."
        searchText={(row) =>
          `${row.id} ${row.ventaId} ${MOTIVO_DEVOLUCION_LABELS[row.motivoCategoria ?? "OTRO"]} ${row.motivo} ${row.medioPagoNombre} ${row.usuarioNombre}`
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
