import { Save } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import {
  useAsignarCuentaAutomaticaMutation,
  useCuentasAutomaticasQuery,
  useCuentasContableQuery,
} from "../hooks/useContabilidad";
import type {
  ConceptoContable,
  CuentaAutomaticaResponse,
} from "../types/contabilidad.types";

export const CuentasAutomaticasPage = () => {
  const { data: automaticas = [], isLoading } = useCuentasAutomaticasQuery();
  const { data: cuentasImputables = [] } = useCuentasContableQuery({
    imputable: true,
    activo: true,
  });
  const asignarMutation = useAsignarCuentaAutomaticaMutation();
  const [drafts, setDrafts] = useState<Partial<Record<ConceptoContable, string>>>(
    {},
  );

  const handleSave = (row: CuentaAutomaticaResponse) => {
    const selectedId =
      drafts[row.concepto] ?? (row.cuentaContableId ? String(row.cuentaContableId) : "");

    if (!selectedId) {
      toast.error("Seleccioná una cuenta contable imputable.");
      return;
    }

    asignarMutation.mutate(
      {
        concepto: row.concepto,
        cuentaContableId: Number(selectedId),
      },
      {
        onSuccess: () => {
          toast.success(`Concepto ${row.concepto} actualizado`);
          setDrafts((prev) => {
            const next = { ...prev };
            delete next[row.concepto];
            return next;
          });
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  const columns: readonly ColumnDef<CuentaAutomaticaResponse>[] = [
    {
      key: "concepto",
      header: "Concepto obligatorio",
      cell: (row) => (
        <span className="font-mono text-xs font-semibold">{row.concepto}</span>
      ),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) =>
        row.cuentaContableId ? (
          <Badge variant="success">Asignada</Badge>
        ) : (
          <Badge variant="destructive">Sin asignar</Badge>
        ),
    },
    {
      key: "cuenta",
      header: "Cuenta contable imputable",
      cell: (row) => {
        const value =
          drafts[row.concepto] ??
          (row.cuentaContableId ? String(row.cuentaContableId) : "");

        return (
          <SearchableSelect
            aria-label={`Cuenta para ${row.concepto}`}
            options={cuentasImputables.map((cuenta) => ({
              value: String(cuenta.id),
              label: `${cuenta.codigo} — ${cuenta.nombre}`,
              description: cuenta.tipo,
              keywords: cuenta.codigo,
            }))}
            value={value}
            onValueChange={(val) =>
              setDrafts((prev) => ({
                ...prev,
                [row.concepto]: val,
              }))
            }
            placeholder="Seleccionar cuenta..."
            searchPlaceholder="Buscar por código o nombre..."
            className="min-w-64"
          />
        );
      },
    },
    {
      key: "acciones",
      header: "Guardar",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <Button
          size="sm"
          disabled={asignarMutation.isPending}
          onClick={() => handleSave(row)}
        >
          <Save />
          Guardar
        </Button>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Cuentas automáticas"
        description="Mapeo de cuentas utilizadas al contabilizar ventas, compras, stock y caja."
      />

      <DataTable
        data={automaticas}
        columns={columns}
        getRowKey={(row) => row.concepto}
        loading={isLoading}
        emptyMessage="No hay conceptos automáticos configurados."
      />
    </section>
  );
};
