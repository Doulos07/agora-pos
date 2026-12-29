import { useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { Input, Label } from "@/shared/components/ui/input";
import { formatCurrency } from "@/shared/utils/formatters";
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
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const { data, isLoading } = useLiquidacionRubrosQuery(desde, hasta);

  const columns: readonly ColumnDef<LiquidacionRubroItemResponse>[] = [
    { key: "rubro", header: "Rubro", cell: (row) => row.rubroNombre },
    {
      key: "brutas",
      header: "Ventas brutas",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.ventasBrutas),
    },
    {
      key: "dev",
      header: "Devoluciones",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.devoluciones),
    },
    {
      key: "netas",
      header: "Ventas netas",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.ventasNetas),
    },
    {
      key: "cmv",
      header: "CMV neto",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.cmvNeto),
    },
    {
      key: "margen",
      header: "Margen bruto",
      headerClassName: "text-right",
      className: "text-right font-mono font-semibold tabular-nums",
      cell: (row) => formatCurrency(row.margenBruto),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Liquidación por rubros"
        description="Ventas netas, devoluciones, CMV y margen bruto por rubro."
      />

      <div className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-card p-4">
        <div className="flex flex-col gap-1">
          <Label htmlFor="liq-desde">Desde</Label>
          <Input
            id="liq-desde"
            type="date"
            value={desde}
            onChange={(event) => setDesde(event.target.value)}
          />
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="liq-hasta">Hasta</Label>
          <Input
            id="liq-hasta"
            type="date"
            value={hasta}
            onChange={(event) => setHasta(event.target.value)}
          />
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
        {[
          ["Ventas brutas", data?.totalVentasBrutas ?? 0],
          ["Devoluciones", data?.totalDevoluciones ?? 0],
          ["Ventas netas", data?.totalVentasNetas ?? 0],
          ["CMV neto", data?.totalCmvNeto ?? 0],
          ["Margen bruto", data?.totalMargenBruto ?? 0],
        ].map(([label, amount]) => (
          <Card key={String(label)}>
            <CardContent className="p-4">
              <div className="text-xs text-muted-foreground">{label}</div>
              <div className="font-mono text-lg font-semibold tabular-nums">
                {formatCurrency(Number(amount))}
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      <DataTable
        data={data?.rubros ?? []}
        columns={columns}
        getRowKey={(row) => row.rubroId}
        loading={isLoading}
        emptyMessage="Sin ventas registradas en el período."
      />

      {(data?.rubros.length ?? 0) > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Ventas netas vs. Margen bruto por rubro</CardTitle>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data?.rubros ?? []}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="rubroNombre" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip
                  formatter={(value) =>
                    formatCurrency(typeof value === "number" ? value : 0)
                  }
                />
                <Bar
                  dataKey="ventasNetas"
                  name="Ventas netas"
                  fill="var(--color-chart-2)"
                />
                <Bar
                  dataKey="margenBruto"
                  name="Margen bruto"
                  fill="var(--color-chart-4)"
                />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      )}
    </section>
  );
};
