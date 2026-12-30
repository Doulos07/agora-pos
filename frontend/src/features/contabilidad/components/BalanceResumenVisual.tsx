import { useMemo } from "react";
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
import { StatCard } from "@/shared/components/StatCard";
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
} from "@/shared/utils/formatters";
import type {
  SumaSaldoItemResponse,
  TipoCuentaContable,
} from "../types/contabilidad.types";

const GRUPO_META: Record<
  TipoCuentaContable,
  { label: string; color: string; naturaleza: "deudor" | "acreedor" }
> = {
  ACTIVO: {
    label: "Lo que tenés",
    color: "var(--color-chart-1)",
    naturaleza: "deudor",
  },
  PASIVO: {
    label: "Lo que debés",
    color: "var(--color-chart-5)",
    naturaleza: "acreedor",
  },
  PATRIMONIO_NETO: {
    label: "Capital propio",
    color: "var(--color-chart-4)",
    naturaleza: "acreedor",
  },
  INGRESO: {
    label: "Ingresos",
    color: "var(--color-chart-2)",
    naturaleza: "acreedor",
  },
  EGRESO: {
    label: "Gastos y costos",
    color: "var(--color-chart-3)",
    naturaleza: "deudor",
  },
};

const saldoNatural = (item: SumaSaldoItemResponse): number => {
  const meta = GRUPO_META[item.tipo];
  return meta.naturaleza === "deudor"
    ? item.saldoDeudor - item.saldoAcreedor
    : item.saldoAcreedor - item.saldoDeudor;
};

interface CuentaResumenDatum {
  nombre: string;
  codigo: string;
  grupo: string;
  color: string;
  monto: number;
}

const GrupoTooltip = ({
  active,
  payload,
}: {
  active?: boolean;
  payload?: ReadonlyArray<{ payload?: { label: string; monto: number } }>;
}) => {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;
  return (
    <div className="rounded-lg border border-border bg-popover p-2.5 text-xs text-popover-foreground shadow-md">
      <p className="font-semibold">{item.label}</p>
      <p className="font-mono tabular-nums">{formatCurrency(item.monto)}</p>
    </div>
  );
};

const CuentaTooltip = ({
  active,
  payload,
}: {
  active?: boolean;
  payload?: ReadonlyArray<{ payload?: CuentaResumenDatum }>;
}) => {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;
  return (
    <div className="rounded-lg border border-border bg-popover p-2.5 text-xs text-popover-foreground shadow-md">
      <p className="font-semibold">{item.nombre}</p>
      <p className="text-muted-foreground">
        {item.grupo} · {item.codigo}
      </p>
      <p className="mt-1 font-mono font-medium tabular-nums">
        {formatCurrency(item.monto)}
      </p>
    </div>
  );
};

interface BalanceResumenVisualProps {
  cuentas: readonly SumaSaldoItemResponse[];
}

export const BalanceResumenVisual = ({ cuentas }: BalanceResumenVisualProps) => {
  const totales = useMemo(() => {
    const map: Record<TipoCuentaContable, number> = {
      ACTIVO: 0,
      PASIVO: 0,
      PATRIMONIO_NETO: 0,
      INGRESO: 0,
      EGRESO: 0,
    };
    for (const c of cuentas) {
      map[c.tipo] += saldoNatural(c);
    }
    return map;
  }, [cuentas]);

  const gruposData = useMemo(
    () =>
      (Object.keys(GRUPO_META) as TipoCuentaContable[]).map((tipo) => ({
        tipo,
        label: GRUPO_META[tipo].label,
        color: GRUPO_META[tipo].color,
        monto: Math.max(0, totales[tipo]),
      })),
    [totales],
  );

  const topCuentas = useMemo<CuentaResumenDatum[]>(
    () =>
      cuentas
        .map((c) => {
          const meta = GRUPO_META[c.tipo];
          return {
            nombre: c.nombre,
            codigo: c.codigo,
            grupo: meta.label,
            color: meta.color,
            monto: Math.abs(saldoNatural(c)),
          };
        })
        .filter((c) => c.monto > 0)
        .sort((a, b) => b.monto - a.monto)
        .slice(0, 8),
    [cuentas],
  );

  if (cuentas.length === 0) {
    return (
      <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
        Sin movimientos en el período seleccionado.
      </p>
    );
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Lo que tenés" value={formatCurrency(totales.ACTIVO)} />
        <StatCard label="Lo que debés" value={formatCurrency(totales.PASIVO)} />
        <StatCard label="Ingresos" value={formatCurrency(totales.INGRESO)} />
        <StatCard
          label="Gastos y costos"
          value={formatCurrency(totales.EGRESO)}
        />
      </div>

      <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
        <Card>
          <CardHeader>
            <CardTitle>Resumen general del período</CardTitle>
            <CardDescription>
              Saldos agrupados en categorías simples.
            </CardDescription>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart
                data={gruposData}
                margin={{ top: 8, right: 12, left: 4, bottom: 4 }}
              >
                <CartesianGrid
                  vertical={false}
                  strokeDasharray="3 3"
                  stroke="var(--color-border)"
                />
                <XAxis
                  dataKey="label"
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
                  content={<GrupoTooltip />}
                />
                <Bar dataKey="monto" radius={[6, 6, 0, 0]} maxBarSize={56}>
                  {gruposData.map((entry) => (
                    <Cell key={entry.tipo} fill={entry.color} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>

        {topCuentas.length > 0 && (
          <Card>
            <CardHeader>
              <CardTitle>Principales cuentas por saldo</CardTitle>
              <CardDescription>
                Las {topCuentas.length} cuentas con mayor movimiento acumulado.
              </CardDescription>
            </CardHeader>
            <CardContent className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart
                  data={topCuentas}
                  layout="vertical"
                  margin={{ top: 4, right: 16, left: 8, bottom: 4 }}
                >
                  <CartesianGrid
                    horizontal={false}
                    strokeDasharray="3 3"
                    stroke="var(--color-border)"
                  />
                  <XAxis
                    type="number"
                    fontSize={11}
                    tickLine={false}
                    axisLine={false}
                    tick={{ fill: "var(--color-muted-foreground)" }}
                    tickFormatter={formatCompactCurrency}
                  />
                  <YAxis
                    type="category"
                    dataKey="nombre"
                    width={140}
                    fontSize={12}
                    tickLine={false}
                    axisLine={false}
                    tick={{ fill: "var(--color-foreground)" }}
                    tickFormatter={(v: string) =>
                      v.length > 20 ? `${v.slice(0, 19)}…` : v
                    }
                  />
                  <Tooltip
                    cursor={{ fill: "var(--color-muted)", opacity: 0.4 }}
                    content={<CuentaTooltip />}
                  />
                  <Bar dataKey="monto" radius={[0, 6, 6, 0]} maxBarSize={26}>
                    {topCuentas.map((entry) => (
                      <Cell key={entry.codigo} fill={entry.color} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </CardContent>
          </Card>
        )}
      </div>
    </div>
  );
};
