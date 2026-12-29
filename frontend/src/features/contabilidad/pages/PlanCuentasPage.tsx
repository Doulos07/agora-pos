import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Select } from "@/shared/components/ui/input";
import { CuentaContableModal } from "../components/CuentaContableModal";
import {
  useCuentasContableQuery,
  useToggleCuentaContableMutation,
} from "../hooks/useContabilidad";
import { TIPOS_CUENTA_CONTABLE } from "../schemas/contabilidad.schema";
import type {
  CuentaContableResponse,
  TipoCuentaContable,
} from "../types/contabilidad.types";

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
        onSuccess: () =>
          toast.success(cuenta.activo ? "Cuenta desactivada" : "Cuenta activada"),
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
    { key: "tipo", header: "Tipo", cell: (row) => <Badge variant="outline">{row.tipo}</Badge> },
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
        <StatusBadge
          active={row.activo}
          activeLabel="Activa"
          inactiveLabel="Inactiva"
        />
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
            aria-label={row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`}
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
