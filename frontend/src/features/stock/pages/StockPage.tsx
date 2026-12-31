import { AlertTriangle, Download, MinusCircle, SlidersHorizontal } from "lucide-react";
import { useState } from "react";
import { Can, usePermission } from "@/features/auth";
import {
  useProductosQuery,
  useReposicionQuery,
  type ProductoResponse,
} from "@/features/catalogo";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { SearchableSelect } from "@/shared/components/SearchableSelect";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { exportToCsv } from "@/shared/utils/csvExport";
import { formatDateTime } from "@/shared/utils/formatters";
import { AjusteModal } from "../components/AjusteModal";
import { MermaModal } from "../components/MermaModal";
import { useKardexQuery } from "../hooks/useStock";
import type { MovimientoStockResponse } from "../types/stock.types";

export const StockPage = () => {
  const canSeeCost = usePermission({
    anyPermission: ["productos:gestionar", "compras:gestionar"],
  });
  const [tab, setTab] = useState<"kardex" | "reposicion">("kardex");
  const [productoId, setProductoId] = useState<number | null>(null);
  const [mermaOpen, setMermaOpen] = useState(false);
  const [ajusteOpen, setAjusteOpen] = useState(false);

  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const { data: kardex = [], isLoading: loadingKardex } = useKardexQuery(productoId);
  const { data: reposicion = [], isLoading: loadingReposicion } = useReposicionQuery();

  const kardexColumns: readonly ColumnDef<MovimientoStockResponse>[] = [
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha)}
        </span>
      ),
    },
    { key: "tipo", header: "Tipo", cell: (row) => <Badge variant="outline">{row.tipo}</Badge> },
    {
      key: "direccion",
      header: "Dirección",
      cell: (row) => (
        <Badge variant={row.direccion === "ENTRADA" ? "success" : "destructive"}>
          {row.direccion}
        </Badge>
      ),
    },
    {
      key: "cantidad",
      header: "Cantidad",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => row.cantidad,
    },
    {
      key: "motivo",
      header: "Motivo",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">{row.motivo ?? "—"}</span>
      ),
    },
    { key: "usuario", header: "Usuario", cell: (row) => row.usuarioNombre },
  ];

  const reposicionColumns: readonly ColumnDef<ProductoResponse>[] = [
    {
      key: "nombre",
      header: "Producto",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.categoriaNombre} · {row.rubroNombre}
          </span>
        </div>
      ),
    },
    {
      key: "actual",
      header: "Stock actual",
      headerClassName: "text-right",
      className: "text-right font-mono",
      cell: (row) => (
        <Badge variant="warning">
          {row.stockActual} {row.unidadMedida}
        </Badge>
      ),
    },
    {
      key: "minimo",
      header: "Stock mínimo",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => `${row.stockMinimo} ${row.unidadMedida}`,
    },
  ];

  const handleExportCsv = () => {
    if (tab === "reposicion") {
      exportToCsv(
        "reposicion-stock.csv",
        [
          { header: "SKU", value: (r) => r.sku ?? "" },
          { header: "Producto", value: (r) => r.nombre },
          { header: "Categoría", value: (r) => r.categoriaNombre },
          { header: "Rubro", value: (r) => r.rubroNombre },
          { header: "Stock actual", value: (r) => r.stockActual },
          { header: "Stock mínimo", value: (r) => r.stockMinimo },
          { header: "Unidad", value: (r) => r.unidadMedida },
          ...(canSeeCost
            ? [
                {
                  header: "Costo unitario",
                  value: (r: ProductoResponse) => r.precioCompra ?? "",
                },
              ]
            : []),
        ],
        reposicion,
      );
      return;
    }

    const producto = productos.find((p) => p.id === productoId);
    exportToCsv(
      `kardex-${producto?.sku ?? productoId ?? "producto"}.csv`,
      [
        { header: "Fecha", value: (r) => formatDateTime(r.fecha) },
        { header: "Tipo", value: (r) => r.tipo },
        { header: "Dirección", value: (r) => r.direccion },
        { header: "Cantidad", value: (r) => r.cantidad },
        { header: "Motivo", value: (r) => r.motivo ?? "" },
        { header: "Usuario", value: (r) => r.usuarioNombre },
      ],
      kardex,
    );
  };

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Stock y Kardex"
        description="Movimientos por producto, registro de mermas y ajustes, y alertas de reposición."
        actions={
          <>
            <Can anyPermission={["productos:gestionar", "compras:gestionar"]}>
              <Button
                variant="outline"
                size="sm"
                disabled={
                  tab === "reposicion"
                    ? reposicion.length === 0
                    : !productoId || kardex.length === 0
                }
                onClick={handleExportCsv}
              >
                <Download />
                Exportar CSV
              </Button>
            </Can>
            <Can permission="productos:gestionar">
              <Button variant="outline" onClick={() => setMermaOpen(true)}>
                <MinusCircle />
                Registrar merma
              </Button>
              <Button onClick={() => setAjusteOpen(true)}>
                <SlidersHorizontal />
                Registrar ajuste
              </Button>
            </Can>
          </>
        }
      />

      <FilterBar>
        <div className="flex gap-1 rounded-lg bg-muted p-1">
          <Button
            type="button"
            variant={tab === "kardex" ? "default" : "ghost"}
            size="sm"
            onClick={() => setTab("kardex")}
          >
            Kardex por producto
          </Button>
          <Button
            type="button"
            variant={tab === "reposicion" ? "default" : "ghost"}
            size="sm"
            onClick={() => setTab("reposicion")}
          >
            <AlertTriangle />
            Reposición ({reposicion.length})
          </Button>
        </div>

        {tab === "kardex" && (
          <FormField htmlFor="kardex-producto" label="Producto" className="min-w-72">
            <SearchableSelect
              id="kardex-producto"
              options={productos.map((p) => ({
                value: String(p.id),
                label: p.nombre,
                description: `Stock: ${p.stockActual} ${p.unidadMedida}`,
                keywords: `${p.sku ?? ""} ${p.plu ?? ""}`,
              }))}
              value={productoId ? String(productoId) : ""}
              onValueChange={(val) => setProductoId(val ? Number(val) : null)}
              placeholder="Seleccionar producto..."
              searchPlaceholder="Buscar por nombre, SKU o PLU..."
            />
          </FormField>
        )}
      </FilterBar>

      {tab === "kardex" ? (
        !productoId ? (
          <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
            Seleccioná un producto para consultar sus movimientos de stock.
          </p>
        ) : (
          <DataTable
            data={kardex}
            columns={kardexColumns}
            getRowKey={(row) => row.id}
            loading={loadingKardex}
            emptyMessage="Este producto aún no registra movimientos de stock."
          />
        )
      ) : (
        <DataTable
          data={reposicion}
          columns={reposicionColumns}
          getRowKey={(row) => row.id}
          loading={loadingReposicion}
          emptyMessage="Todos los productos están por encima de su stock mínimo."
        />
      )}

      <MermaModal
        open={mermaOpen}
        onOpenChange={setMermaOpen}
        defaultProductoId={productoId}
        productos={productos}
      />
      <AjusteModal
        open={ajusteOpen}
        onOpenChange={setAjusteOpen}
        defaultProductoId={productoId}
        productos={productos}
      />
    </section>
  );
};
