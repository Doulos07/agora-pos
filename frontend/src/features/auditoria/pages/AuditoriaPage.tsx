import { Eye } from "lucide-react";
import { useState } from "react";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { formatDateTime } from "@/shared/utils/formatters";
import { DiffModal } from "../components/DiffModal";
import { useAuditoriaQuery } from "../hooks/useAuditoria";
import type {
  AccionAuditoria,
  AuditoriaEventoResponse,
  AuditoriaFiltros,
  EntidadAuditada,
} from "../types/auditoria.types";

const ENTIDADES: readonly EntidadAuditada[] = [
  "CLIENTE",
  "PROVEEDOR",
  "CONFIGURACION_LOCAL",
  "USUARIO",
  "MEDIO_PAGO",
];

const ACCIONES: readonly AccionAuditoria[] = [
  "CREAR",
  "ACTUALIZAR",
  "DESACTIVAR",
  "ACTIVAR",
];

const accionVariant = (
  accion: AccionAuditoria,
): "success" | "warning" | "destructive" | "secondary" => {
  switch (accion) {
    case "CREAR":
    case "ACTIVAR":
      return "success";
    case "ACTUALIZAR":
      return "warning";
    case "DESACTIVAR":
      return "destructive";
    default:
      return "secondary";
  }
};

export const AuditoriaPage = () => {
  const [filtros, setFiltros] = useState<AuditoriaFiltros>({ page: 0, size: 50 });
  const [selected, setSelected] = useState<AuditoriaEventoResponse | null>(null);
  const { data, isLoading } = useAuditoriaQuery(filtros);

  const updateFilter = (patch: Partial<AuditoriaFiltros>) => {
    setFiltros((prev) => ({ ...prev, ...patch, page: 0 }));
  };

  const columns: readonly ColumnDef<AuditoriaEventoResponse>[] = [
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs whitespace-nowrap text-muted-foreground">
          {formatDateTime(row.fecha)}
        </span>
      ),
    },
    {
      key: "entidad",
      header: "Entidad",
      cell: (row) => (
        <span className="font-mono text-xs font-medium">
          {row.entidad} #{row.entidadId}
        </span>
      ),
    },
    {
      key: "accion",
      header: "Acción",
      cell: (row) => <Badge variant={accionVariant(row.accion)}>{row.accion}</Badge>,
    },
    { key: "usuario", header: "Usuario", cell: (row) => row.usuarioEmail },
    {
      key: "detalle",
      header: "Diff",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Button variant="ghost" size="xs" onClick={() => setSelected(row)}>
          <Eye />
          Ver cambios
        </Button>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Auditoría"
        description="Historial de cambios y acciones críticas en el sistema."
      />

      <FilterBar className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5">
        <FormField htmlFor="auditoria-entidad" label="Entidad">
          <Select
            id="auditoria-entidad"
            value={filtros.entidad ?? ""}
            onChange={(event) =>
              updateFilter({
                entidad: (event.target.value || undefined) as EntidadAuditada | undefined,
              })
            }
          >
            <option value="">Todas</option>
            {ENTIDADES.map((entidad) => (
              <option key={entidad} value={entidad}>
                {entidad}
              </option>
            ))}
          </Select>
        </FormField>

        <FormField htmlFor="auditoria-accion" label="Acción">
          <Select
            id="auditoria-accion"
            value={filtros.accion ?? ""}
            onChange={(event) =>
              updateFilter({
                accion: (event.target.value || undefined) as AccionAuditoria | undefined,
              })
            }
          >
            <option value="">Todas</option>
            {ACCIONES.map((accion) => (
              <option key={accion} value={accion}>
                {accion}
              </option>
            ))}
          </Select>
        </FormField>

        <FormField htmlFor="auditoria-entidad-id" label="ID Entidad">
          <DecimalInput
            id="auditoria-entidad-id"
            maxDecimals={0}
            placeholder="Ej. 12"
            value={filtros.entidadId ?? ""}
            onValueChange={(num) =>
              updateFilter({
                entidadId: num !== null && num > 0 ? num : undefined,
              })
            }
          />
        </FormField>

        <FormField htmlFor="auditoria-desde" label="Desde">
          <Input
            id="auditoria-desde"
            type="date"
            value={filtros.desde ?? ""}
            onChange={(event) => updateFilter({ desde: event.target.value || undefined })}
          />
        </FormField>

        <FormField htmlFor="auditoria-hasta" label="Hasta">
          <Input
            id="auditoria-hasta"
            type="date"
            value={filtros.hasta ?? ""}
            onChange={(event) => updateFilter({ hasta: event.target.value || undefined })}
          />
        </FormField>
      </FilterBar>

      <DataTable
        data={data?.content ?? []}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay eventos de auditoría para los filtros seleccionados."
        pagination={data}
        onPageChange={(page) => setFiltros((prev) => ({ ...prev, page }))}
      />

      <DiffModal evento={selected} onClose={() => setSelected(null)} />
    </section>
  );
};
