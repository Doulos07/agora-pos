import { Download } from "lucide-react";
import { useState } from "react";
import { useConfiguracionQuery } from "@/features/configuracion";
import type { CuentaFondoResponse } from "@/features/contabilidad";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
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
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useMovimientosFondoQuery } from "../hooks/useCajas";
import { TIPOS_MOVIMIENTO_FONDO } from "../schemas/cajas.schema";
import type {
  MovimientoFondoResponse,
  TipoMovimientoFondo,
} from "../types/cajas.types";

const getDefaultDates = () => {
  const today = new Date();
  const from = new Date(today);
  from.setDate(today.getDate() - 29);
  return {
    desde: from.toISOString().slice(0, 10),
    hasta: today.toISOString().slice(0, 10),
  };
};

interface MovimientosFondoHistorialProps {
  fondos: readonly CuentaFondoResponse[];
  canSeeContrapartida: boolean;
}

export const MovimientosFondoHistorial = ({
  fondos,
  canSeeContrapartida,
}: MovimientosFondoHistorialProps) => {
  const defaults = getDefaultDates();
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const [tipo, setTipo] = useState<TipoMovimientoFondo | "">("");
  const [cuentaFondoId, setCuentaFondoId] = useState("");

  const { data: configuracion } = useConfiguracionQuery();
  const { data: movimientos = [], isLoading } = useMovimientosFondoQuery({
    desde,
    hasta,
    tipo: tipo || undefined,
    cuentaFondoId: cuentaFondoId ? Number(cuentaFondoId) : undefined,
  });

  const handleExportCsv = () => {
    exportToCsv(
      `movimientos-fondo-${desde}-a-${hasta}.csv`,
      [
        { header: "ID", value: (r) => r.id },
        {
          header: "Fecha",
          value: (r) => formatDateTime(r.fecha, configuracion?.zonaHoraria),
        },
        { header: "Tipo", value: (r) => r.tipo },
        { header: "Origen", value: (r) => r.cuentaOrigenNombre ?? "" },
        { header: "Destino", value: (r) => r.cuentaDestinoNombre ?? "" },
        ...(canSeeContrapartida
          ? [
              {
                header: "Contrapartida",
                value: (r: MovimientoFondoResponse) =>
                  r.cuentaContableContrapartidaNombre
                    ? `${r.cuentaContableContrapartidaCodigo ?? ""} ${r.cuentaContableContrapartidaNombre}`.trim()
                    : "",
              },
            ]
          : []),
        { header: "Monto", value: (r) => r.monto },
        { header: "Motivo", value: (r) => r.motivo },
        { header: "Usuario", value: (r) => r.usuarioNombre },
      ],
      movimientos,
    );
  };

  const columns: readonly ColumnDef<MovimientoFondoResponse>[] = [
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
      key: "tipo",
      header: "Tipo",
      sortValue: (row) => row.tipo,
      cell: (row) => <Badge variant="outline">{row.tipo}</Badge>,
    },
    {
      key: "cuentas",
      header: "Origen → Destino",
      cell: (row) => (
        <div className="flex flex-col text-xs">
          <span>
            {row.cuentaOrigenNombre ?? "—"} → {row.cuentaDestinoNombre ?? "—"}
          </span>
          {canSeeContrapartida && row.cuentaContableContrapartidaNombre && (
            <span className="text-muted-foreground">
              {row.cuentaContableContrapartidaCodigo} —{" "}
              {row.cuentaContableContrapartidaNombre}
            </span>
          )}
        </div>
      ),
    },
    {
      key: "motivo",
      header: "Motivo",
      sortValue: (row) => row.motivo,
      cell: (row) => row.motivo,
    },
    {
      key: "usuario",
      header: "Usuario",
      sortValue: (row) => row.usuarioNombre,
      cell: (row) => row.usuarioNombre,
    },
    {
      key: "monto",
      header: "Monto",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      sortValue: (row) => row.monto,
      cell: (row) => formatCurrency(row.monto),
    },
  ];

  return (
    <Card>
      <CardHeader className="flex flex-row flex-wrap items-start justify-between gap-2">
        <div>
          <CardTitle>Historial de movimientos</CardTitle>
          <CardDescription>
            Consultá transferencias y movimientos registrados en el período.
          </CardDescription>
        </div>
        <Button
          variant="outline"
          size="sm"
          disabled={movimientos.length === 0}
          onClick={handleExportCsv}
        >
          <Download />
          Exportar CSV
        </Button>
      </CardHeader>
      <CardContent className="flex flex-col gap-4">
        <FilterBar>
          <FormField htmlFor="mf-hist-desde" label="Desde">
            <Input
              id="mf-hist-desde"
              type="date"
              value={desde}
              onChange={(event) => setDesde(event.target.value)}
            />
          </FormField>
          <FormField htmlFor="mf-hist-hasta" label="Hasta">
            <Input
              id="mf-hist-hasta"
              type="date"
              value={hasta}
              onChange={(event) => setHasta(event.target.value)}
            />
          </FormField>
          <FormField htmlFor="mf-hist-tipo" label="Tipo">
            <Select
              id="mf-hist-tipo"
              value={tipo}
              onChange={(event) =>
                setTipo(event.target.value as TipoMovimientoFondo | "")
              }
            >
              <option value="">Todos</option>
              {TIPOS_MOVIMIENTO_FONDO.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </Select>
          </FormField>
          <FormField htmlFor="mf-hist-fondo" label="Fondo">
            <Select
              id="mf-hist-fondo"
              value={cuentaFondoId}
              onChange={(event) => setCuentaFondoId(event.target.value)}
            >
              <option value="">Todos</option>
              {fondos.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.nombre}
                </option>
              ))}
            </Select>
          </FormField>
        </FilterBar>

        <DataTable
          data={movimientos}
          columns={columns}
          getRowKey={(row) => row.id}
          loading={isLoading}
          searchPlaceholder="Buscar por motivo, cuenta o usuario..."
          searchText={(row) =>
            `${row.tipo} ${row.motivo} ${row.cuentaOrigenNombre ?? ""} ${row.cuentaDestinoNombre ?? ""} ${row.usuarioNombre}`
          }
          emptyMessage="No se encontraron movimientos en el período."
        />
      </CardContent>
    </Card>
  );
};
