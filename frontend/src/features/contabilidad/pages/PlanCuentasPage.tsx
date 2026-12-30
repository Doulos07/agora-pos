import {
  ChevronDown,
  ChevronRight,
  CornerDownRight,
  Pencil,
  Plus,
  Power,
  PowerOff,
} from "lucide-react";
import { useMemo, useState } from "react";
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

interface CuentaTreeRow {
  cuenta: CuentaContableResponse;
  depth: number;
  hasChildren: boolean;
  childCount: number;
}

/**
 * Construye una lista plana ordenada jerárquicamente (padre → hijos → nietos)
 * respetando nodos colapsados y tratando como raíz los huérfanos por filtro.
 */
const buildCuentaTreeRows = (
  cuentas: readonly CuentaContableResponse[],
  collapsedIds: ReadonlySet<number>,
): { rows: CuentaTreeRow[]; parentIds: number[] } => {
  const idsPresentes = new Set(cuentas.map((c) => c.id));
  const byParent = new Map<number | null, CuentaContableResponse[]>();

  for (const cuenta of cuentas) {
    const parentKey =
      cuenta.padreId !== null && idsPresentes.has(cuenta.padreId)
        ? cuenta.padreId
        : null;
    const list = byParent.get(parentKey);
    if (list) {
      list.push(cuenta);
    } else {
      byParent.set(parentKey, [cuenta]);
    }
  }

  for (const list of byParent.values()) {
    list.sort((a, b) =>
      a.codigo.localeCompare(b.codigo, undefined, { numeric: true }),
    );
  }

  const rows: CuentaTreeRow[] = [];
  const parentIds: number[] = [];

  const visit = (parentId: number | null, depth: number) => {
    const children = byParent.get(parentId) ?? [];
    for (const cuenta of children) {
      const sub = byParent.get(cuenta.id) ?? [];
      const hasChildren = sub.length > 0;
      if (hasChildren) parentIds.push(cuenta.id);

      rows.push({
        cuenta,
        depth,
        hasChildren,
        childCount: sub.length,
      });

      if (hasChildren && !collapsedIds.has(cuenta.id)) {
        visit(cuenta.id, depth + 1);
      }
    }
  };

  visit(null, 0);
  return { rows, parentIds };
};

export const PlanCuentasPage = () => {
  const [tipoFiltro, setTipoFiltro] = useState<TipoCuentaContable | "">("");
  const [collapsedIds, setCollapsedIds] = useState<ReadonlySet<number>>(
    new Set(),
  );
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<CuentaContableResponse | null>(null);

  const { data: todasLasCuentas = [] } = useCuentasContableQuery();
  const { data: cuentas = [], isLoading } = useCuentasContableQuery(
    tipoFiltro ? { tipo: tipoFiltro } : {},
  );
  const toggleMutation = useToggleCuentaContableMutation();

  const { rows: treeRows, parentIds } = useMemo(
    () => buildCuentaTreeRows(cuentas, collapsedIds),
    [cuentas, collapsedIds],
  );

  const toggleCollapse = (id: number) => {
    setCollapsedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  };

  const handleToggle = (cuenta: CuentaContableResponse) => {
    toggleMutation.mutate(
      { id: cuenta.id, activar: !cuenta.activo },
      {
        onSuccess: () =>
          toast.success(
            cuenta.activo ? "Cuenta desactivada" : "Cuenta activada",
          ),
        onError: (error) => toastApiError(error),
      },
    );
  };

  const columns: readonly ColumnDef<CuentaTreeRow>[] = [
    {
      key: "nombre",
      header: "Cuenta (jerarquía)",
      cell: ({ cuenta, depth, hasChildren, childCount }) => {
        const isCollapsed = collapsedIds.has(cuenta.id);
        return (
          <div
            className="flex items-center gap-1.5"
            style={{ paddingLeft: `${depth * 22}px` }}
          >
            {hasChildren ? (
              <button
                type="button"
                onClick={() => toggleCollapse(cuenta.id)}
                aria-label={
                  isCollapsed
                    ? `Expandir ${cuenta.nombre}`
                    : `Colapsar ${cuenta.nombre}`
                }
                aria-expanded={!isCollapsed}
                className="flex size-5 shrink-0 items-center justify-center rounded text-muted-foreground hover:bg-muted hover:text-foreground"
              >
                {isCollapsed ? (
                  <ChevronRight className="size-3.5" />
                ) : (
                  <ChevronDown className="size-3.5" />
                )}
              </button>
            ) : depth > 0 ? (
              <CornerDownRight
                aria-hidden="true"
                className="size-3.5 shrink-0 text-muted-foreground/70"
              />
            ) : (
              <span
                aria-hidden="true"
                className="inline-block size-5 shrink-0"
              />
            )}
            <span className="font-mono text-xs text-muted-foreground">
              {cuenta.codigo}
            </span>
            <span
              className={
                cuenta.imputable
                  ? "text-foreground"
                  : "font-semibold text-foreground"
              }
            >
              {cuenta.nombre}
            </span>
            {hasChildren && (
              <span className="text-[11px] text-muted-foreground">
                ({childCount})
              </span>
            )}
          </div>
        );
      },
    },
    {
      key: "tipo",
      header: "Tipo",
      cell: ({ cuenta }) => <Badge variant="outline">{cuenta.tipo}</Badge>,
    },
    {
      key: "imputable",
      header: "Imputable",
      cell: ({ cuenta }) => (
        <Badge variant={cuenta.imputable ? "secondary" : "default"}>
          {cuenta.imputable ? "Sí" : "Agrupadora"}
        </Badge>
      ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: ({ cuenta }) => (
        <StatusBadge
          active={cuenta.activo}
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
      cell: ({ cuenta }) => (
        <div className="flex justify-end gap-1">
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={`Editar ${cuenta.nombre}`}
            onClick={() => {
              setEditing(cuenta);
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
              cuenta.activo
                ? `Desactivar ${cuenta.nombre}`
                : `Activar ${cuenta.nombre}`
            }
            onClick={() => handleToggle(cuenta)}
          >
            {cuenta.activo ? <PowerOff /> : <Power />}
          </Button>
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Plan de cuentas"
        description="Estructura jerárquica de cuentas contables (padre → hijas)."
        actions={
          <>
            {parentIds.length > 0 && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() =>
                  setCollapsedIds(
                    collapsedIds.size > 0 ? new Set() : new Set(parentIds),
                  )
                }
              >
                {collapsedIds.size > 0 ? "Expandir todas" : "Colapsar todas"}
              </Button>
            )}
            <Select
              value={tipoFiltro}
              onChange={(event) => {
                setTipoFiltro(event.target.value as TipoCuentaContable | "");
                setCollapsedIds(new Set());
              }}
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
        data={treeRows}
        columns={columns}
        getRowKey={(row) => row.cuenta.id}
        loading={isLoading}
        pageSize={0}
        emptyMessage="No hay cuentas contables registradas."
        rowClassName={(row) =>
          row.depth === 0 && !row.cuenta.imputable ? "bg-muted/25" : undefined
        }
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
