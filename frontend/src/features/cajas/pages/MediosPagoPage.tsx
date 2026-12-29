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
import { CrearMedioPagoModal } from "../components/CrearMedioPagoModal";
import { EditarMedioPagoModal } from "../components/EditarMedioPagoModal";
import {
  useMediosPagoQuery,
  useToggleMedioPagoMutation,
} from "../hooks/useCajas";
import type { MedioPagoResponse } from "../types/cajas.types";

export const MediosPagoPage = () => {
  const canManage = usePermission({ permission: "cajas:gestionar" });
  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<MedioPagoResponse | null>(null);
  const { data: medios = [], isLoading } = useMediosPagoQuery(false);
  const toggleMutation = useToggleMedioPagoMutation();

  const columns: readonly ColumnDef<MedioPagoResponse>[] = [
    {
      key: "nombre",
      header: "Medio de pago",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.esCuentaCorriente
              ? "Cuenta corriente (Fiado)"
              : `${row.formaPago ?? "—"} · ${row.usaFondoCaja ? "Usa fondo de caja" : (row.cuentaFondoNombre ?? "Sin fondo")}`}
          </span>
        </div>
      ),
    },
    {
      key: "ajuste",
      header: "Recargo / Descuento",
      cell: (row) =>
        row.recargoPorcentaje > 0 ? (
          <Badge variant="warning">+{row.recargoPorcentaje}% recargo</Badge>
        ) : row.descuentoPorcentaje > 0 ? (
          <Badge variant="success">-{row.descuentoPorcentaje}% desc.</Badge>
        ) : (
          <span className="text-xs text-muted-foreground">Sin ajuste</span>
        ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => <StatusBadge active={row.activo} />,
    },
    ...(canManage
      ? [
          {
            key: "acciones",
            header: "Acciones",
            headerClassName: "text-right",
            className: "text-right",
            cell: (row: MedioPagoResponse) => (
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
                  onClick={() => {
                    toggleMutation.mutate(
                      { id: row.id, activar: !row.activo },
                      {
                        onSuccess: () =>
                          toast.success(
                            row.activo ? "Medio desactivado" : "Medio activado",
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
        title="Medios de pago"
        description="Configurá formas de cobro, cuenta corriente y recargos/descuentos sugeridos."
        actions={
          <Can permission="cajas:gestionar">
            <Button onClick={() => setCrearOpen(true)}>
              <Plus />
              Nuevo medio de pago
            </Button>
          </Can>
        }
      />

      <DataTable
        data={medios}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay medios de pago configurados."
      />

      <CrearMedioPagoModal open={crearOpen} onOpenChange={setCrearOpen} />
      <EditarMedioPagoModal
        medioPago={editing}
        onClose={() => setEditing(null)}
      />
    </section>
  );
};
