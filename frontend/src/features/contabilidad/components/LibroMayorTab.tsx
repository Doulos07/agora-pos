import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { StatCard } from "@/shared/components/StatCard";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import type {
  LibroMayorMovimientoResponse,
  LibroMayorResponse,
} from "../types/contabilidad.types";

interface LibroMayorTabProps {
  cuentaId: number | null;
  data?: LibroMayorResponse;
  loading: boolean;
}

export const LibroMayorTab = ({
  cuentaId,
  data,
  loading,
}: LibroMayorTabProps) => {
  if (!cuentaId) {
    return (
      <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
        Seleccioná una cuenta contable para consultar el Libro Mayor.
      </p>
    );
  }

  const columns: readonly ColumnDef<LibroMayorMovimientoResponse>[] = [
    {
      key: "fecha",
      header: "Fecha",
      sortValue: (row) => row.fecha,
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha, data?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "asiento",
      header: "Asiento",
      sortValue: (row) => row.asientoId,
      cell: (row) => <span className="font-mono text-xs">#{row.asientoId}</span>,
    },
    {
      key: "descripcion",
      header: "Descripción",
      sortValue: (row) => row.descripcion,
      cell: (row) => row.descripcion,
    },
    {
      key: "debe",
      header: "Debe",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.debe,
      cell: (row) => (row.debe > 0 ? formatCurrency(row.debe) : "—"),
    },
    {
      key: "haber",
      header: "Haber",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      sortValue: (row) => row.haber,
      cell: (row) => (row.haber > 0 ? formatCurrency(row.haber) : "—"),
    },
    {
      key: "saldo",
      header: "Saldo acum.",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      sortValue: (row) => row.saldoAcumulado,
      cell: (row) => formatCurrency(row.saldoAcumulado),
    },
  ];

  return (
    <div className="flex flex-col gap-4">
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-4">
        <StatCard
          label="Saldo anterior"
          value={formatCurrency(data?.saldoAnterior ?? 0)}
        />
        <StatCard label="Debe" value={formatCurrency(data?.totalDebe ?? 0)} />
        <StatCard label="Haber" value={formatCurrency(data?.totalHaber ?? 0)} />
        <StatCard
          label="Saldo final"
          value={formatCurrency(data?.saldoFinal ?? 0)}
        />
      </div>

      <DataTable
        data={data?.movimientos ?? []}
        columns={columns}
        getRowKey={(row) => `${row.asientoId}-${row.fecha}-${row.saldoAcumulado}`}
        loading={loading}
        searchPlaceholder="Buscar por descripción o #asiento..."
        searchText={(row) => `${row.asientoId} ${row.descripcion}`}
        emptyMessage="Sin movimientos en el período."
      />
    </div>
  );
};
