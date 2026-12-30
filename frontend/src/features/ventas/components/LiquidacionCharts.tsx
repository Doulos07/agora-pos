import { useMemo } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import {
  formatCompactCurrency,
  formatCurrency,
  formatPercent,
} from "@/shared/utils/formatters";
import type { LiquidacionRubroItemResponse } from "../types/ventas.types";

export type VistaReporteModo = "simple" | "contable";

const PIE_COLORS = [
  "var(--color-chart-1)",
  "var(--color-chart-2)",
  "var(--color-chart-3)",
  "var(--color-chart-4)",
  "var(--color-chart-5)",
] as const;

interface LiquidacionChartsProps {
  rubros: readonly LiquidacionRubroItemResponse[];
  totalVentasNetas: number;
  modo: VistaReporteModo;
}

interface CustomTooltipProps {
  active?: boolean;
  payload?: ReadonlyArray<{ payload?: LiquidacionRubroItemResponse }>;
  modo: VistaReporteModo;
}

const RubroBarTooltip = ({ active, payload, modo }: CustomTooltipProps) => {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;

  const margenRatio =
    item.ventasNetas > 0 ? item.margenBruto / item.ventasNetas : 0;

  return (
    <div className="rounded-lg border border-border bg-popover p-3 text-xs text-popover-foreground shadow-md">
      <p className="mb-1.5 font-semibold">{item.rubroNombre}</p>
      <div className="flex flex-col gap-1 font-mono tabular-nums">
        <div className="flex justify-between gap-4">
          <span className="font-sans text-muted-foreground">
            {modo === "simple" ? "Vendido" : "Ventas brutas"}
          </span>
          <span>{formatCurrency(item.ventasBrutas)}</span>
        </div>
        {item.devoluciones > 0 && (
          <div className="flex justify-between gap-4">
            <span className="font-sans text-muted-foreground">
              {modo === "simple" ? "Devuelto" : "Devoluciones"}
            </span>
            <span className="text-destructive">
              -{formatCurrency(item.devoluciones)}
            </span>
          </div>
        )}
        <div className="flex justify-between gap-4 border-t border-border pt-1 font-medium">
          <span className="font-sans text-foreground">
            {modo === "simple" ? "Ingreso real" : "Ventas netas"}
          </span>
          <span>{formatCurrency(item.ventasNetas)}</span>
        </div>
        <div className="flex justify-between gap-4">
          <span className="flex items-center gap-1.5 font-sans text-muted-foreground">
            <span className="inline-block size-2 rounded-full bg-[var(--color-chart-1)]" />
            {modo === "simple" ? "Costo mercadería" : "CMV neto"}
          </span>
          <span>{formatCurrency(item.cmvNeto)}</span>
        </div>
        <div className="flex justify-between gap-4">
          <span className="flex items-center gap-1.5 font-sans text-muted-foreground">
            <span className="inline-block size-2 rounded-full bg-[var(--color-chart-2)]" />
            {modo === "simple" ? "Ganancia estimada" : "Margen bruto"}
          </span>
          <span className="font-semibold text-emerald-600 dark:text-emerald-400">
            {formatCurrency(item.margenBruto)} ({formatPercent(margenRatio)})
          </span>
        </div>
      </div>
    </div>
  );
};

const PieTooltip = ({
  active,
  payload,
  totalVentasNetas,
}: {
  active?: boolean;
  payload?: ReadonlyArray<{ payload?: LiquidacionRubroItemResponse }>;
  totalVentasNetas: number;
}) => {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;
  const share = totalVentasNetas > 0 ? item.ventasNetas / totalVentasNetas : 0;

  return (
    <div className="rounded-lg border border-border bg-popover p-2.5 text-xs text-popover-foreground shadow-md">
      <p className="font-semibold">{item.rubroNombre}</p>
      <p className="font-mono tabular-nums">
        {formatCurrency(item.ventasNetas)}{" "}
        <span className="font-sans text-muted-foreground">
          ({formatPercent(share)})
        </span>
      </p>
    </div>
  );
};

export const LiquidacionCharts = ({
  rubros,
  totalVentasNetas,
  modo,
}: LiquidacionChartsProps) => {
  const ordenados = useMemo(
    () => [...rubros].sort((a, b) => b.ventasNetas - a.ventasNetas),
    [rubros],
  );
  const rubrosPositivos = useMemo(
    () => ordenados.filter((r) => r.ventasNetas > 0),
    [ordenados],
  );
  const hayMargenNegativo = ordenados.some((r) => r.margenBruto < 0);

  if (ordenados.length === 0) return null;

  const labelCosto = modo === "simple" ? "Costo de mercadería" : "CMV neto";
  const labelGanancia = modo === "simple" ? "Ganancia estimada" : "Margen bruto";
  const labelVentas = modo === "simple" ? "Ingreso real" : "Ventas netas";

  return (
    <div className="grid grid-cols-1 gap-4 xl:grid-cols-3">
      <Card className="xl:col-span-2">
        <CardHeader>
          <CardTitle>
            {hayMargenNegativo
              ? `${labelVentas}, costo y resultado por rubro`
              : `Cómo se reparte cada peso vendido`}
          </CardTitle>
          <CardDescription>
            {hayMargenNegativo
              ? "Comparación ordenada de mayor a menor venta."
              : `${labelCosto} + ${labelGanancia} = ${labelVentas}.`}
          </CardDescription>
        </CardHeader>
        <CardContent className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              data={ordenados}
              margin={{ top: 8, right: 12, left: 4, bottom: 4 }}
            >
              <CartesianGrid
                vertical={false}
                strokeDasharray="3 3"
                stroke="var(--color-border)"
              />
              <XAxis
                dataKey="rubroNombre"
                fontSize={12}
                tickLine={false}
                axisLine={false}
                tick={{ fill: "var(--color-muted-foreground)" }}
              />
              <YAxis
                fontSize={12}
                width={76}
                tickLine={false}
                axisLine={false}
                tick={{ fill: "var(--color-muted-foreground)" }}
                tickFormatter={formatCompactCurrency}
              />
              <Tooltip
                cursor={{ fill: "var(--color-muted)", opacity: 0.4 }}
                content={<RubroBarTooltip modo={modo} />}
              />
              <Legend wrapperStyle={{ fontSize: 12, paddingTop: 8 }} />
              {hayMargenNegativo ? (
                <>
                  <Bar
                    dataKey="ventasNetas"
                    name={labelVentas}
                    fill="var(--color-chart-4)"
                    radius={[6, 6, 0, 0]}
                    maxBarSize={44}
                  />
                  <Bar
                    dataKey="cmvNeto"
                    name={labelCosto}
                    fill="var(--color-chart-1)"
                    radius={[6, 6, 0, 0]}
                    maxBarSize={44}
                  />
                  <Bar
                    dataKey="margenBruto"
                    name={labelGanancia}
                    fill="var(--color-chart-2)"
                    radius={[6, 6, 0, 0]}
                    maxBarSize={44}
                  />
                </>
              ) : (
                <>
                  <Bar
                    dataKey="cmvNeto"
                    name={labelCosto}
                    stackId="total"
                    fill="var(--color-chart-1)"
                    maxBarSize={56}
                  />
                  <Bar
                    dataKey="margenBruto"
                    name={labelGanancia}
                    stackId="total"
                    fill="var(--color-chart-2)"
                    radius={[6, 6, 0, 0]}
                    maxBarSize={56}
                  />
                </>
              )}
            </BarChart>
          </ResponsiveContainer>
        </CardContent>
      </Card>

      {rubrosPositivos.length > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Participación por rubro</CardTitle>
            <CardDescription>
              Qué parte del ingreso real aporta cada rubro.
            </CardDescription>
          </CardHeader>
          <CardContent className="flex flex-col gap-3">
            <div className="h-48">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={rubrosPositivos}
                    dataKey="ventasNetas"
                    nameKey="rubroNombre"
                    innerRadius="58%"
                    outerRadius="86%"
                    paddingAngle={2}
                  >
                    {rubrosPositivos.map((entry, idx) => (
                      <Cell
                        key={entry.rubroId}
                        fill={PIE_COLORS[idx % PIE_COLORS.length]}
                      />
                    ))}
                  </Pie>
                  <Tooltip
                    content={
                      <PieTooltip totalVentasNetas={totalVentasNetas} />
                    }
                  />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <ul className="flex flex-col gap-1.5 text-xs">
              {rubrosPositivos.map((entry, idx) => {
                const share =
                  totalVentasNetas > 0
                    ? entry.ventasNetas / totalVentasNetas
                    : 0;
                return (
                  <li
                    key={entry.rubroId}
                    className="flex items-center justify-between gap-2"
                  >
                    <span className="flex items-center gap-2 truncate">
                      <span
                        className="inline-block size-2.5 shrink-0 rounded-full"
                        style={{
                          backgroundColor: PIE_COLORS[idx % PIE_COLORS.length],
                        }}
                      />
                      <span className="truncate">{entry.rubroNombre}</span>
                    </span>
                    <span className="shrink-0 font-mono text-muted-foreground tabular-nums">
                      {formatPercent(share)}
                    </span>
                  </li>
                );
              })}
            </ul>
          </CardContent>
        </Card>
      )}
    </div>
  );
};
