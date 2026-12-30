import {
  Barcode,
  DollarSign,
  History,
  Pencil,
  Plus,
  Power,
  PowerOff,
  Tag,
} from "lucide-react";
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
import { Input, Select } from "@/shared/components/ui/input";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { formatCurrency } from "@/shared/utils/formatters";
import { CambiarPreciosModal } from "../components/CambiarPreciosModal";
import { CodigosModal } from "../components/CodigosModal";
import { CrearProductoModal } from "../components/CrearProductoModal";
import { EditarProductoModal } from "../components/EditarProductoModal";
import { EtiquetasModal } from "../components/EtiquetasModal";
import { HistorialPreciosModal } from "../components/HistorialPreciosModal";
import { ProductoThumb } from "../components/ProductoThumb";
import {
  useCategoriasQuery,
  useProductosQuery,
  useRubrosQuery,
  useToggleProductoMutation,
} from "../hooks/useCatalogo";
import type { ProductoResponse } from "../types/catalogo.types";

export const ProductosPage = () => {
  const canManage = usePermission({ permission: "productos:gestionar" });
  const canSeeCost = usePermission({
    anyPermission: ["productos:gestionar", "compras:gestionar"],
  });
  const [texto, setTexto] = useState("");
  const [categoriaId, setCategoriaId] = useState("");
  const [rubroId, setRubroId] = useState("");
  const [soloActivos, setSoloActivos] = useState(false);

  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<ProductoResponse | null>(null);
  const [preciosTarget, setPreciosTarget] = useState<ProductoResponse | null>(null);
  const [codigosTarget, setCodigosTarget] = useState<ProductoResponse | null>(null);
  const [historialTarget, setHistorialTarget] = useState<ProductoResponse | null>(null);
  const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());
  const [etiquetasOpen, setEtiquetasOpen] = useState(false);

  const debouncedTexto = useDebouncedValue(texto, 250);
  const { data: categorias = [] } = useCategoriasQuery(true);
  const { data: rubros = [] } = useRubrosQuery(true);
  const { data: productos = [], isLoading } = useProductosQuery({
    texto: debouncedTexto || undefined,
    categoriaId: categoriaId ? Number(categoriaId) : undefined,
    rubroId: rubroId ? Number(rubroId) : undefined,
    soloActivos,
  });
  const toggleMutation = useToggleProductoMutation();

  const toggleSelection = (id: number) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const productosParaEtiquetas =
    selectedIds.size > 0
      ? productos.filter((p) => selectedIds.has(p.id))
      : productos;

  const columns: readonly ColumnDef<ProductoResponse>[] = [
    {
      key: "select",
      header: "",
      className: "w-9",
      cell: (row) => (
        <input
          type="checkbox"
          aria-label={`Seleccionar ${row.nombre}`}
          checked={selectedIds.has(row.id)}
          onChange={() => toggleSelection(row.id)}
          className="size-4 accent-primary"
        />
      ),
    },
    {
      key: "nombre",
      header: "Producto",
      cell: (row) => (
        <div className="flex items-center gap-3">
          <ProductoThumb
            nombre={row.nombre}
            imagenUrl={row.imagenUrl}
            categoriaNombre={row.categoriaNombre}
          />
          <div className="flex flex-col">
            <span className="font-medium">{row.nombre}</span>
            <span className="text-xs text-muted-foreground">
              {row.categoriaNombre} · {row.rubroNombre}
              {row.plu ? ` · PLU ${row.plu}` : ""}
              {row.sku ? ` · SKU ${row.sku}` : ""}
            </span>
          </div>
        </div>
      ),
    },
    ...(canSeeCost
      ? [
          {
            key: "compra",
            header: "Costo",
            headerClassName: "text-right",
            className: "text-right font-mono tabular-nums",
            cell: (row: ProductoResponse) =>
              row.precioCompra !== null ? formatCurrency(row.precioCompra) : "—",
          },
        ]
      : []),
    {
      key: "venta",
      header: "Precio venta",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.precioVenta),
    },
    {
      key: "stock",
      header: "Stock",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) =>
        row.controlaStock ? (
          <Badge variant={row.stockActual <= row.stockMinimo ? "warning" : "secondary"}>
            {row.stockActual} {row.unidadMedida}
          </Badge>
        ) : (
          <span className="text-xs text-muted-foreground">No controla</span>
        ),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => <StatusBadge active={row.activo} />,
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
            aria-label={`Códigos de ${row.nombre}`}
            onClick={() => setCodigosTarget(row)}
          >
            <Barcode />
          </Button>
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={`Historial de ${row.nombre}`}
            onClick={() => setHistorialTarget(row)}
          >
            <History />
          </Button>
          <Can permission="productos:gestionar">
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Precios de ${row.nombre}`}
              onClick={() => setPreciosTarget(row)}
            >
              <DollarSign />
            </Button>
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
                        row.activo ? "Producto desactivado" : "Producto activado",
                      ),
                    onError: (error) => toastApiError(error),
                  },
                );
              }}
            >
              {row.activo ? <PowerOff /> : <Power />}
            </Button>
          </Can>
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Productos"
        description="Catálogo maestro, precios con historial y códigos de barras/bultos."
        actions={
          <>
            <Button
              variant="outline"
              disabled={productos.length === 0}
              onClick={() => setEtiquetasOpen(true)}
            >
              <Tag />
              {selectedIds.size > 0
                ? `Etiquetas (${selectedIds.size})`
                : "Etiquetas"}
            </Button>
            <Can permission="productos:gestionar">
              <Button onClick={() => setCrearOpen(true)}>
                <Plus />
                Nuevo producto
              </Button>
            </Can>
          </>
        }
      />

      <FilterBar className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4">
        <FormField htmlFor="prod-texto" label="Buscar">
          <Input
            id="prod-texto"
            placeholder="Nombre, SKU, código..."
            value={texto}
            onChange={(event) => setTexto(event.target.value)}
          />
        </FormField>
        <FormField htmlFor="prod-cat" label="Categoría">
          <Select
            id="prod-cat"
            value={categoriaId}
            onChange={(event) => setCategoriaId(event.target.value)}
          >
            <option value="">Todas</option>
            {categorias.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nombre}
              </option>
            ))}
          </Select>
        </FormField>
        <FormField htmlFor="prod-rubro" label="Rubro">
          <Select
            id="prod-rubro"
            value={rubroId}
            onChange={(event) => setRubroId(event.target.value)}
          >
            <option value="">Todos</option>
            {rubros.map((r) => (
              <option key={r.id} value={r.id}>
                {r.nombre}
              </option>
            ))}
          </Select>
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
      </FilterBar>

      <DataTable
        data={productos}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron productos."
      />

      <CrearProductoModal
        open={crearOpen}
        onOpenChange={setCrearOpen}
        categorias={categorias}
        rubros={rubros}
      />
      <EditarProductoModal
        producto={editing}
        onClose={() => setEditing(null)}
        categorias={categorias}
        rubros={rubros}
      />
      <CambiarPreciosModal
        producto={preciosTarget}
        onClose={() => setPreciosTarget(null)}
      />
      <CodigosModal
        producto={codigosTarget}
        onClose={() => setCodigosTarget(null)}
        canManage={canManage}
      />
      <HistorialPreciosModal
        producto={historialTarget}
        onClose={() => setHistorialTarget(null)}
      />
      <EtiquetasModal
        open={etiquetasOpen}
        onOpenChange={setEtiquetasOpen}
        productos={productosParaEtiquetas}
      />
    </section>
  );
};
