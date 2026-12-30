import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { formatCurrency } from "@/shared/utils/formatters";
import { CrearFondoModal } from "../components/CrearFondoModal";
import { EditarFondoModal } from "../components/EditarFondoModal";
import {
  useCuentasFondoQuery,
  useToggleCuentaFondoMutation,
} from "../hooks/useContabilidad";
import type { CuentaFondoResponse } from "../types/contabilidad.types";

export const CuentasFondoPage = () => {
  const canManage = usePermission({ permission: "contabilidad:gestionar" });
  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<CuentaFondoResponse | null>(null);

  const { data: fondos = [], isLoading } = useCuentasFondoQuery(false);
  const toggleMutation = useToggleCuentaFondoMutation();

  const handleToggle = (fondo: CuentaFondoResponse) => {
    toggleMutation.mutate(
      { id: fondo.id, activar: !fondo.activo },
      {
        onSuccess: () =>
          toast.success(fondo.activo ? "Fondo desactivado" : "Fondo activado"),
        onError: (error) => toastApiError(error),
      },
    );
  };

  const columns: readonly ColumnDef<CuentaFondoResponse>[] = [
    { key: "nombre", header: "Fondo", cell: (row) => <span className="font-medium">{row.nombre}</span> },
    { key: "tipo", header: "Tipo", cell: (row) => <Badge variant="outline">{row.tipo}</Badge> },
    {
      key: "saldoActual",
      header: "Saldo actual",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) =>
        row.saldoActual !== null ? formatCurrency(row.saldoActual) : "—",
    },
    { key: "activo", header: "Estado", cell: (row) => <StatusBadge active={row.activo} /> },
    ...(canManage
      ? [
          {
            key: "acciones",
            header: "Acciones",
            headerClassName: "text-right",
            className: "text-right",
            cell: (row: CuentaFondoResponse) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.nombre}`}
                  onClick={() => setEditing(row)}
                >
                  <Pencil />
                </Button>
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`}
                  onClick={() => handleToggle(row)}
                >
                  {row.activo ? <PowerOff /> : <Power />}
                </Button>
              </div>
            ),
          },
        ]
      : []),
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Cuentas de fondo"
        description="Saldos de cajas, bancos y billeteras virtuales."
        actions={
          <Can permission="contabilidad:gestionar">
            <Button onClick={() => setCrearOpen(true)}>
              <Plus />
              Nuevo fondo
            </Button>
          </Can>
        }
      />

      <DataTable
        data={fondos}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay cuentas de fondo registradas."
      />

      <CrearFondoModal open={crearOpen} onOpenChange={setCrearOpen} />
      <EditarFondoModal fondo={editing} onClose={() => setEditing(null)} />
    </section>
  );
};
