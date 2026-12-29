import { zodResolver } from "@hookform/resolvers/zod";
import {
  Barcode,
  DollarSign,
  History,
  Pencil,
  Plus,
  Power,
  PowerOff,
  Trash2,
} from "lucide-react";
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
import { Input, Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useAgregarCodigoMutation,
  useCambiarPreciosMutation,
  useCategoriasQuery,
  useCodigosProductoQuery,
  useCrearProductoMutation,
  useEditarProductoMutation,
  useEliminarCodigoMutation,
  useHistorialPreciosQuery,
  useProductosQuery,
  useRubrosQuery,
  useToggleProductoMutation,
} from "../hooks/useCatalogo";
import {
  cambiarPreciosSchema,
  crearProductoSchema,
  editarProductoSchema,
  productoCodigoSchema,
  type CambiarPreciosFormValues,
  type CrearProductoFormValues,
  type EditarProductoFormValues,
  type ProductoCodigoFormValues,
} from "../schemas/catalogo.schema";
import type {
  CategoriaResponse,
  ProductoResponse,
  RubroResponse,
} from "../types/catalogo.types";

const CrearProductoModal = ({
  open,
  onOpenChange,
  categorias,
  rubros,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  categorias: readonly CategoriaResponse[];
  rubros: readonly RubroResponse[];
}) => {
  const crearMutation = useCrearProductoMutation();
  const form = useForm<CrearProductoFormValues>({
    resolver: zodResolver(crearProductoSchema),
    defaultValues: {
      nombre: "",
      sku: "",
      categoriaId: "",
      rubroId: "",
      plu: "",
      unidadMedida: "UNIDAD",
      precioCompra: 0,
      precioVenta: 0,
      stockMinimo: 0,
      controlaStock: true,
    },
  });

  const dynamicOptions = useMemo(
    () => ({
      categoriaId: categorias.map((c) => ({ label: c.nombre, value: String(c.id) })),
      rubroId: rubros.map((r) => ({ label: r.nombre, value: String(r.id) })),
    }),
    [categorias, rubros],
  );

  const onSubmit = (values: CrearProductoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        sku: values.sku || null,
        categoriaId: Number(values.categoriaId),
        rubroId: Number(values.rubroId),
        plu: values.plu ? Number(values.plu) : null,
        unidadMedida: values.unidadMedida,
        precioCompra: values.precioCompra,
        precioVenta: values.precioVenta,
        controlaStock: values.controlaStock,
        stockMinimo: values.stockMinimo,
      },
      {
        onSuccess: () => {
          toast.success("Producto creado correctamente");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(crearProductoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Nuevo producto"
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={crearProductoSchema}
          form={form}
          dynamicOptions={dynamicOptions}
          className="grid grid-cols-1 gap-4 md:grid-cols-2"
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
            {crearMutation.isPending ? "Creando..." : "Crear producto"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const EditarProductoModal = ({
  producto,
  onClose,
  categorias,
  rubros,
}: {
  producto: ProductoResponse | null;
  onClose: () => void;
  categorias: readonly CategoriaResponse[];
  rubros: readonly RubroResponse[];
}) => {
  const editarMutation = useEditarProductoMutation();
  const form = useForm<EditarProductoFormValues>({
    resolver: zodResolver(editarProductoSchema),
    values: producto
      ? {
          nombre: producto.nombre,
          sku: producto.sku ?? "",
          categoriaId: String(producto.categoriaId),
          rubroId: String(producto.rubroId),
          plu: producto.plu ? String(producto.plu) : "",
          unidadMedida: producto.unidadMedida,
          stockMinimo: producto.stockMinimo,
          controlaStock: producto.controlaStock,
        }
      : undefined,
  });

  const dynamicOptions = useMemo(
    () => ({
      categoriaId: categorias.map((c) => ({ label: c.nombre, value: String(c.id) })),
      rubroId: rubros.map((r) => ({ label: r.nombre, value: String(r.id) })),
    }),
    [categorias, rubros],
  );

  const onSubmit = (values: EditarProductoFormValues) => {
    if (!producto) return;
    editarMutation.mutate(
      {
        id: producto.id,
        payload: {
          nombre: values.nombre,
          sku: values.sku || null,
          categoriaId: Number(values.categoriaId),
          rubroId: Number(values.rubroId),
          plu: values.plu ? Number(values.plu) : null,
          unidadMedida: values.unidadMedida,
          controlaStock: values.controlaStock,
          stockMinimo: values.stockMinimo,
        },
      },
      {
        onSuccess: () => {
          toast.success("Producto actualizado");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarProductoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar producto"
      description={producto?.nombre}
      size="lg"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={editarProductoSchema}
          form={form}
          dynamicOptions={dynamicOptions}
          className="grid grid-cols-1 gap-4 md:grid-cols-2"
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={editarMutation.isPending}>
            {editarMutation.isPending ? "Guardando..." : "Guardar cambios"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const CambiarPreciosModal = ({
  producto,
  onClose,
}: {
  producto: ProductoResponse | null;
  onClose: () => void;
}) => {
  const cambiarMutation = useCambiarPreciosMutation();
  const form = useForm<CambiarPreciosFormValues>({
    resolver: zodResolver(cambiarPreciosSchema),
    values: producto
      ? {
          precioCompra: producto.precioCompra,
          precioVenta: producto.precioVenta,
        }
      : undefined,
  });

  const onSubmit = (values: CambiarPreciosFormValues) => {
    if (!producto) return;
    cambiarMutation.mutate(
      { id: producto.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Precios actualizados y registrados en historial");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(cambiarPreciosSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Actualizar precios"
      description={producto?.nombre}
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={cambiarPreciosSchema} form={form} />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={cambiarMutation.isPending}>
            {cambiarMutation.isPending ? "Guardando..." : "Actualizar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const CodigosModal = ({
  producto,
  onClose,
  canManage,
}: {
  producto: ProductoResponse | null;
  onClose: () => void;
  canManage: boolean;
}) => {
  const { data: codigos = [], isLoading } = useCodigosProductoQuery(
    producto?.id ?? null,
  );
  const agregarMutation = useAgregarCodigoMutation();
  const eliminarMutation = useEliminarCodigoMutation();

  const form = useForm<ProductoCodigoFormValues>({
    resolver: zodResolver(productoCodigoSchema),
    defaultValues: { codigo: "", unidadesPorBulto: 1, precioEspecial: "" },
  });

  const onSubmit = (values: ProductoCodigoFormValues) => {
    if (!producto) return;
    agregarMutation.mutate(
      {
        id: producto.id,
        payload: {
          codigo: values.codigo,
          unidadesPorBulto: values.unidadesPorBulto,
          precioEspecial: values.precioEspecial
            ? Number(values.precioEspecial)
            : null,
        },
      },
      {
        onSuccess: () => {
          toast.success("Código agregado");
          form.reset({ codigo: "", unidadesPorBulto: 1, precioEspecial: "" });
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(productoCodigoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Códigos de barras y bultos"
      description={producto?.nombre}
      size="lg"
    >
      <div className="flex flex-col gap-4">
        <div className="overflow-x-auto rounded-lg border border-border">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-border bg-muted/50 text-xs text-muted-foreground uppercase">
                <th className="px-3 py-2">Código</th>
                <th className="px-3 py-2 text-right">Unid. / bulto</th>
                <th className="px-3 py-2 text-right">Precio especial</th>
                <th className="px-3 py-2 text-right">Precio presentación</th>
                {canManage && <th className="w-12 px-3 py-2" />}
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {isLoading ? (
                <tr>
                  <td colSpan={5} className="px-3 py-4 text-center text-muted-foreground">
                    Cargando códigos...
                  </td>
                </tr>
              ) : codigos.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-3 py-4 text-center text-muted-foreground">
                    No tiene códigos registrados.
                  </td>
                </tr>
              ) : (
                codigos.map((c) => (
                  <tr key={c.id}>
                    <td className="px-3 py-2 font-mono">{c.codigo}</td>
                    <td className="px-3 py-2 text-right font-mono">
                      {c.unidadesPorBulto}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {c.precioEspecial !== null
                        ? formatCurrency(c.precioEspecial)
                        : "—"}
                    </td>
                    <td className="px-3 py-2 text-right font-mono font-medium">
                      {formatCurrency(c.precioPresentacion)}
                    </td>
                    {canManage && (
                      <td className="px-3 py-2 text-right">
                        <Button
                          variant="ghost"
                          size="icon-xs"
                          aria-label={`Eliminar código ${c.codigo}`}
                          onClick={() => {
                            if (!producto) return;
                            eliminarMutation.mutate(
                              { id: producto.id, codigoId: c.id },
                              {
                                onSuccess: () => toast.success("Código eliminado"),
                                onError: (error) => toastApiError(error),
                              },
                            );
                          }}
                        >
                          <Trash2 />
                        </Button>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        {canManage && (
          <form
            onSubmit={form.handleSubmit(onSubmit)}
            noValidate
            autoComplete="off"
            className="flex flex-col gap-3 rounded-lg border border-border bg-muted/20 p-4"
          >
            <h3 className="text-sm font-semibold">Agregar código / bulto</h3>
            <SchemaFields
              schema={productoCodigoSchema}
              form={form}
              className="grid grid-cols-1 gap-3 md:grid-cols-3"
            />
            <div className="flex justify-end">
              <Button
                type="submit"
                size="sm"
                disabled={agregarMutation.isPending}
              >
                <Plus />
                Agregar código
              </Button>
            </div>
          </form>
        )}
      </div>
    </Modal>
  );
};

const HistorialPreciosModal = ({
  producto,
  onClose,
}: {
  producto: ProductoResponse | null;
  onClose: () => void;
}) => {
  const { data: historial = [], isLoading } = useHistorialPreciosQuery(
    producto?.id ?? null,
  );

  return (
    <Modal
      open={Boolean(producto)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Historial de precios"
      description={producto?.nombre}
      size="lg"
    >
      <div className="overflow-x-auto rounded-lg border border-border">
        <table className="w-full text-left text-xs">
          <thead>
            <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
              <th className="px-3 py-2">Fecha</th>
              <th className="px-3 py-2">Usuario</th>
              <th className="px-3 py-2 text-right">Compra</th>
              <th className="px-3 py-2 text-right">Venta</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {isLoading ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Cargando historial...
                </td>
              </tr>
            ) : historial.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Sin cambios de precio registrados.
                </td>
              </tr>
            ) : (
              historial.map((h) => (
                <tr key={h.id}>
                  <td className="px-3 py-2 text-muted-foreground">
                    {formatDateTime(h.fecha)}
                  </td>
                  <td className="px-3 py-2">{h.usuarioNombre}</td>
                  <td className="px-3 py-2 text-right font-mono">
                    {formatCurrency(h.precioCompraAnterior)} →{" "}
                    <span className="font-semibold">
                      {formatCurrency(h.precioCompraNuevo)}
                    </span>
                  </td>
                  <td className="px-3 py-2 text-right font-mono">
                    {formatCurrency(h.precioVentaAnterior)} →{" "}
                    <span className="font-semibold">
                      {formatCurrency(h.precioVentaNuevo)}
                    </span>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </Modal>
  );
};

export const ProductosPage = () => {
  const canManage = usePermission({ permission: "productos:gestionar" });
  const [texto, setTexto] = useState("");
  const [categoriaId, setCategoriaId] = useState<string>("");
  const [rubroId, setRubroId] = useState<string>("");
  const [soloActivos, setSoloActivos] = useState(false);

  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<ProductoResponse | null>(null);
  const [preciosTarget, setPreciosTarget] = useState<ProductoResponse | null>(
    null,
  );
  const [codigosTarget, setCodigosTarget] = useState<ProductoResponse | null>(
    null,
  );
  const [historialTarget, setHistorialTarget] =
    useState<ProductoResponse | null>(null);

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

  const columns: readonly ColumnDef<ProductoResponse>[] = [
    {
      key: "nombre",
      header: "Producto",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.categoriaNombre} · {row.rubroNombre}
            {row.plu ? ` · PLU ${row.plu}` : ""}
            {row.sku ? ` · SKU ${row.sku}` : ""}
          </span>
        </div>
      ),
    },
    {
      key: "compra",
      header: "Costo",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.precioCompra),
    },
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
          <Badge
            variant={
              row.stockActual <= row.stockMinimo ? "warning" : "secondary"
            }
          >
            {row.stockActual} {row.unidadMedida}
          </Badge>
        ) : (
          <span className="text-xs text-muted-foreground">No controla</span>
        ),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activo" : "Inactivo"}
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
              aria-label={
                row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`
              }
              onClick={() => {
                toggleMutation.mutate(
                  { id: row.id, activar: !row.activo },
                  {
                    onSuccess: () =>
                      toast.success(
                        row.activo
                          ? "Producto desactivado"
                          : "Producto activado",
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
          <Can permission="productos:gestionar">
            <Button onClick={() => setCrearOpen(true)}>
              <Plus />
              Nuevo producto
            </Button>
          </Can>
        }
      />

      <div className="grid grid-cols-1 gap-3 rounded-xl border border-border bg-card p-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="flex flex-col gap-1">
          <Label htmlFor="prod-texto">Buscar</Label>
          <Input
            id="prod-texto"
            placeholder="Nombre, SKU, código..."
            value={texto}
            onChange={(event) => setTexto(event.target.value)}
          />
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="prod-cat">Categoría</Label>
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
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="prod-rubro">Rubro</Label>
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
        </div>
        <div className="flex items-end pb-2">
          <label className="flex cursor-pointer items-center gap-2 text-sm text-muted-foreground">
            <input
              type="checkbox"
              checked={soloActivos}
              onChange={(event) => setSoloActivos(event.target.checked)}
              className="size-4 accent-primary"
            />
            Solo activos
          </label>
        </div>
      </div>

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
    </section>
  );
};
