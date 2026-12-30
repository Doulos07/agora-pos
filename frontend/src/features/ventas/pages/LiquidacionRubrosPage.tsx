import { Download } from "lucide-react";
import { useState } from "react";
import { Can } from "@/features/auth";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatCard } from "@/shared/components/StatCard";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { exportToCsv } from "@/shared/utils/csvExport";
import { formatCurrency, formatPercent } from "@/shared/utils/formatters";
import {
  LiquidacionCharts,
  type VistaReporteModo,
} from "../components/LiquidacionCharts";
import { useLiquidacionRubrosQuery } from "../hooks/useVentas";
import type { LiquidacionRubroItemResponse } from "../types/ventas.types";

const getDefaultDates = () => {
  const today = new Date();
  const firstDay = new Date(today.getFullYear(), today.getMonth(), 1);
  return {
    desde: firstDay.toISOString().slice(0, 10),
    hasta: today.toISOString().slice(0, 10),
  };
};

export const LiquidacionRubrosPage = () => {
  const defaults = getDefaultDates();
  const [modo, setModo] = useState<VistaReporteModo>("simple");
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const { data, isLoading } = useLiquidacionRubrosQuery(desde, hasta);

  const isSimple = modo === "simple";
  const totalBrutas = data?.totalVentasBrutas ?? 0;
  const totalDevoluciones = data?.totalDevoluciones ?? 0;
  const totalNetas = data?.totalVentasNetas ?? 0;
  const totalCmv = data?.totalCmvNeto ?? 0;
  const totalMargen = data?.totalMargenBruto ?? 0;
  const margenGlobalRatio = totalNetas > 0 ? totalMargen / totalNetas : 0;

  const columns: readonly ColumnDef<LiquidacionRubroItemResponse>[] = [
    {
      key: "rubro",
      header: "Rubro",
      sortValue: (row) => row.rubroNombre,
      cell: (row) => <span className="font-medium">{row.rubroNombre}</span>,
    },
    {
      key: "brutas",
      header: isSimple ? "Vendido" : "Ventas brutas",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.ventasBrutas,
      cell: (row) => formatCurrency(row.ventasBrutas),
    },
    {
      key: "dev",
      header: isSimple ? "Devuelto" : "Devoluciones",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.devoluciones,
      cell: (row) => formatCurrency(row.devoluciones),
    },
    {
      key: "netas",
      header: isSimple ? "Ingreso real" : "Ventas netas",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      sortValue: (row) => row.ventasNetas,
      cell: (row) => formatCurrency(row.ventasNetas),
    },
    {
      key: "cmv",
      header: isSimple ? "Costo mercadería" : "CMV neto",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.cmvNeto,
      cell: (row) => formatCurrency(row.cmvNeto),
    },
    {
      key: "margen",
      header: isSimple ? "Ganancia estimada" : "Margen bruto",
      headerClassName: "text-right",
      className: "text-right font-mono font-semibold tabular-nums",
      sortValue: (row) => row.margenBruto,
      cell: (row) => formatCurrency(row.margenBruto),
    },
    {
      key: "margenPct",
      header: isSimple ? "% Ganancia" : "Margen %",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) =>
        row.ventasNetas > 0 ? row.margenBruto / row.ventasNetas : 0,
      cell: (row) => {
        const ratio =
          row.ventasNetas > 0 ? row.margenBruto / row.ventasNetas : 0;
        return (
          <Badge variant={ratio < 0 ? "destructive" : ratio > 0 ? "success" : "secondary"}>
            {formatPercent(ratio)}
          </Badge>
        );
      },
    },
  ];

  const handleExportCsv = () => {
    exportToCsv(
      `liquidacion-rubros-${desde}-a-${hasta}.csv`,
      [
        { header: "Rubro", value: (r) => r.rubroNombre },
        { header: "Ventas brutas", value: (r) => r.ventasBrutas },
        { header: "Devoluciones", value: (r) => r.devoluciones },
        { header: "Ventas netas", value: (r) => r.ventasNetas },
        { header: "CMV neto", value: (r) => r.cmvNeto },
        { header: "Margen bruto", value: (r) => r.margenBruto },
        {
          header: "Margen %",
          value: (r) =>
            r.ventasNetas > 0
              ? ((r.margenBruto / r.ventasNetas) * 100).toFixed(1)
              : "0.0",
        },
      ],
      data?.rubros ?? [],
    );
  };

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Resumen de ventas por rubro"
        description={
          isSimple
            ? "Cuánto vendiste, cuánto devolvieron y qué ganancia estimada quedó en cada rubro."
            : "Ventas brutas, devoluciones, ventas netas, CMV neto y margen bruto por rubro."
        }
        actions={
          <>
            <Can anyPermission={["contabilidad:gestionar", "cajas:auditar"]}>
              <Button
                variant="outline"
                size="sm"
                disabled={(data?.rubros.length ?? 0) === 0}
                onClick={handleExportCsv}
              >
                <Download />
                Exportar CSV
              </Button>
            </Can>
            <div
              role="group"
              aria-label="Modo de visualización"
              className="flex gap-1 rounded-lg bg-muted p-1"
            >
              <Button
                type="button"
                size="sm"
                variant={isSimple ? "default" : "ghost"}
                onClick={() => setModo("simple")}
              >
                Simple
              </Button>
              <Button
                type="button"
                size="sm"
                variant={!isSimple ? "default" : "ghost"}
                onClick={() => setModo("contable")}
              >
                Contable
              </Button>
            </div>
          </>
        }
      />

      <FilterBar>
        <FormField htmlFor="liq-desde" label="Desde">
          <Input
            id="liq-desde"
            type="date"
            value={desde}
            onChange={(event) => setDesde(event.target.value)}
          />
        </FormField>
        <FormField htmlFor="liq-hasta" label="Hasta">
          <Input
            id="liq-hasta"
            type="date"
            value={hasta}
            onChange={(event) => setHasta(event.target.value)}
          />
        </FormField>
      </FilterBar>

      {isSimple && totalBrutas > 0 && (
        <p className="rounded-lg border border-border bg-card px-4 py-3 text-sm text-muted-foreground">
          De <strong className="text-foreground">{formatCurrency(totalBrutas)}</strong> vendidos,{" "}
          {totalDevoluciones > 0 ? (
            <>
              se devolvieron{" "}
              <strong className="text-foreground">{formatCurrency(totalDevoluciones)}</strong>,{" "}
            </>
          ) : (
            "no hubo devoluciones, "
          )}
          la mercadería costó{" "}
          <strong className="text-foreground">{formatCurrency(totalCmv)}</strong> y te
          quedaron{" "}
          <strong className="text-emerald-600 dark:text-emerald-400">
            {formatCurrency(totalMargen)} ({formatPercent(margenGlobalRatio)})
          </strong>{" "}
          de ganancia estimada.
        </p>
      )}

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
        <StatCard
          label={isSimple ? "Vendido" : "Ventas brutas"}
          value={formatCurrency(totalBrutas)}
        />
        <StatCard
          label={isSimple ? "Devuelto" : "Devoluciones"}
          value={formatCurrency(totalDevoluciones)}
        />
        <StatCard
          label={isSimple ? "Ingreso real" : "Ventas netas"}
          value={formatCurrency(totalNetas)}
        />
        <StatCard
          label={isSimple ? "Costo mercadería" : "CMV neto"}
          value={formatCurrency(totalCmv)}
        />
        <StatCard
          label={isSimple ? "Ganancia estimada" : "Margen bruto"}
          value={formatCurrency(totalMargen)}
          footer={
            <span className="text-xs text-muted-foreground">
              {totalNetas > 0
                ? `${formatPercent(margenGlobalRatio)} sobre ingreso real`
                : "Sin ventas en el período"}
            </span>
          }
        />
      </div>

      <LiquidacionCharts
        rubros={data?.rubros ?? []}
        totalVentasNetas={totalNetas}
        modo={modo}
      />

      <DataTable
        data={data?.rubros ?? []}
        columns={columns}
        getRowKey={(row) => row.rubroId}
        loading={isLoading}
        searchPlaceholder="Buscar rubro..."
        searchText={(row) => row.rubroNombre}
        emptyMessage="Sin ventas registradas en el período."
      />
    </section>
  );
};
