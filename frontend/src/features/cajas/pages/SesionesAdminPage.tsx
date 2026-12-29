import { useState } from "react";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { useCajasQuery, useSesionesAdminQuery } from "../hooks/useCajas";
import type {
  EstadoCaja,
  SesionCajaAdminResponse,
  SesionFiltros,
} from "../types/cajas.types";

export const SesionesAdminPage = () => {
  const [filtros, setFiltros] = useState<SesionFiltros>({});
  const { data: cajas = [] } = useCajasQuery();
  const { data: sesiones = [], isLoading } = useSesionesAdminQuery(filtros);

  const columns: readonly ColumnDef<SesionCajaAdminResponse>[] = [
    {
      key: "caja",
      header: "Caja",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.cajaNombre}</span>
          <span className="text-xs text-muted-foreground">
            Sesión #{row.id}
          </span>
        </div>
      ),
    },
    {
      key: "usuarios",
      header: "Apertura / Cierre",
      cell: (row) => (
        <div className="flex flex-col text-xs">
          <span>
            {row.usuarioApertura} · {formatDateTime(row.fechaApertura)}
          </span>
          {row.fechaCierre && (
            <span className="text-muted-foreground">
              {row.usuarioCierre ?? "—"} · {formatDateTime(row.fechaCierre)}
            </span>
          )}
        </div>
      ),
    },
    {
      key: "inicial",
      header: "Inicial",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.montoInicial),
    },
    {
      key: "esperado",
      header: "Esperado",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) =>
        row.efectivoEsperado !== null
          ? formatCurrency(row.efectivoEsperado)
          : "—",
    },
    {
      key: "declarado",
      header: "Declarado",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) =>
        row.efectivoDeclarado !== null
          ? formatCurrency(row.efectivoDeclarado)
          : "—",
    },
    {
      key: "diferencia",
      header: "Diferencia",
      headerClassName: "text-right",
      className: "text-right font-mono font-semibold tabular-nums",
      cell: (row) =>
        row.diferencia === null ? (
          "—"
        ) : (
          <Badge
            variant={
              row.diferencia === 0
                ? "success"
                : row.diferencia < 0
                  ? "destructive"
                  : "warning"
            }
          >
            {formatCurrency(row.diferencia)}
          </Badge>
        ),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.estado === "ABIERTA" ? "success" : "secondary"}>
          {row.estado}
        </Badge>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Auditoría de sesiones de caja"
        description="Historial completo con efectivo esperado, declarado y diferencia (cajas:auditar)."
      />

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-4">
        <div className="flex flex-col gap-1">
          <Label htmlFor="ses-caja">Caja</Label>
          <Select
            id="ses-caja"
            value={filtros.cajaId ?? ""}
            onChange={(event) =>
              setFiltros((prev) => ({
                ...prev,
                cajaId: event.target.value
                  ? Number(event.target.value)
                  : undefined,
              }))
            }
          >
            <option value="">Todas</option>
            {cajas.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombre}
              </option>
            ))}
          </Select>
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="ses-estado">Estado</Label>
          <Select
            id="ses-estado"
            value={filtros.estado ?? ""}
            onChange={(event) =>
              setFiltros((prev) => ({
                ...prev,
                estado: (event.target.value || undefined) as
                  | EstadoCaja
                  | undefined,
              }))
            }
          >
            <option value="">Todos</option>
            <option value="ABIERTA">ABIERTA</option>
            <option value="CERRADA">CERRADA</option>
          </Select>
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="ses-desde">Desde</Label>
          <Input
            id="ses-desde"
            type="date"
            value={filtros.desde ?? ""}
            onChange={(event) =>
              setFiltros((prev) => ({
                ...prev,
                desde: event.target.value || undefined,
              }))
            }
          />
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="ses-hasta">Hasta</Label>
          <Input
            id="ses-hasta"
            type="date"
            value={filtros.hasta ?? ""}
            onChange={(event) =>
              setFiltros((prev) => ({
                ...prev,
                hasta: event.target.value || undefined,
              }))
            }
          />
        </div>
      </div>

      <DataTable
        data={sesiones}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron sesiones de caja."
      />
    </section>
  );
};
