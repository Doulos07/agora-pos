import { Eye } from "lucide-react";
import { useState } from "react";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatDateTime } from "@/shared/utils/formatters";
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

const formatDiffValue = (value: unknown): string => {
  if (value === undefined) return "—";
  if (value === null) return "null";
  if (typeof value === "object") return JSON.stringify(value, null, 2);
  return String(value);
};

const DiffModal = ({
  evento,
  onClose,
}: {
  evento: AuditoriaEventoResponse | null;
  onClose: () => void;
}) => {
  const keys = Array.from(
    new Set([
      ...Object.keys(evento?.datosAnteriores ?? {}),
      ...Object.keys(evento?.datosNuevos ?? {}),
    ]),
  ).sort();

  return (
    <Modal
      open={Boolean(evento)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Detalle de evento de auditoría"
      description={
        evento
          ? `${evento.entidad} #${evento.entidadId} · ${evento.accion} por ${evento.usuarioEmail}`
          : undefined
      }
      size="lg"
    >
      {evento && (
        <div className="flex flex-col gap-3">
          <div className="text-xs text-muted-foreground">
            Fecha: {formatDateTime(evento.fecha)}
          </div>
          {keys.length === 0 ? (
            <p className="text-sm text-muted-foreground">
              Este evento no registró snapshot de campos.
            </p>
          ) : (
            <div className="overflow-x-auto rounded-lg border border-border">
              <table className="w-full border-collapse text-left text-xs">
                <thead>
                  <tr className="border-b border-border bg-muted/50">
                    <th className="px-3 py-2 font-semibold">Campo</th>
                    <th className="px-3 py-2 font-semibold">Antes</th>
                    <th className="px-3 py-2 font-semibold">Después</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border font-mono">
                  {keys.map((key) => {
                    const before = evento.datosAnteriores?.[key];
                    const after = evento.datosNuevos?.[key];
                    const changed =
                      JSON.stringify(before) !== JSON.stringify(after);

                    return (
                      <tr
                        key={key}
                        className={changed ? "bg-amber-500/5" : undefined}
                      >
                        <td className="px-3 py-2 font-medium text-foreground">
                          {key}
                        </td>
                        <td className="px-3 py-2 break-all text-muted-foreground">
                          {formatDiffValue(before)}
                        </td>
                        <td className="px-3 py-2 break-all text-foreground">
                          {formatDiffValue(after)}
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}
    </Modal>
  );
};

export const AuditoriaPage = () => {
  const [filtros, setFiltros] = useState<AuditoriaFiltros>({
    page: 0,
    size: 50,
  });
  const [selected, setSelected] = useState<AuditoriaEventoResponse | null>(
    null,
  );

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
      cell: (row) => (
        <Badge variant={accionVariant(row.accion)}>{row.accion}</Badge>
      ),
    },
    {
      key: "usuario",
      header: "Usuario",
      cell: (row) => <span className="text-sm">{row.usuarioEmail}</span>,
    },
    {
      key: "detalle",
      header: "Diff",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Button
          variant="ghost"
          size="xs"
          onClick={() => setSelected(row)}
        >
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
        description="Registro inmutable de cambios y acciones críticas en el sistema."
      />

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2 lg:grid-cols-5">
        <div className="flex flex-col gap-1">
          <Label htmlFor="auditoria-entidad">Entidad</Label>
          <Select
            id="auditoria-entidad"
            value={filtros.entidad ?? ""}
            onChange={(event) =>
              updateFilter({
                entidad: (event.target.value || undefined) as
                  | EntidadAuditada
                  | undefined,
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
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="auditoria-accion">Acción</Label>
          <Select
            id="auditoria-accion"
            value={filtros.accion ?? ""}
            onChange={(event) =>
              updateFilter({
                accion: (event.target.value || undefined) as
                  | AccionAuditoria
                  | undefined,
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
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="auditoria-entidad-id">ID Entidad</Label>
          <Input
            id="auditoria-entidad-id"
            type="number"
            placeholder="Ej. 12"
            value={filtros.entidadId ?? ""}
            onChange={(event) =>
              updateFilter({
                entidadId: event.target.value
                  ? Number(event.target.value)
                  : undefined,
              })
            }
          />
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="auditoria-desde">Desde</Label>
          <Input
            id="auditoria-desde"
            type="date"
            value={filtros.desde ?? ""}
            onChange={(event) =>
              updateFilter({ desde: event.target.value || undefined })
            }
          />
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="auditoria-hasta">Hasta</Label>
          <Input
            id="auditoria-hasta"
            type="date"
            value={filtros.hasta ?? ""}
            onChange={(event) =>
              updateFilter({ hasta: event.target.value || undefined })
            }
          />
        </div>
      </div>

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
