import { Ban, CreditCard, Eye, Plus } from "lucide-react";
import { useState } from "react";
import { Link } from "react-router";
import { useProveedoresQuery } from "@/features/proveedores";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { AnularCompraModal } from "../components/AnularCompraModal";
import { DetalleCompraModal } from "../components/DetalleCompraModal";
import { PagoCompraModal } from "../components/PagoCompraModal";
import { useComprasQuery } from "../hooks/useCompras";
import type { CompraResponse, EstadoPago } from "../types/compras.types";

const pagoBadgeVariant = (estado: EstadoPago) =>
  estado === "PAGADO" ? "success" : estado === "PARCIAL" ? "warning" : "secondary";

export const ComprasPage = () => {
  const [proveedorId, setProveedorId] = useState("");
  const [detailId, setDetailId] = useState<number | null>(null);
  const [pagoTarget, setPagoTarget] = useState<CompraResponse | null>(null);
  const [anularTarget, setAnularTarget] = useState<CompraResponse | null>(null);

  const { data: proveedores = [] } = useProveedoresQuery();
  const { data: compras = [], isLoading } = useComprasQuery(
    proveedorId ? Number(proveedorId) : undefined,
  );

  const columns: readonly ColumnDef<CompraResponse>[] = [
    {
      key: "id",
      header: "Compra",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-mono text-xs font-medium">#{row.id}</span>
          <span className="text-xs text-muted-foreground">
            {row.nroComprobante ?? "Sin comprobante"}
          </span>
        </div>
      ),
    },
    { key: "proveedor", header: "Proveedor", cell: (row) => row.proveedorRazonSocial },
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha)}
        </span>
      ),
    },
    {
      key: "total",
      header: "Total",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.total),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <div className="flex flex-wrap gap-1">
          <StatusBadge
            active={row.estado === "CONFIRMADA"}
            activeLabel="CONFIRMADA"
            inactiveLabel="ANULADA"
          />
          {row.estado === "CONFIRMADA" && (
            <Badge variant={pagoBadgeVariant(row.estadoPago)}>
              {row.estadoPago}
            </Badge>
          )}
        </div>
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
            aria-label={`Ver compra ${row.id}`}
            onClick={() => setDetailId(row.id)}
          >
            <Eye />
          </Button>
          {row.estado === "CONFIRMADA" && row.estadoPago !== "PAGADO" && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Pagar compra ${row.id}`}
              onClick={() => setPagoTarget(row)}
            >
              <CreditCard />
            </Button>
          )}
          {row.estado === "CONFIRMADA" && row.estadoPago === "PENDIENTE" && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Anular compra ${row.id}`}
              onClick={() => setAnularTarget(row)}
            >
              <Ban />
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Compras"
        description="Ingreso de mercadería por bulto, pagos a proveedores y anulaciones."
        actions={
          <Button render={<Link to="/admin/compras/nueva" />} nativeButton={false}>
            <Plus />
            Nueva compra
          </Button>
        }
      />

      <FilterBar>
        <FormField htmlFor="compras-prov" label="Proveedor" className="min-w-64">
          <SearchableSelect
            id="compras-prov"
            options={proveedores.map((p) => ({
              value: String(p.id),
              label: p.razonSocial,
              description: p.cuit ? `CUIT ${p.cuit}` : (p.nombreFantasia ?? undefined),
              keywords: `${p.nombreFantasia ?? ""} ${p.cuit ?? ""}`,
            }))}
            value={proveedorId}
            onValueChange={setProveedorId}
            emptyOptionLabel="Todos"
            searchPlaceholder="Buscar por nombre o CUIT..."
          />
        </FormField>
      </FilterBar>

      <DataTable
        data={compras}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron compras."
      />

      <DetalleCompraModal compraId={detailId} onClose={() => setDetailId(null)} />
      <PagoCompraModal compra={pagoTarget} onClose={() => setPagoTarget(null)} />
      <AnularCompraModal compra={anularTarget} onClose={() => setAnularTarget(null)} />
    </section>
  );
};
