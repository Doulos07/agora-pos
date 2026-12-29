import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCajasQuery,
  useCrearCajaMutation,
  useEditarCajaMutation,
  useToggleCajaMutation,
} from "../hooks/useCajas";
import { cajaSchema, type CajaFormValues } from "../schemas/cajas.schema";
import type { CajaListResponse } from "../types/cajas.types";

const CajaModal = ({
  open,
  onOpenChange,
  caja,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  caja: CajaListResponse | null;
}) => {
  const crearMutation = useCrearCajaMutation();
  const editarMutation = useEditarCajaMutation();
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const isEditing = Boolean(caja);

  const fondoOptions = useMemo(
    () =>
      fondos
        .filter((f) => f.tipo === "EFECTIVO")
        .map((f) => ({
          label: `${f.nombre} (${formatCurrency(f.saldoActual)})`,
          value: String(f.id),
        })),
    [fondos],
  );

  const form = useForm<CajaFormValues>({
    resolver: zodResolver(cajaSchema),
    values: caja
      ? {
          nombre: caja.nombre,
          ubicacion: caja.ubicacion ?? "",
          cuentaFondoId: String(caja.cuentaFondoId),
        }
      : {
          nombre: "",
          ubicacion: "",
          cuentaFondoId: "",
        },
  });

  const onSubmit = (values: CajaFormValues) => {
    const payload = {
      nombre: values.nombre,
      ubicacion: values.ubicacion || null,
      cuentaFondoId: Number(values.cuentaFondoId),
    };

    const opts = {
      onSuccess: () => {
        toast.success(isEditing ? "Caja actualizada" : "Caja creada");
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(cajaSchema.shape),
        });
      },
    };

    if (caja) {
      editarMutation.mutate({ id: caja.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  const pending = crearMutation.isPending || editarMutation.isPending;

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar caja" : "Nueva caja"}
      description="Cada caja requiere una cuenta de fondo exclusiva de tipo EFECTIVO (RN-CAJ-05)."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={cajaSchema}
          form={form}
          dynamicOptions={{ cuentaFondoId: fondoOptions }}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={pending}>
            {pending
              ? "Guardando..."
              : isEditing
                ? "Guardar cambios"
                : "Crear caja"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const CajasPage = () => {
  const canManage = usePermission({ permission: "cajas:gestionar" });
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
            <span className="text-xs text-muted-foreground">
              {row.ubicacion}
            </span>
          )}
        </div>
      ),
    },
    {
      key: "saldoActual",
      header: "Saldo actual fondo",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.saldoActual),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activa" : "Inactiva"}
        </Badge>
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
                  aria-label={
                    row.activo
                      ? `Desactivar ${row.nombre}`
                      : `Activar ${row.nombre}`
                  }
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
