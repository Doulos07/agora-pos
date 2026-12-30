import { Banknote, Download, History, Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { Link } from "react-router";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { useConfiguracionQuery } from "@/features/configuracion";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { exportToCsv } from "@/shared/utils/csvExport";
import { formatCurrency } from "@/shared/utils/formatters";
import { ClienteModal } from "../components/ClienteModal";
import { HistorialCobrosModal } from "../components/HistorialCobrosModal";
import {
  useClientesQuery,
  useToggleClienteMutation,
} from "../hooks/useClientes";
import type { ClienteResponse } from "../types/clientes.types";

export const ClientesPage = () => {
  const canManage = usePermission({ permission: "clientes:gestionar" });
  const canCobrar = usePermission({
    anyPermission: ["clientes:cobrar", "clientes:gestionar"],
  });

  const [texto, setTexto] = useState("");
  const [soloActivos, setSoloActivos] = useState(false);
  const [soloConDeuda, setSoloConDeuda] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ClienteResponse | null>(null);
  const [cobrosTarget, setCobrosTarget] = useState<ClienteResponse | null>(null);

  const debouncedTexto = useDebouncedValue(texto, 250);
  const { data: config } = useConfiguracionQuery();
  const { data: clientes = [], isLoading } = useClientesQuery({
    texto: debouncedTexto || undefined,
    soloActivos,
    soloConDeuda,
  });
  const toggleMutation = useToggleClienteMutation();

  const columns: readonly ColumnDef<ClienteResponse>[] = [
    {
      key: "nombre",
      header: "Cliente",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombreCompleto}</span>
          <span className="text-xs text-muted-foreground">
            DNI {row.dni}
            {row.telefono ? ` · ${row.telefono}` : ""}
          </span>
        </div>
      ),
    },
    {
      key: "saldo",
      header: "Saldo CC",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (
        <Badge
          variant={
            row.saldo > 0 ? "warning" : row.saldo < 0 ? "success" : "secondary"
          }
        >
          {row.saldo < 0
            ? `A favor ${formatCurrency(Math.abs(row.saldo))}`
            : row.saldo > 0
              ? `Debe ${formatCurrency(row.saldo)}`
              : formatCurrency(0)}
        </Badge>
      ),
    },
    {
      key: "limite",
      header: "Límite / Disp.",
      headerClassName: "text-right",
      className: "text-right font-mono text-xs tabular-nums",
      cell: (row) => (
        <div className="flex flex-col">
          <span>{formatCurrency(row.limiteCredito)}</span>
          <span className="text-muted-foreground">
            Disp: {formatCurrency(row.creditoDisponible)}
          </span>
        </div>
      ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => <StatusBadge active={row.activo} />,
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <div className="flex justify-end gap-1">
          {canCobrar && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Historial cobros ${row.nombreCompleto}`}
              onClick={() => setCobrosTarget(row)}
            >
              <History />
            </Button>
          )}
          {canManage && (
            <>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={`Editar ${row.nombreCompleto}`}
                onClick={() => {
                  setEditing(row);
                  setModalOpen(true);
                }}
              >
                <Pencil />
              </Button>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={
                  row.activo
                    ? `Desactivar ${row.nombreCompleto}`
                    : `Activar ${row.nombreCompleto}`
                }
                onClick={() => {
                  toggleMutation.mutate(
                    { id: row.id, activar: !row.activo },
                    {
                      onSuccess: () =>
                        toast.success(
                          row.activo ? "Cliente desactivado" : "Cliente activado",
                        ),
                      onError: (error) => toastApiError(error),
                    },
                  );
                }}
              >
                {row.activo ? <PowerOff /> : <Power />}
              </Button>
            </>
          )}
        </div>
      ),
    },
  ];

  const handleExportCsv = () => {
    exportToCsv(
      "clientes.csv",
      [
        { header: "DNI", value: (r) => r.dni },
        { header: "Nombre", value: (r) => r.nombreCompleto },
        { header: "Teléfono", value: (r) => r.telefono ?? "" },
        { header: "Saldo CC", value: (r) => r.saldo },
        { header: "Límite crédito", value: (r) => r.limiteCredito },
        { header: "Crédito disponible", value: (r) => r.creditoDisponible },
        { header: "Estado", value: (r) => (r.activo ? "Activo" : "Inactivo") },
      ],
      clientes,
    );
  };

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Clientes"
        description="Padrón de clientes, límites de crédito y estado de cuenta corriente."
        actions={
          <>
            <Can anyPermission={["clientes:gestionar", "clientes:cobrar"]}>
              <Button
                variant="outline"
                size="sm"
                disabled={clientes.length === 0}
                onClick={handleExportCsv}
              >
                <Download />
                Exportar CSV
              </Button>
            </Can>
            <Can anyPermission={["clientes:cobrar", "clientes:gestionar"]}>
              <Button render={<Link to="/pos/cobros" />} nativeButton={false} variant="outline">
                <Banknote />
                Registrar cobro
              </Button>
            </Can>
            <Can permission="clientes:gestionar">
              <Button
                onClick={() => {
                  setEditing(null);
                  setModalOpen(true);
                }}
              >
                <Plus />
                Nuevo cliente
              </Button>
            </Can>
          </>
        }
      />

      <FilterBar>
        <FormField htmlFor="cli-buscar" label="Buscar" className="min-w-64 flex-1">
          <Input
            id="cli-buscar"
            placeholder="Nombre o DNI..."
            value={texto}
            onChange={(event) => setTexto(event.target.value)}
          />
        </FormField>
        <label className="flex cursor-pointer items-center gap-2 pb-2 text-sm text-muted-foreground">
          <input
            type="checkbox"
            checked={soloActivos}
            onChange={(event) => setSoloActivos(event.target.checked)}
            className="size-4 accent-primary"
          />
          Solo activos
        </label>
        <label className="flex cursor-pointer items-center gap-2 pb-2 text-sm text-muted-foreground">
          <input
            type="checkbox"
            checked={soloConDeuda}
            onChange={(event) => setSoloConDeuda(event.target.checked)}
            className="size-4 accent-primary"
          />
          Solo con deuda
        </label>
      </FilterBar>

      <DataTable
        data={clientes}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron clientes."
      />

      <ClienteModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        cliente={editing}
        limiteDefault={config?.limiteCreditoDefault ?? 0}
      />
      <HistorialCobrosModal
        cliente={cobrosTarget}
        onClose={() => setCobrosTarget(null)}
      />
    </section>
  );
};
