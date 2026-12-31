import { Plus, Trash2 } from "lucide-react";
import { useMemo, useState } from "react";
import { toast } from "sonner";
import { useProductosQuery } from "@/features/catalogo";
import { useClientesQuery } from "@/features/clientes";
import { toastApiError } from "@/shared/api/apiError";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import {
  SearchableSelect,
  type SearchableSelectOption,
} from "@/shared/components/SearchableSelect";
import { Button } from "@/shared/components/ui/button";
import { Textarea } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import {
  useIdempotencyKey,
  useRotateKeyOnValuesChange,
} from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import { useCrearPedidoMutation } from "../hooks/usePedidos";

interface ItemDraft {
  productoId: number;
  nombre: string;
  unidadMedida: string;
  precioVenta: number;
  cantidad: number;
  stockActual: number;
  controlaStock: boolean;
}

interface CrearPedidoModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export const CrearPedidoModal = ({
  open,
  onOpenChange,
}: CrearPedidoModalProps) => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: clientes = [] } = useClientesQuery({ soloActivos: true });
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const crearMutation = useCrearPedidoMutation();

  const [clienteId, setClienteId] = useState("");
  const [selectedProductoId, setSelectedProductoId] = useState("");
  const [cantidadDraft, setCantidadDraft] = useState("1");
  const [nota, setNota] = useState("");
  const [items, setItems] = useState<ItemDraft[]>([]);

  const payloadSnapshot = useMemo(
    () => ({
      clienteId,
      nota,
      items: items.map((i) => [i.productoId, i.cantidad]),
    }),
    [clienteId, nota, items],
  );
  useRotateKeyOnValuesChange(payloadSnapshot, rotateKey);

  const clienteOptions = useMemo<SearchableSelectOption[]>(
    () =>
      clientes.map((c) => ({
        value: String(c.id),
        label: c.nombreCompleto,
        description: `DNI ${c.dni}`,
        keywords: c.dni,
      })),
    [clientes],
  );

  const productoOptions = useMemo<SearchableSelectOption[]>(
    () =>
      productos.map((p) => ({
        value: String(p.id),
        label: p.nombre,
        description: p.controlaStock
          ? `Stock: ${p.stockActual} ${p.unidadMedida}`
          : "Sin control de stock",
        keywords: `${p.sku ?? ""} ${p.plu ?? ""}`,
      })),
    [productos],
  );

  const resetForm = () => {
    setClienteId("");
    setSelectedProductoId("");
    setCantidadDraft("1");
    setNota("");
    setItems([]);
  };

  const handleClose = (nextOpen: boolean) => {
    if (!nextOpen) resetForm();
    onOpenChange(nextOpen);
  };

  const handleAddItem = () => {
    const prod = productos.find((p) => String(p.id) === selectedProductoId);
    const qty = Number(cantidadDraft);
    if (!prod) {
      toast.error("Seleccioná un producto para agregar.");
      return;
    }
    if (!Number.isFinite(qty) || qty <= 0) {
      toast.error("La cantidad debe ser mayor a cero.");
      return;
    }

    setItems((prev) => {
      const existing = prev.find((i) => i.productoId === prod.id);
      if (existing) {
        return prev.map((i) =>
          i.productoId === prod.id ? { ...i, cantidad: i.cantidad + qty } : i,
        );
      }
      return [
        ...prev,
        {
          productoId: prod.id,
          nombre: prod.nombre,
          unidadMedida: prod.unidadMedida,
          precioVenta: prod.precioVenta,
          cantidad: qty,
          stockActual: prod.stockActual,
          controlaStock: prod.controlaStock,
        },
      ];
    });
    setSelectedProductoId("");
    setCantidadDraft("1");
  };

  const handleUpdateCantidad = (productoId: number, qty: number | null) => {
    setItems((prev) =>
      prev.map((i) =>
        i.productoId === productoId ? { ...i, cantidad: qty ?? Number.NaN } : i,
      ),
    );
  };

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!clienteId) {
      toast.error("Seleccioná un cliente para el pedido.");
      return;
    }
    if (items.length === 0) {
      toast.error("Agregá al menos un producto al pedido.");
      return;
    }
    if (items.some((i) => !Number.isFinite(i.cantidad) || i.cantidad <= 0)) {
      toast.error("Revisá que todas las cantidades sean mayores a cero.");
      return;
    }

    crearMutation.mutate(
      {
        idempotencyKey,
        clienteId: Number(clienteId),
        nota: nota.trim() || null,
        items: items.map((i) => ({
          productoId: i.productoId,
          cantidad: i.cantidad,
        })),
      },
      {
        onSuccess: (pedido) => {
          toast.success(
            `Pedido #${pedido.id} creado (stock reservado para ${pedido.clienteNombre})`,
          );
          rotateKey();
          resetForm();
          onOpenChange(false);
        },
        onError: (error) => {
          toastApiError(error, "No se pudo crear el pedido.");
        },
      },
    );
  };

  const totalEstimado = items.reduce(
    (sum, i) =>
      sum + (Number.isFinite(i.cantidad) ? i.cantidad * i.precioVenta : 0),
    0,
  );

  return (
    <Modal
      open={open}
      onOpenChange={handleClose}
      title="Nuevo pedido"
      description="Al confirmar se descuenta y reserva el stock de los productos (sin cobrar hasta pasarlo por POS)."
      className="max-w-2xl"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <FormField htmlFor="pedido-cliente" label="Cliente">
          <SearchableSelect
            id="pedido-cliente"
            options={clienteOptions}
            value={clienteId}
            onValueChange={setClienteId}
            placeholder="Seleccionar cliente..."
            searchPlaceholder="Buscar por nombre o DNI..."
          />
        </FormField>

        <div className="flex flex-col gap-2 rounded-lg border border-border p-3">
          <div className="text-sm font-medium">Agregar productos</div>
          <div className="flex flex-col gap-2 sm:flex-row">
            <div className="min-w-0 flex-1">
              <SearchableSelect
                aria-label="Producto para pedido"
                options={productoOptions}
                value={selectedProductoId}
                onValueChange={setSelectedProductoId}
                placeholder="Seleccionar producto..."
                searchPlaceholder="Buscar por nombre, SKU o PLU..."
              />
            </div>
            <div className="flex gap-2">
              <DecimalInput
                aria-label="Cantidad a agregar"
                maxDecimals={3}
                value={cantidadDraft}
                onValueChange={(_, normalized) => setCantidadDraft(normalized)}
                className="w-28 text-right font-mono"
              />
              <Button
                type="button"
                variant="outline"
                size="icon"
                aria-label="Agregar producto"
                onClick={handleAddItem}
              >
                <Plus />
              </Button>
            </div>
          </div>

          {items.length > 0 && (
            <div className="mt-2 overflow-x-auto rounded-md border border-border">
              <table className="w-full text-sm">
                <thead className="bg-muted/50 text-xs text-muted-foreground">
                  <tr>
                    <th className="px-3 py-2 text-left font-medium">Producto</th>
                    <th className="w-28 px-3 py-2 text-right font-medium">Cantidad</th>
                    <th className="px-3 py-2 text-right font-medium">Est.</th>
                    <th className="w-10 px-2 py-2" />
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {items.map((item) => (
                    <tr key={item.productoId}>
                      <td className="px-3 py-2">
                        <div className="font-medium">{item.nombre}</div>
                        <div className="text-xs text-muted-foreground">
                          {item.controlaStock
                            ? `Disponible ahora: ${item.stockActual} ${item.unidadMedida}`
                            : "No controla stock"}
                        </div>
                      </td>
                      <td className="px-3 py-2">
                        <DecimalInput
                          aria-label={`Cantidad ${item.nombre}`}
                          maxDecimals={3}
                          value={item.cantidad}
                          onValueChange={(num) =>
                            handleUpdateCantidad(item.productoId, num)
                          }
                          className="text-right font-mono"
                        />
                      </td>
                      <td className="px-3 py-2 text-right font-mono tabular-nums">
                        {formatCurrency(
                          Number.isFinite(item.cantidad)
                            ? item.cantidad * item.precioVenta
                            : 0,
                        )}
                      </td>
                      <td className="px-2 py-2 text-right">
                        <Button
                          type="button"
                          variant="ghost"
                          size="icon-sm"
                          aria-label={`Quitar ${item.nombre}`}
                          onClick={() =>
                            setItems((prev) =>
                              prev.filter((i) => i.productoId !== item.productoId),
                            )
                          }
                        >
                          <Trash2 />
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              <div className="flex justify-end border-t border-border bg-muted/30 px-3 py-2 text-xs text-muted-foreground">
                Total estimado (precio vigente hoy):{" "}
                <span className="ml-2 font-mono font-semibold text-foreground">
                  {formatCurrency(totalEstimado)}
                </span>
              </div>
            </div>
          )}
        </div>

        <FormField htmlFor="pedido-nota" label="Nota adicional (opcional)">
          <Textarea
            id="pedido-nota"
            rows={2}
            maxLength={1000}
            value={nota}
            onChange={(e) => setNota(e.target.value)}
            placeholder="Ej. Si no queda marca X reemplazar por Y, retira después de las 18 hs..."
          />
        </FormField>

        <FormActions
          onCancel={() => handleClose(false)}
          submitLabel="Crear pedido y reservar"
          loadingLabel="Creando..."
          loading={crearMutation.isPending}
        />
      </form>
    </Modal>
  );
};
