import { Ban, Download, Eye, Undo2 } from "lucide-react";
import { useState } from "react";
import { Can } from "@/features/auth";
import { useConfiguracionQuery } from "@/features/configuracion";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { exportToCsv } from "@/shared/utils/csvExport";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { AnularVentaModal } from "../components/AnularVentaModal";
import { DetalleVentaModal } from "../components/DetalleVentaModal";
import { DevolucionModal } from "../components/DevolucionModal";
import { useVentasRangoQuery } from "../hooks/useVentas";
import type { VentaResponse } from "../types/ventas.types";

const toIsoRange = (desdeDate: string, hastaDate: string) => ({
  desde: new Date(`${desdeDate}T00:00:00`).toISOString(),
  hasta: new Date(`${hastaDate}T23:59:59.999`).toISOString(),
});

export const VentasHistorialPage = () => {
  const today = new Date().toISOString().slice(0, 10);
  const [desdeDate, setDesdeDate] = useState(today);
  const [hastaDate, setHastaDate] = useState(today);
  const [detailId, setDetailId] = useState<number | null>(null);
  const [anularTarget, setAnularTarget] = useState<VentaResponse | null>(null);
  const [devolucionId, setDevolucionId] = useState<number | null>(null);

  const range = toIsoRange(desdeDate, hastaDate);
  const { data: configuracion } = useConfiguracionQuery();
  const { data: ventas = [], isLoading } = useVentasRangoQuery(
    range.desde,
    range.hasta,
  );

  const columns: readonly ColumnDef<VentaResponse>[] = [
    {
      key: "id",
      header: "Ticket",
      cell: (row) => <span className="font-mono text-xs">#{row.id}</span>,
    },
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha, configuracion?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "caja",
      header: "Caja / Cajero",
      cell: (row) => (
        <div className="flex flex-col text-xs">
          <span className="font-medium text-foreground">
            {row.cajaNombre ?? `Sesión #${row.sesionCajaId}`}
          </span>
          <span className="text-muted-foreground">{row.usuarioNombre}</span>
        </div>
      ),
    },
    {
      key: "cliente",
      header: "Cliente",
      cell: (row) => row.clienteNombre ?? "Consumidor final",
    },
    {
      key: "total",
      header: "Total",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.total),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <StatusBadge
          active={row.estado === "CONFIRMADA"}
          activeLabel="CONFIRMADA"
          inactiveLabel="ANULADA"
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
            aria-label={`Ver venta ${row.id}`}
            onClick={() => setDetailId(row.id)}
          >
            <Eye />
          </Button>
          {row.estado === "CONFIRMADA" && (
            <>
              <Can permission="devoluciones:crear">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Devolución venta ${row.id}`}
                  onClick={() => setDevolucionId(row.id)}
                >
                  <Undo2 />
                </Button>
              </Can>
              <Can permission="ventas:anular">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Anular venta ${row.id}`}
                  onClick={() => setAnularTarget(row)}
                >
                  <Ban />
                </Button>
              </Can>
            </>
          )}
        </div>
      ),
    },
  ];

  const handleExportCsv = () => {
    exportToCsv(
      `ventas-${desdeDate}-a-${hastaDate}.csv`,
      [
        { header: "Ticket", value: (r) => r.id },
        {
          header: "Fecha",
          value: (r) => formatDateTime(r.fecha, configuracion?.zonaHoraria),
        },
        {
          header: "Caja",
          value: (r) => r.cajaNombre ?? `Sesión #${r.sesionCajaId}`,
        },
        { header: "Cajero", value: (r) => r.usuarioNombre },
        { header: "Cliente", value: (r) => r.clienteNombre ?? "Consumidor final" },
        { header: "Total", value: (r) => r.total },
        { header: "Estado", value: (r) => r.estado },
      ],
      ventas,
    );
  };

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Historial de ventas"
        description="Consultá ventas por fecha, reimprimí tickets y gestioná devoluciones o anulaciones."
        actions={
          <Can permission="ventas:ver">
            <Button
              variant="outline"
              size="sm"
              disabled={ventas.length === 0}
              onClick={handleExportCsv}
            >
              <Download />
              Exportar CSV
            </Button>
          </Can>
        }
      />

      <FilterBar>
        <FormField htmlFor="ventas-desde" label="Desde">
          <Input
            id="ventas-desde"
            type="date"
            value={desdeDate}
            onChange={(event) => setDesdeDate(event.target.value)}
          />
        </FormField>
        <FormField htmlFor="ventas-hasta" label="Hasta">
          <Input
            id="ventas-hasta"
            type="date"
            value={hastaDate}
            onChange={(event) => setHastaDate(event.target.value)}
          />
        </FormField>
      </FilterBar>

      <DataTable
        data={ventas}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron ventas en el rango seleccionado."
      />

      <DetalleVentaModal ventaId={detailId} onClose={() => setDetailId(null)} />
      <AnularVentaModal venta={anularTarget} onClose={() => setAnularTarget(null)} />
      <DevolucionModal ventaId={devolucionId} onClose={() => setDevolucionId(null)} />
    </section>
  );
};
