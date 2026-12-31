import { Eye, Plus, Search, ShoppingCart } from "lucide-react";
import { useMemo, useState } from "react";
import { useNavigate } from "react-router";
import { useConfiguracionQuery } from "@/features/configuracion";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { formatDateTime } from "@/shared/utils/formatters";
import { CrearPedidoModal } from "../components/CrearPedidoModal";
import { PedidoDetalleModal } from "../components/PedidoDetalleModal";
import { PedidoEstadoBadge } from "../components/PedidoEstadoBadge";
import { usePedidosQuery } from "../hooks/usePedidos";
import type { EstadoPedido, PedidoResponse } from "../types/pedidos.types";

export const PedidosPage = () => {
  const navigate = useNavigate();
  const { data: configuracion } = useConfiguracionQuery();

  const [estadoFiltro, setEstadoFiltro] = useState<EstadoPedido | "">("");
  const [busqueda, setBusqueda] = useState("");
  const [crearOpen, setCrearOpen] = useState(false);
  const [detalle, setDetalle] = useState<PedidoResponse | null>(null);

  const { data: pedidos = [], isLoading } = usePedidosQuery({
    estado: estadoFiltro || undefined,
  });

  const pedidosFiltrados = useMemo(() => {
    const term = busqueda.trim().toLowerCase();
    if (!term) return pedidos;
    return pedidos.filter(
      (p) =>
        String(p.id).includes(term) ||
        p.clienteNombre.toLowerCase().includes(term) ||
        p.clienteDni.toLowerCase().includes(term) ||
        (p.nota ?? "").toLowerCase().includes(term),
    );
  }, [pedidos, busqueda]);

  const cargarEnPos = (pedido: PedidoResponse) => {
    setDetalle(null);
    navigate(`/pos?pedidoId=${pedido.id}`);
  };

  const columns: ColumnDef<PedidoResponse>[] = [
    {
      key: "id",
      header: "#",
      sortValue: (p) => p.id,
      cell: (p) => (
        <span className="font-mono text-xs text-muted-foreground">#{p.id}</span>
      ),
    },
    {
      key: "cliente",
      header: "Cliente",
      sortValue: (p) => p.clienteNombre,
      cell: (p) => (
        <div>
          <div className="font-medium">{p.clienteNombre}</div>
          <div className="text-xs text-muted-foreground">DNI {p.clienteDni}</div>
        </div>
      ),
    },
    {
      key: "items",
      header: "Productos",
      sortValue: (p) => p.items.length,
      cell: (p) => (
        <div className="text-sm">
          <span>
            {p.items.length} {p.items.length === 1 ? "ítem" : "ítems"}
          </span>
          {p.nota && (
            <div className="max-w-xs truncate text-xs text-muted-foreground">
              Nota: {p.nota}
            </div>
          )}
        </div>
      ),
    },
    {
      key: "estado",
      header: "Estado",
      sortValue: (p) => p.estado,
      cell: (p) => <PedidoEstadoBadge estado={p.estado} />,
    },
    {
      key: "fechaCreacion",
      header: "Fecha",
      sortValue: (p) => p.fechaCreacion,
      cell: (p) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(p.fechaCreacion, configuracion?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      cell: (p) => {
        const activo = p.estado === "PENDIENTE" || p.estado === "LISTO";
        return (
          <div className="flex items-center justify-end gap-1">
            <Button
              type="button"
              variant="ghost"
              size="icon-sm"
              aria-label={`Ver pedido ${p.id}`}
              onClick={() => setDetalle(p)}
            >
              <Eye />
            </Button>
            {activo && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={() => cargarEnPos(p)}
              >
                <ShoppingCart />
                POS
              </Button>
            )}
          </div>
        );
      },
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Pedidos de clientes"
        description="Encargos con stock reservado. Se descuentan definitivamente y se cobran al cargarlos en el mostrador POS."
        actions={
          <Button onClick={() => setCrearOpen(true)}>
            <Plus />
            Nuevo pedido
          </Button>
        }
      />

      <FilterBar>
        <FormField htmlFor="pedidos-buscar" label="Buscar">
          <div className="relative">
            <Search className="pointer-events-none absolute top-1/2 left-2.5 size-4 -translate-y-1/2 text-muted-foreground" />
            <Input
              id="pedidos-buscar"
              type="search"
              placeholder="#, nombre, DNI o nota..."
              value={busqueda}
              onChange={(e) => setBusqueda(e.target.value)}
              className="pl-8"
            />
          </div>
        </FormField>
        <FormField htmlFor="pedidos-estado" label="Estado">
          <Select
            id="pedidos-estado"
            value={estadoFiltro}
            onChange={(e) =>
              setEstadoFiltro(e.target.value as EstadoPedido | "")
            }
          >
            <option value="">Todos</option>
            <option value="PENDIENTE">Pendiente</option>
            <option value="LISTO">Listo</option>
            <option value="ENTREGADO">Entregado</option>
            <option value="CANCELADO">Cancelado</option>
          </Select>
        </FormField>
      </FilterBar>

      <DataTable
        data={pedidosFiltrados}
        columns={columns}
        getRowKey={(p) => p.id}
        loading={isLoading}
        emptyMessage="No hay pedidos registrados para el filtro seleccionado."
      />

      <CrearPedidoModal open={crearOpen} onOpenChange={setCrearOpen} />
      <PedidoDetalleModal
        pedido={detalle}
        onClose={() => setDetalle(null)}
        onCargarEnPos={cargarEnPos}
      />
    </section>
  );
};
