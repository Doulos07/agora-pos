import { useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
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
  BalanceSumasSaldosResponse,
  SumaSaldoItemResponse,
} from "../types/contabilidad.types";
import { BalanceResumenVisual } from "./BalanceResumenVisual";

interface BalanceSumasSaldosTabProps {
  data?: BalanceSumasSaldosResponse;
  loading: boolean;
}

const BalanceBarTooltip = ({
  active,
  payload,
}: {
  active?: boolean;
  payload?: ReadonlyArray<{ payload?: SumaSaldoItemResponse }>;
}) => {
  const item = payload?.[0]?.payload;
  if (!active || !item) return null;

  return (
    <div className="rounded-lg border border-border bg-popover p-3 text-xs text-popover-foreground shadow-md">
      <p className="font-semibold">{item.nombre}</p>
      <p className="mb-1.5 font-mono text-[11px] text-muted-foreground">
        {item.codigo} · {item.tipo}
      </p>
      <div className="flex flex-col gap-1 font-mono tabular-nums">
        <div className="flex justify-between gap-4">
          <span className="font-sans text-muted-foreground">Suma Debe</span>
          <span>{formatCurrency(item.sumaDebe)}</span>
        </div>
        <div className="flex justify-between gap-4">
          <span className="font-sans text-muted-foreground">Suma Haber</span>
          <span>{formatCurrency(item.sumaHaber)}</span>
        </div>
      </div>
    </div>
  );
};

export const BalanceSumasSaldosTab = ({
  data,
  loading,
}: BalanceSumasSaldosTabProps) => {
  const [modo, setModo] = useState<"simple" | "contable">("simple");
  const cuentas = data?.cuentas ?? [];
  const totalDebe = data?.totalSumaDebe ?? 0;
  const totalHaber = data?.totalSumaHaber ?? 0;
  const cuadrado = Math.abs(totalDebe - totalHaber) < 0.01;

  const columns: readonly ColumnDef<SumaSaldoItemResponse>[] = [
    {
      key: "codigo",
      header: "Código",
      sortValue: (row) => row.codigo,
      cell: (row) => <span className="font-mono text-xs">{row.codigo}</span>,
    },
    {
      key: "nombre",
      header: "Cuenta",
      sortValue: (row) => row.nombre,
      cell: (row) => row.nombre,
    },
    {
      key: "sumaDebe",
      header: "Suma Debe",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.sumaDebe,
      cell: (row) => formatCurrency(row.sumaDebe),
    },
    {
      key: "sumaHaber",
      header: "Suma Haber",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.sumaHaber,
      cell: (row) => formatCurrency(row.sumaHaber),
    },
    {
      key: "deudor",
      header: "Saldo Deudor",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.saldoDeudor,
      cell: (row) => formatCurrency(row.saldoDeudor),
    },
    {
      key: "acreedor",
      header: "Saldo Acreedor",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.saldoAcreedor,
      cell: (row) => formatCurrency(row.saldoAcreedor),
    },
  ];

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div
          role="group"
          aria-label="Modo del balance"
          className="flex gap-1 rounded-lg bg-muted p-1"
        >
          <Button
            type="button"
            size="sm"
            variant={modo === "simple" ? "default" : "ghost"}
            onClick={() => setModo("simple")}
          >
            Resumen visual
          </Button>
          <Button
            type="button"
            size="sm"
            variant={modo === "contable" ? "default" : "ghost"}
            onClick={() => setModo("contable")}
          >
            Balance contable
          </Button>
        </div>

        {cuentas.length > 0 && modo === "contable" && (
          <div className="flex flex-wrap items-center gap-3 text-xs">
            <span className="font-mono tabular-nums text-muted-foreground">
              Debe: <strong className="text-foreground">{formatCurrency(totalDebe)}</strong>
            </span>
            <span className="font-mono tabular-nums text-muted-foreground">
              Haber: <strong className="text-foreground">{formatCurrency(totalHaber)}</strong>
            </span>
            <Badge variant={cuadrado ? "success" : "destructive"}>
              {cuadrado ? "Cuadrado" : "Diferencia"}
            </Badge>
          </div>
        )}
      </div>

      {modo === "simple" ? (
        loading ? (
          <p className="text-sm text-muted-foreground">Cargando resumen...</p>
        ) : (
          <BalanceResumenVisual cuentas={cuentas} />
        )
      ) : (
        <>
          <DataTable
            data={cuentas}
            columns={columns}
            getRowKey={(row) => row.cuentaContableId}
            loading={loading}
            searchPlaceholder="Buscar por código o cuenta..."
            searchText={(row) => `${row.codigo} ${row.nombre}`}
            emptyMessage="Sin movimientos en el período."
          />

          {cuentas.length > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Sumas Debe vs. Haber por cuenta</CardTitle>
                <CardDescription>
                  Comparación de movimientos acumulados por cuenta contable.
                </CardDescription>
              </CardHeader>
              <CardContent className="h-80">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart
                    data={cuentas}
                    margin={{ top: 8, right: 12, left: 4, bottom: 32 }}
                  >
                    <CartesianGrid
                      vertical={false}
                      strokeDasharray="3 3"
                      stroke="var(--color-border)"
                    />
                    <XAxis
                      dataKey="nombre"
                      fontSize={11}
                      interval={0}
                      angle={-25}
                      textAnchor="end"
                      tickLine={false}
                      axisLine={false}
                      tick={{ fill: "var(--color-muted-foreground)" }}
                      tickFormatter={(v: string) =>
                        v.length > 16 ? `${v.slice(0, 15)}…` : v
                      }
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
                      content={<BalanceBarTooltip />}
                    />
                    <Legend wrapperStyle={{ fontSize: 12, paddingTop: 12 }} />
                    <Bar
                      dataKey="sumaDebe"
                      name="Suma Debe"
                      fill="var(--color-chart-1)"
                      radius={[5, 5, 0, 0]}
                      maxBarSize={32}
                    />
                    <Bar
                      dataKey="sumaHaber"
                      name="Suma Haber"
                      fill="var(--color-chart-2)"
                      radius={[5, 5, 0, 0]}
                      maxBarSize={32}
                    />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>
          )}
        </>
      )}
    </div>
  );
};
