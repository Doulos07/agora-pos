import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Modal } from "@/shared/components/ui/modal";
import { Select } from "@/shared/components/ui/input";
import {
  useCrearCuentaContableMutation,
  useCuentasContableQuery,
  useEditarCuentaContableMutation,
  useToggleCuentaContableMutation,
} from "../hooks/useContabilidad";
import {
  cuentaContableSchema,
  TIPOS_CUENTA_CONTABLE,
  type CuentaContableFormValues,
} from "../schemas/contabilidad.schema";
import type {
  CuentaContableResponse,
  TipoCuentaContable,
} from "../types/contabilidad.types";

const CuentaContableModal = ({
  open,
  onOpenChange,
  cuenta,
  cuentasPadre,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  cuenta: CuentaContableResponse | null;
  cuentasPadre: readonly CuentaContableResponse[];
}) => {
  const crearMutation = useCrearCuentaContableMutation();
  const editarMutation = useEditarCuentaContableMutation();
  const isEditing = Boolean(cuenta);

  const form = useForm<CuentaContableFormValues>({
    resolver: zodResolver(cuentaContableSchema),
    values: cuenta
      ? {
          codigo: cuenta.codigo,
          nombre: cuenta.nombre,
          tipo: cuenta.tipo,
          padreId: cuenta.padreId ? String(cuenta.padreId) : "",
          imputable: cuenta.imputable,
        }
      : {
          codigo: "",
          nombre: "",
          tipo: "ACTIVO",
          padreId: "",
          imputable: true,
        },
  });

  const padreOptions = useMemo(
    () =>
      cuentasPadre
        .filter((item) => !item.imputable && item.id !== cuenta?.id)
        .map((item) => ({
          label: `${item.codigo} — ${item.nombre} (${item.tipo})`,
          value: String(item.id),
        })),
    [cuentasPadre, cuenta?.id],
  );

  const onSubmit = (values: CuentaContableFormValues) => {
    const payload = {
      codigo: values.codigo,
      nombre: values.nombre,
      tipo: values.tipo,
      padreId: values.padreId ? Number(values.padreId) : null,
      imputable: values.imputable,
    };

    const options = {
      onSuccess: () => {
        toast.success(
          isEditing ? "Cuenta contable actualizada" : "Cuenta contable creada",
        );
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(cuentaContableSchema.shape),
        });
      },
    };

    if (cuenta) {
      editarMutation.mutate({ id: cuenta.id, payload }, options);
    } else {
      crearMutation.mutate(payload, options);
    }
  };

  const pending = crearMutation.isPending || editarMutation.isPending;

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar cuenta contable" : "Nueva cuenta contable"}
      description="Las cuentas padre deben ser no imputables y del mismo tipo."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={cuentaContableSchema}
          form={form}
          dynamicOptions={{ padreId: padreOptions }}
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
                : "Crear cuenta"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const PlanCuentasPage = () => {
  const [tipoFiltro, setTipoFiltro] = useState<TipoCuentaContable | "">("");
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<CuentaContableResponse | null>(null);

  const { data: todasLasCuentas = [] } = useCuentasContableQuery();
  const { data: cuentas = [], isLoading } = useCuentasContableQuery(
    tipoFiltro ? { tipo: tipoFiltro } : {},
  );
  const toggleMutation = useToggleCuentaContableMutation();

  const handleToggle = (cuenta: CuentaContableResponse) => {
    toggleMutation.mutate(
      { id: cuenta.id, activar: !cuenta.activo },
      {
        onSuccess: () => {
          toast.success(
            cuenta.activo ? "Cuenta desactivada" : "Cuenta activada",
          );
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  const columns: readonly ColumnDef<CuentaContableResponse>[] = [
    {
      key: "codigo",
      header: "Código",
      cell: (row) => <span className="font-mono font-medium">{row.codigo}</span>,
    },
    {
      key: "nombre",
      header: "Nombre",
      cell: (row) => (
        <span className={row.imputable ? "text-foreground" : "font-semibold"}>
          {row.nombre}
        </span>
      ),
    },
    {
      key: "tipo",
      header: "Tipo",
      cell: (row) => <Badge variant="outline">{row.tipo}</Badge>,
    },
    {
      key: "imputable",
      header: "Imputable",
      cell: (row) => (
        <Badge variant={row.imputable ? "secondary" : "default"}>
          {row.imputable ? "Sí" : "Agrupadora"}
        </Badge>
      ),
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
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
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
            disabled={toggleMutation.isPending}
            aria-label={
              row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`
            }
            onClick={() => handleToggle(row)}
          >
            {row.activo ? <PowerOff /> : <Power />}
          </Button>
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Plan de cuentas"
        description="Estructura jerárquica de cuentas contables (imputables y agrupadoras)."
        actions={
          <>
            <Select
              value={tipoFiltro}
              onChange={(event) =>
                setTipoFiltro(event.target.value as TipoCuentaContable | "")
              }
              className="w-44"
              aria-label="Filtrar por tipo"
            >
              <option value="">Todos los tipos</option>
              {TIPOS_CUENTA_CONTABLE.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </Select>
            <Button
              onClick={() => {
                setEditing(null);
                setModalOpen(true);
              }}
            >
              <Plus />
              Nueva cuenta
            </Button>
          </>
        }
      />

      <DataTable
        data={cuentas}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay cuentas contables registradas."
      />

      <CuentaContableModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        cuenta={editing}
        cuentasPadre={todasLasCuentas}
      />
    </section>
  );
};
