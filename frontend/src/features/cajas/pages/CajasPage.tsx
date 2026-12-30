import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Button } from "@/shared/components/ui/button";
import { formatCurrency } from "@/shared/utils/formatters";
import { CajaModal } from "../components/CajaModal";
import { useCajasQuery, useToggleCajaMutation } from "../hooks/useCajas";
import type { CajaListResponse } from "../types/cajas.types";

export const CajasPage = () => {
  const canManage = usePermission({ permission: "cajas:gestionar" });
  const canSeeSaldo = usePermission({
    anyPermission: [
      "cajas:auditar",
      "cajas:gestionar",
      "contabilidad:gestionar",
    ],
  });
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<CajaListResponse | null>(null);
  const { data: cajas = [], isLoading } = useCajasQuery();
  const toggleMutation = useToggleCajaMutation();

  const columns: readonly ColumnDef<CajaListResponse>[] = [
    {
      key: "nombre",
      header: "Caja",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          {row.ubicacion && (
            <span className="text-xs text-muted-foreground">{row.ubicacion}</span>
          )}
        </div>
      ),
    },
    ...(canSeeSaldo
      ? [
          {
            key: "saldoActual",
            header: "Saldo actual fondo",
            headerClassName: "text-right",
            className: "text-right font-mono tabular-nums",
            cell: (row: CajaListResponse) =>
              row.saldoActual !== null ? formatCurrency(row.saldoActual) : "—",
          },
        ]
      : []),
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <StatusBadge
          active={row.activo}
          activeLabel="Activa"
          inactiveLabel="Inactiva"
        />
      ),
    },
    ...(canManage
      ? [
          {
            key: "acciones",
            header: "Acciones",
            headerClassName: "text-right",
            className: "text-right",
            cell: (row: CajaListResponse) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.nombre}`}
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
                  aria-label={row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`}
                  onClick={() => {
                    toggleMutation.mutate(
                      { id: row.id, activar: !row.activo },
                      {
                        onSuccess: () =>
                          toast.success(
                            row.activo ? "Caja desactivada" : "Caja activada",
                          ),
                        onError: (error) => toastApiError(error),
                      },
                    );
                  }}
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
        title="Cajas físicas"
        description="Puntos de venta habilitados y el saldo actual de su fondo de efectivo asociado."
        actions={
          <Can permission="cajas:gestionar">
            <Button
              onClick={() => {
                setEditing(null);
                setModalOpen(true);
              }}
            >
              <Plus />
              Nueva caja
            </Button>
          </Can>
        }
      />

      <DataTable
        data={cajas}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay cajas registradas."
      />

      <CajaModal open={modalOpen} onOpenChange={setModalOpen} caja={editing} />
    </section>
  );
};
