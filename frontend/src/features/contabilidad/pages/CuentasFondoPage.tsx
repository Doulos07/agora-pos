import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCrearCuentaFondoMutation,
  useCuentasContableQuery,
  useCuentasFondoQuery,
  useEditarCuentaFondoMutation,
  useToggleCuentaFondoMutation,
} from "../hooks/useContabilidad";
import {
  crearCuentaFondoSchema,
  editarCuentaFondoSchema,
  type CrearCuentaFondoFormValues,
  type EditarCuentaFondoFormValues,
} from "../schemas/contabilidad.schema";
import type { CuentaFondoResponse } from "../types/contabilidad.types";

const CrearFondoModal = ({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) => {
  const crearMutation = useCrearCuentaFondoMutation();
  const { data: cuentasActivo = [] } = useCuentasContableQuery({
    tipo: "ACTIVO",
    imputable: true,
    activo: true,
  });

  const cuentaOptions = useMemo(
    () =>
      cuentasActivo.map((cuenta) => ({
        label: `${cuenta.codigo} — ${cuenta.nombre}`,
        value: String(cuenta.id),
      })),
    [cuentasActivo],
  );

  const form = useForm<CrearCuentaFondoFormValues>({
    resolver: zodResolver(crearCuentaFondoSchema),
    defaultValues: { nombre: "", tipo: "EFECTIVO", cuentaContableId: "" },
  });

  const onSubmit = (values: CrearCuentaFondoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        tipo: values.tipo,
        cuentaContableId: Number(values.cuentaContableId),
      },
      {
        onSuccess: () => {
          toast.success("Cuenta de fondo creada");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(crearCuentaFondoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={(next) => {
        if (!next) form.reset();
        onOpenChange(next);
      }}
      title="Nueva cuenta de fondo"
      description="Cada fondo se vincula de forma exclusiva (1 a 1) a una cuenta de ACTIVO imputable."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={crearCuentaFondoSchema}
          form={form}
          dynamicOptions={{ cuentaContableId: cuentaOptions }}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={crearMutation.isPending}>
            {crearMutation.isPending ? "Creando..." : "Crear fondo"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const EditarFondoModal = ({
  fondo,
  onClose,
}: {
  fondo: CuentaFondoResponse | null;
  onClose: () => void;
}) => {
  const editarMutation = useEditarCuentaFondoMutation();
  const form = useForm<EditarCuentaFondoFormValues>({
    resolver: zodResolver(editarCuentaFondoSchema),
    values: fondo ? { nombre: fondo.nombre } : undefined,
  });

  const onSubmit = (values: EditarCuentaFondoFormValues) => {
    if (!fondo) return;
    editarMutation.mutate(
      { id: fondo.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Cuenta de fondo actualizada");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarCuentaFondoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(fondo)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar cuenta de fondo"
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={editarCuentaFondoSchema} form={form} />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={editarMutation.isPending}>
            {editarMutation.isPending ? "Guardando..." : "Guardar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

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
        onSuccess: () => {
          toast.success(fondo.activo ? "Fondo desactivado" : "Fondo activado");
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  const columns: readonly ColumnDef<CuentaFondoResponse>[] = [
    {
      key: "nombre",
      header: "Fondo",
      cell: (row) => <span className="font-medium">{row.nombre}</span>,
    },
    {
      key: "tipo",
      header: "Tipo",
      cell: (row) => <Badge variant="outline">{row.tipo}</Badge>,
    },
    {
      key: "saldoActual",
      header: "Saldo actual",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.saldoActual),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activo" : "Inactivo"}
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
                  aria-label={
                    row.activo
                      ? `Desactivar ${row.nombre}`
                      : `Activar ${row.nombre}`
                  }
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
