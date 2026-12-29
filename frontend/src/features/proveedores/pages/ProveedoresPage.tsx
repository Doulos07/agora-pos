import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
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
import { formatCurrency } from "@/shared/utils/formatters";
import { ProveedorModal } from "../components/ProveedorModal";
import {
  useProveedoresQuery,
  useToggleProveedorMutation,
} from "../hooks/useProveedores";
import type { ProveedorResponse } from "../types/proveedores.types";

export const ProveedoresPage = () => {
  const canManage = usePermission({ permission: "proveedores:gestionar" });
  const [texto, setTexto] = useState("");
  const [soloActivos, setSoloActivos] = useState(false);
  const [soloConDeuda, setSoloConDeuda] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ProveedorResponse | null>(null);

  const debouncedTexto = useDebouncedValue(texto, 250);
  const { data: proveedores = [], isLoading } = useProveedoresQuery({
    texto: debouncedTexto || undefined,
    soloActivos,
    soloConDeuda,
  });
  const toggleMutation = useToggleProveedorMutation();

  const columns: readonly ColumnDef<ProveedorResponse>[] = [
    {
      key: "razon",
      header: "Proveedor",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.razonSocial}</span>
          <span className="text-xs text-muted-foreground">
            {row.nombreFantasia ? `${row.nombreFantasia} · ` : ""}
            {row.cuit ? `CUIT ${row.cuit} · ` : ""}
            {row.telefono}
          </span>
        </div>
      ),
    },
    {
      key: "saldo",
      header: "Saldo adeudado",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (
        <Badge variant={row.saldo > 0 ? "warning" : "secondary"}>
          {formatCurrency(row.saldo)}
        </Badge>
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
            cell: (row: ProveedorResponse) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.razonSocial}`}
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
                      ? `Desactivar ${row.razonSocial}`
                      : `Activar ${row.razonSocial}`
                  }
                  onClick={() => {
                    toggleMutation.mutate(
                      { id: row.id, activar: !row.activo },
                      {
                        onSuccess: () =>
                          toast.success(
                            row.activo
                              ? "Proveedor desactivado"
                              : "Proveedor activado",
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
        title="Proveedores"
        description="Padrón de proveedores y control de saldos pendientes (RN-COM-07)."
        actions={
          <Can permission="proveedores:gestionar">
            <Button
              onClick={() => {
                setEditing(null);
                setModalOpen(true);
              }}
            >
              <Plus />
              Nuevo proveedor
            </Button>
          </Can>
        }
      />

      <FilterBar>
        <FormField htmlFor="prov-buscar" label="Buscar" className="min-w-64 flex-1">
          <Input
            id="prov-buscar"
            placeholder="Razón social, fantasía o CUIT..."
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
        data={proveedores}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron proveedores."
      />

      <ProveedorModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        proveedor={editing}
      />
    </section>
  );
};
