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
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { formatCurrency } from "@/shared/utils/formatters";
import type {
  BalanceSumasSaldosResponse,
  SumaSaldoItemResponse,
} from "../types/contabilidad.types";

interface BalanceSumasSaldosTabProps {
  data?: BalanceSumasSaldosResponse;
  loading: boolean;
}

export const BalanceSumasSaldosTab = ({
  data,
  loading,
}: BalanceSumasSaldosTabProps) => {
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
      <DataTable
        data={data?.cuentas ?? []}
        columns={columns}
        getRowKey={(row) => row.cuentaContableId}
        loading={loading}
        searchPlaceholder="Buscar por código o cuenta..."
        searchText={(row) => `${row.codigo} ${row.nombre}`}
        emptyMessage="Sin movimientos en el período."
      />

      {(data?.cuentas.length ?? 0) > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Sumas Debe vs. Haber por cuenta</CardTitle>
          </CardHeader>
          <CardContent className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data?.cuentas ?? []}>
                <CartesianGrid strokeDasharray="3 3" />
                <XAxis dataKey="codigo" fontSize={12} />
                <YAxis fontSize={12} />
                <Tooltip
                  formatter={(value) =>
                    formatCurrency(typeof value === "number" ? value : 0)
                  }
                />
                <Bar dataKey="sumaDebe" name="Debe" fill="var(--color-chart-2)" />
                <Bar dataKey="sumaHaber" name="Haber" fill="var(--color-chart-4)" />
              </BarChart>
            </ResponsiveContainer>
          </CardContent>
        </Card>
      )}
    </div>
  );
};
