import {
  Banknote,
  Plus,
  Printer,
  RotateCcw,
  ScanBarcode,
  ShoppingCart,
  Trash2,
} from "lucide-react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { Link } from "react-router";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import { useMediosPagoQuery, useMiSesionActivaQuery } from "@/features/cajas";
import {
  catalogoApi,
  useProductosQuery,
  useRubrosQuery,
} from "@/features/catalogo";
import { useClientesQuery } from "@/features/clientes";
import { useConfiguracionQuery } from "@/features/configuracion";
import { toastApiError } from "@/shared/api/apiError";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useBarcodeScanner } from "@/shared/hooks/useBarcodeScanner";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency } from "@/shared/utils/formatters";
import { TicketImprimible } from "../components/TicketImprimible";
import { useCrearVentaMutation, useSimularVentaMutation } from "../hooks/useVentas";
import type {
  CrearVentaItemRequest,
  CrearVentaPagoRequest,
  SimularVentaResponse,
  VentaResponse,
} from "../types/ventas.types";

interface CartLine {
  uid: string;
  productoId: number | null;
  productoCodigoId: number | null;
  descripcion: string;
  rubroId: number | null;
  cantidad: number;
  precioUnitario: number | null;
}

interface PaymentLine {
  uid: string;
  medioPagoId: string;
  montoBase: number;
  omitirAjuste: boolean;
}

const toItemRequests = (items: readonly CartLine[]): CrearVentaItemRequest[] =>
  items.map((item) => ({
    productoId: item.productoId,
    productoCodigoId: item.productoCodigoId,
    descripcion: item.productoId === null ? item.descripcion : null,
    rubroId: item.rubroId,
    cantidad: item.cantidad,
    precioUnitario: item.productoId === null ? item.precioUnitario : null,
  }));

const toCents = (value: number): number => Math.round(value * 100);

export const PosPage = () => {
  const canOmitirAjuste = usePermission({
    anyPermission: ["cajas:gestionar", "ventas:anular"],
  });

  const scanInputRef = useRef<HTMLInputElement>(null);
  const nextUidRef = useRef(1);
  const getUid = () => String(nextUidRef.current++);

  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: sesionActiva, isLoading: loadingSesion } =
    useMiSesionActivaQuery(true);
  const { data: mediosPago = [] } = useMediosPagoQuery(true);
  const { data: clientes = [] } = useClientesQuery({ soloActivos: true });
  const { data: rubros = [] } = useRubrosQuery(true);
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const { data: configuracion } = useConfiguracionQuery();

  const simularMutation = useSimularVentaMutation();
  const crearVentaMutation = useCrearVentaMutation();

  const [scanCode, setScanCode] = useState("");
  const [busqueda, setBusqueda] = useState("");
  const [cart, setCart] = useState<CartLine[]>([]);
  const [simulacion, setSimulacion] = useState<SimularVentaResponse | null>(
    null,
  );
  const [clienteId, setClienteId] = useState<string>("");

  // Modal ítem libre
  const [libreOpen, setLibreOpen] = useState(false);
  const [libreDesc, setLibreDesc] = useState("");
  const [libreRubroId, setLibreRubroId] = useState("");
  const [librePrecio, setLibrePrecio] = useState("");
  const [libreCantidad, setLibreCantidad] = useState("1");

  // Modal cobro
  const [cobroOpen, setCobroOpen] = useState(false);
  const [pagos, setPagos] = useState<PaymentLine[]>([]);
  const [efectivoRecibido, setEfectivoRecibido] = useState<string>("");

  // Ticket post-cobro
  const [ticketVenta, setTicketVenta] = useState<VentaResponse | null>(null);
  const [ticketWidth, setTicketWidth] = useState<58 | 80>(80);

  const simularMutate = simularMutation.mutate;

  const subtotalCents = toCents(simulacion?.subtotal ?? 0);
  const sumPagosBaseCents = toCents(
    pagos.reduce(
      (sum, p) => sum + (Number.isFinite(p.montoBase) ? p.montoBase : 0),
      0,
    ),
  );
  const pagosCubrenSubtotal =
    cart.length > 0 &&
    pagos.length > 0 &&
    pagos.every((p) => p.medioPagoId && p.montoBase > 0) &&
    sumPagosBaseCents === subtotalCents;

  const openCobroModal = () => {
    const defaultMedio =
      mediosPago.find((m) => m.formaPago === "EFECTIVO") ?? mediosPago[0];
    setPagos([
      {
        uid: getUid(),
        medioPagoId: defaultMedio ? String(defaultMedio.id) : "",
        montoBase: simulacion?.subtotal ?? 0,
        omitirAjuste: false,
      },
    ]);
    setEfectivoRecibido("");
    setCobroOpen(true);
  };

  // Fuente única de cálculo (CU-VEN-04):
  // - Mientras se escanean ítems: llamar /simular con pagos omitidos.
  // - Cuando el desglose base iguala subtotal: llamar /simular con pagos para calcular recargos/descuentos.
  useEffect(() => {
    if (cart.length === 0) {
      return;
    }

    const itemsPayload = toItemRequests(cart);
    const pagosPayload: CrearVentaPagoRequest[] | undefined =
      cobroOpen && pagosCubrenSubtotal
        ? pagos.map((p) => ({
            medioPagoId: Number(p.medioPagoId),
            montoBase: p.montoBase,
            omitirAjuste: canOmitirAjuste ? p.omitirAjuste : false,
          }))
        : undefined;

    simularMutate(
      { items: itemsPayload, pagos: pagosPayload },
      {
        onSuccess: (res) => setSimulacion(res),
        onError: (error) => toastApiError(error),
      },
    );
  }, [cart, cobroOpen, pagos, pagosCubrenSubtotal, canOmitirAjuste, simularMutate]);

  // Atajos de teclado: F2 escáner, F4 cobrar
  useEffect(() => {
    const handleShortcuts = (event: KeyboardEvent) => {
      if (event.key === "F2") {
        event.preventDefault();
        scanInputRef.current?.focus();
      } else if (event.key === "F4" && cart.length > 0 && sesionActiva) {
        event.preventDefault();
        openCobroModal();
      }
    };
    window.addEventListener("keydown", handleShortcuts);
    return () => window.removeEventListener("keydown", handleShortcuts);
  });

  const addProductCode = useCallback(async (rawCode: string) => {
    const codigo = rawCode.trim();
    if (!codigo) return;

    try {
      const pc = await catalogoApi.buscarPorCodigo(codigo);
      setCart((prev) => {
        const existingIndex = prev.findIndex(
          (line) =>
            line.productoId === pc.productoId &&
            line.productoCodigoId === pc.id,
        );
        if (existingIndex >= 0) {
          return prev.map((line, idx) =>
            idx === existingIndex
              ? { ...line, cantidad: line.cantidad + 1 }
              : line,
          );
        }
        return [
          ...prev,
          {
            uid: getUid(),
            productoId: pc.productoId,
            productoCodigoId: pc.id,
            descripcion: pc.productoNombre,
            rubroId: pc.rubroId,
            cantidad: 1,
            precioUnitario: null,
          },
        ];
      });
      rotateKey();
      setScanCode("");
    } catch (error) {
      toastApiError(error, `Código "${codigo}" no encontrado`);
    }
  }, [rotateKey]);

  useBarcodeScanner({
    enabled: Boolean(sesionActiva) && !cobroOpen && !libreOpen && !ticketVenta,
    onScan: (code) => {
      void addProductCode(code);
    },
  });

  const filteredProductos = useMemo(() => {
    const term = busqueda.trim().toLowerCase();
    if (!term) return [];
    return productos
      .filter(
        (p) =>
          p.nombre.toLowerCase().includes(term) ||
          (p.sku?.toLowerCase().includes(term) ?? false) ||
          String(p.plu ?? "").includes(term),
      )
      .slice(0, 8);
  }, [productos, busqueda]);

  const addProductoManual = (productoId: number, nombre: string, rubroId: number) => {
    setCart((prev) => {
      const existingIndex = prev.findIndex(
        (line) => line.productoId === productoId && line.productoCodigoId === null,
      );
      if (existingIndex >= 0) {
        return prev.map((line, idx) =>
          idx === existingIndex
            ? { ...line, cantidad: line.cantidad + 1 }
            : line,
        );
      }
      return [
        ...prev,
        {
          uid: getUid(),
          productoId,
          productoCodigoId: null,
          descripcion: nombre,
          rubroId,
          cantidad: 1,
          precioUnitario: null,
        },
      ];
    });
    rotateKey();
    setBusqueda("");
    scanInputRef.current?.focus();
  };

  const handleAddLibre = () => {
    const precio = Number(librePrecio);
    const cantidad = Number(libreCantidad);
    if (!libreDesc.trim() || !libreRubroId || !Number.isFinite(precio) || precio < 0 || !Number.isFinite(cantidad) || cantidad <= 0) {
      toast.error("Completá descripción, rubro, cantidad y precio válidos.");
      return;
    }
    setCart((prev) => [
      ...prev,
      {
        uid: getUid(),
        productoId: null,
        productoCodigoId: null,
        descripcion: libreDesc.trim(),
        rubroId: Number(libreRubroId),
        cantidad,
        precioUnitario: precio,
      },
    ]);
    rotateKey();
    setLibreDesc("");
    setLibrePrecio("");
    setLibreCantidad("1");
    setLibreOpen(false);
  };

  const updateLineCantidad = (uid: string, nextCantidad: number) => {
    if (!Number.isFinite(nextCantidad) || nextCantidad <= 0) return;
    setCart((prev) =>
      prev.map((item) =>
        item.uid === uid ? { ...item, cantidad: nextCantidad } : item,
      ),
    );
    rotateKey();
  };

  const removeLine = (uid: string) => {
    setCart((prev) => {
      const next = prev.filter((item) => item.uid !== uid);
      if (next.length === 0) setSimulacion(null);
      return next;
    });
    rotateKey();
  };

  const totalEfectivoPagos = (simulacion?.pagos ?? []).reduce((sum, pago) => {
    const mp = mediosPago.find((m) => m.id === pago.medioPagoId);
    return mp?.formaPago === "EFECTIVO" ? sum + pago.monto : sum;
  }, 0);

  const efectivoRecibidoNum = Number(efectivoRecibido);
  const vuelto =
    Number.isFinite(efectivoRecibidoNum) &&
    efectivoRecibidoNum >= totalEfectivoPagos &&
    totalEfectivoPagos > 0
      ? efectivoRecibidoNum - totalEfectivoPagos
      : 0;

  const handleConfirmarVenta = () => {
    if (!sesionActiva) {
      toast.error("Necesitás abrir un turno de caja antes de confirmar la venta.");
      return;
    }
    if (!pagosCubrenSubtotal) {
      toast.error("La suma de los pagos base debe igualar el subtotal del ticket.");
      return;
    }

    crearVentaMutation.mutate(
      {
        idempotencyKey,
        sesionCajaId: sesionActiva.id,
        clienteId: clienteId ? Number(clienteId) : null,
        items: toItemRequests(cart),
        pagos: pagos.map((p) => ({
          medioPagoId: Number(p.medioPagoId),
          montoBase: p.montoBase,
          omitirAjuste: canOmitirAjuste ? p.omitirAjuste : false,
        })),
      },
      {
        onSuccess: (venta) => {
          toast.success(`Venta #${venta.id} confirmada`);
          rotateKey();
          setCobroOpen(false);
          setCart([]);
          setSimulacion(null);
          setClienteId("");
          setPagos([]);
          setTicketVenta(venta);
        },
        // RN-SEG-07 y reglas POS: 409 / 422 NO limpian el carrito ni rotan la key
        onError: (error) => {
          toastApiError(error, "No se pudo confirmar la venta.");
        },
      },
    );
  };

  if (loadingSesion) {
    return (
      <p className="text-sm text-muted-foreground">Cargando mostrador...</p>
    );
  }

  if (!sesionActiva) {
    return (
      <Card className="mx-auto mt-8 max-w-md">
        <CardHeader>
          <CardTitle>Turno de caja cerrado</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-3">
          <p className="text-sm text-muted-foreground">
            Para operar el mostrador POS necesitás abrir una sesión de caja
            activa (RN-CAJ-02).
          </p>
          <Button render={<Link to="/pos/turno" />}>Ir a abrir turno</Button>
        </CardContent>
      </Card>
    );
  }

  return (
    <section className="grid grid-cols-1 gap-4 lg:grid-cols-3">
      {/* Columna izquierda: escáner + carrito */}
      <div className="flex flex-col gap-4 lg:col-span-2">
        <Card>
          <CardContent className="flex flex-col gap-3 pt-4">
            <form
              onSubmit={(event) => {
                event.preventDefault();
                void addProductCode(scanCode);
              }}
              className="flex flex-wrap gap-2"
            >
              <div className="relative min-w-60 flex-1">
                <ScanBarcode className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
                <Input
                  ref={scanInputRef}
                  autoFocus
                  value={scanCode}
                  onChange={(event) => setScanCode(event.target.value)}
                  placeholder="Escanear código de barras y presionar Enter (F2)"
                  aria-label="Código de barras"
                  className="pl-9 font-mono"
                />
              </div>
              <Button type="submit">Agregar</Button>
              <Button
                type="button"
                variant="outline"
                onClick={() => setLibreOpen(true)}
              >
                <Plus />
                Ítem libre
              </Button>
            </form>

            <div className="relative">
              <Input
                value={busqueda}
                onChange={(event) => setBusqueda(event.target.value)}
                placeholder="Buscar producto por nombre, SKU o PLU..."
                aria-label="Buscar producto"
              />
              {filteredProductos.length > 0 && (
                <div className="absolute z-10 mt-1 w-full rounded-lg border border-border bg-popover shadow-md">
                  {filteredProductos.map((p) => (
                    <button
                      key={p.id}
                      type="button"
                      onClick={() =>
                        addProductoManual(p.id, p.nombre, p.rubroId)
                      }
                      className="flex w-full items-center justify-between px-3 py-2 text-left text-sm hover:bg-muted"
                    >
                      <span>{p.nombre}</span>
                      <span className="font-mono text-xs text-muted-foreground">
                        {formatCurrency(p.precioVenta)}
                      </span>
                    </button>
                  ))}
                </div>
              )}
            </div>
          </CardContent>
        </Card>

        <Card className="flex-1">
          <CardHeader className="flex flex-row items-center justify-between pb-2">
            <CardTitle className="flex items-center gap-2">
              <ShoppingCart className="size-4" />
              Carrito ({cart.length})
            </CardTitle>
            {cart.length > 0 && (
              <Button
                variant="ghost"
                size="xs"
                onClick={() => {
                  setCart([]);
                  setSimulacion(null);
                  rotateKey();
                }}
              >
                <RotateCcw />
                Vaciar
              </Button>
            )}
          </CardHeader>
          <CardContent className="p-0">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-y border-border bg-muted/50 text-xs text-muted-foreground uppercase">
                    <th className="px-4 py-2">Descripción</th>
                    <th className="w-28 px-4 py-2 text-right">Cantidad</th>
                    <th className="w-28 px-4 py-2 text-right">P. Unit.</th>
                    <th className="w-28 px-4 py-2 text-right">Subtotal</th>
                    <th className="w-12 px-4 py-2" />
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {cart.length === 0 ? (
                    <tr>
                      <td
                        colSpan={5}
                        className="px-4 py-10 text-center text-muted-foreground"
                      >
                        Escaneá un producto o buscá por nombre para comenzar la venta.
                      </td>
                    </tr>
                  ) : (
                    cart.map((line, index) => {
                      const simItem = simulacion?.items[index];
                      return (
                        <tr key={line.uid}>
                          <td className="px-4 py-2.5">
                            <div className="font-medium">
                              {simItem?.descripcion ?? line.descripcion}
                            </div>
                            {simItem?.promocionNombre && (
                              <Badge variant="success" className="mt-1">
                                Promo: {simItem.promocionNombre} (-
                                {formatCurrency(simItem.descuentoMonto)})
                              </Badge>
                            )}
                          </td>
                          <td className="px-4 py-2.5">
                            <Input
                              type="number"
                              step="0.001"
                              min="0.001"
                              aria-label={`Cantidad ${line.descripcion}`}
                              value={line.cantidad}
                              onChange={(event) =>
                                updateLineCantidad(
                                  line.uid,
                                  Number(event.target.value),
                                )
                              }
                              className="h-8 text-right font-mono"
                            />
                          </td>
                          <td className="px-4 py-2.5 text-right font-mono text-xs tabular-nums">
                            {simItem
                              ? formatCurrency(simItem.precioUnitario)
                              : "—"}
                          </td>
                          <td className="px-4 py-2.5 text-right font-mono font-medium tabular-nums">
                            {simItem ? formatCurrency(simItem.subtotal) : "—"}
                          </td>
                          <td className="px-4 py-2.5 text-right">
                            <Button
                              variant="ghost"
                              size="icon-xs"
                              aria-label={`Quitar ${line.descripcion}`}
                              onClick={() => removeLine(line.uid)}
                            >
                              <Trash2 />
                            </Button>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Columna derecha: resumen en vivo */}
      <div className="flex flex-col gap-4">
        <Card>
          <CardHeader>
            <CardTitle>Resumen de venta</CardTitle>
          </CardHeader>
          <CardContent className="flex flex-col gap-4">
            <div className="flex flex-col gap-1">
              <Label htmlFor="pos-cliente">Cliente (opcional / Fiado)</Label>
              <Select
                id="pos-cliente"
                value={clienteId}
                onChange={(event) => setClienteId(event.target.value)}
              >
                <option value="">Consumidor final</option>
                {clientes.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nombreCompleto} (Disp: {formatCurrency(c.creditoDisponible)})
                  </option>
                ))}
              </Select>
            </div>

            <div className="space-y-2 border-t border-border pt-3 text-sm">
              <div className="flex justify-between text-muted-foreground">
                <span>Subtotal bruto</span>
                <span className="font-mono tabular-nums">
                  {formatCurrency(simulacion?.subtotalBruto ?? 0)}
                </span>
              </div>
              {(simulacion?.ahorroPromociones ?? 0) > 0 && (
                <div className="flex justify-between text-emerald-700 dark:text-emerald-400">
                  <span>Ahorro promociones</span>
                  <span className="font-mono tabular-nums">
                    -{formatCurrency(simulacion?.ahorroPromociones ?? 0)}
                  </span>
                </div>
              )}
              <div className="flex justify-between border-t border-border pt-2 text-lg font-semibold">
                <span>Total a cobrar</span>
                <span className="font-mono tabular-nums">
                  {formatCurrency(simulacion?.subtotal ?? 0)}
                </span>
              </div>
            </div>

            <div className="rounded-lg bg-muted/40 p-2 text-xs text-muted-foreground">
              Caja activa: <span className="font-medium text-foreground">{sesionActiva.cajaNombre}</span>
            </div>

            <Button
              size="lg"
              disabled={cart.length === 0 || !simulacion || simularMutation.isPending}
              onClick={openCobroModal}
              className="w-full"
            >
              <Banknote />
              Cobrar (F4)
            </Button>
          </CardContent>
        </Card>
      </div>

      {/* Modal ítem libre */}
      <Modal
        open={libreOpen}
        onOpenChange={setLibreOpen}
        title="Agregar ítem libre"
        description="No mueve stock ni aplica promociones por producto (RN-VEN-07)."
        size="sm"
      >
        <div className="flex flex-col gap-3">
          <div className="flex flex-col gap-1">
            <Label htmlFor="libre-desc">Descripción</Label>
            <Input
              id="libre-desc"
              value={libreDesc}
              onChange={(event) => setLibreDesc(event.target.value)}
            />
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="libre-rubro">Rubro</Label>
            <Select
              id="libre-rubro"
              value={libreRubroId}
              onChange={(event) => setLibreRubroId(event.target.value)}
            >
              <option value="">Seleccionar rubro...</option>
              {rubros.map((r) => (
                <option key={r.id} value={r.id}>
                  {r.nombre}
                </option>
              ))}
            </Select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div className="flex flex-col gap-1">
              <Label htmlFor="libre-cant">Cantidad</Label>
              <Input
                id="libre-cant"
                type="number"
                step="0.001"
                value={libreCantidad}
                onChange={(event) => setLibreCantidad(event.target.value)}
              />
            </div>
            <div className="flex flex-col gap-1">
              <Label htmlFor="libre-precio">Precio unitario</Label>
              <Input
                id="libre-precio"
                type="number"
                step="0.01"
                value={librePrecio}
                onChange={(event) => setLibrePrecio(event.target.value)}
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setLibreOpen(false)}>
              Cancelar
            </Button>
            <Button onClick={handleAddLibre}>Agregar al carrito</Button>
          </div>
        </div>
      </Modal>

      {/* Modal Cobro */}
      <Modal
        open={cobroOpen}
        onOpenChange={setCobroOpen}
        title="Confirmar cobro"
        description={`Subtotal del ticket: ${formatCurrency(simulacion?.subtotal ?? 0)}`}
        size="lg"
      >
        <div className="flex flex-col gap-4">
          <div className="flex flex-col gap-2">
            <div className="flex items-center justify-between">
              <span className="text-sm font-medium">Medios de pago</span>
              <Button
                type="button"
                variant="outline"
                size="xs"
                onClick={() => {
                  const restante = Math.max(
                    0,
                    ((simulacion?.subtotal ?? 0) * 100 - sumPagosBaseCents) /
                      100,
                  );
                  setPagos((prev) => [
                    ...prev,
                    {
                      uid: getUid(),
                      medioPagoId: mediosPago[0] ? String(mediosPago[0].id) : "",
                      montoBase: restante,
                      omitirAjuste: false,
                    },
                  ]);
                  rotateKey();
                }}
              >
                <Plus />
                Agregar pago
              </Button>
            </div>

            {pagos.map((pago) => (
              <div
                key={pago.uid}
                className="flex flex-wrap items-center gap-2 rounded-lg border border-border p-2.5"
              >
                <Select
                  value={pago.medioPagoId}
                  onChange={(event) => {
                    setPagos((prev) =>
                      prev.map((p) =>
                        p.uid === pago.uid
                          ? { ...p, medioPagoId: event.target.value }
                          : p,
                      ),
                    );
                    rotateKey();
                  }}
                  className="min-w-44 flex-1"
                  aria-label="Medio de pago"
                >
                  <option value="">Seleccionar...</option>
                  {mediosPago.map((mp) => (
                    <option key={mp.id} value={mp.id}>
                      {mp.nombre}
                      {mp.recargoPorcentaje > 0
                        ? ` (+${mp.recargoPorcentaje}%)`
                        : mp.descuentoPorcentaje > 0
                          ? ` (-${mp.descuentoPorcentaje}%)`
                          : ""}
                    </option>
                  ))}
                </Select>
                <Input
                  type="number"
                  step="0.01"
                  min="0.01"
                  aria-label="Monto base"
                  value={pago.montoBase}
                  onChange={(event) => {
                    setPagos((prev) =>
                      prev.map((p) =>
                        p.uid === pago.uid
                          ? { ...p, montoBase: Number(event.target.value) }
                          : p,
                      ),
                    );
                    rotateKey();
                  }}
                  className="w-32 text-right font-mono"
                />
                {canOmitirAjuste && (
                  <label className="flex cursor-pointer items-center gap-1.5 text-xs">
                    <input
                      type="checkbox"
                      checked={pago.omitirAjuste}
                      onChange={(event) => {
                        setPagos((prev) =>
                          prev.map((p) =>
                            p.uid === pago.uid
                              ? { ...p, omitirAjuste: event.target.checked }
                              : p,
                          ),
                        );
                        rotateKey();
                      }}
                      className="size-3.5 accent-primary"
                    />
                    Omitir ajuste
                  </label>
                )}
                <Button
                  type="button"
                  variant="ghost"
                  size="icon-xs"
                  aria-label="Quitar pago"
                  disabled={pagos.length <= 1}
                  onClick={() => {
                    setPagos((prev) => prev.filter((p) => p.uid !== pago.uid));
                    rotateKey();
                  }}
                >
                  <Trash2 />
                </Button>
              </div>
            ))}

            {!pagosCubrenSubtotal && (
              <p className="text-xs text-destructive">
                La suma base ({formatCurrency(sumPagosBaseCents / 100)}) debe
                igualar el subtotal ({formatCurrency(simulacion?.subtotal ?? 0)}).
              </p>
            )}
          </div>

          <div className="space-y-1 rounded-lg border border-border bg-muted/30 p-3 text-sm">
            <div className="flex justify-between">
              <span>Subtotal</span>
              <span className="font-mono">
                {formatCurrency(simulacion?.subtotal ?? 0)}
              </span>
            </div>
            {(simulacion?.descuentoTotal ?? 0) > 0 && (
              <div className="flex justify-between text-emerald-700 dark:text-emerald-400">
                <span>Descuentos por medio</span>
                <span className="font-mono">
                  -{formatCurrency(simulacion?.descuentoTotal ?? 0)}
                </span>
              </div>
            )}
            {(simulacion?.recargoTotal ?? 0) > 0 && (
              <div className="flex justify-between text-amber-700 dark:text-amber-400">
                <span>Recargos por medio</span>
                <span className="font-mono">
                  +{formatCurrency(simulacion?.recargoTotal ?? 0)}
                </span>
              </div>
            )}
            <div className="flex justify-between border-t border-border pt-1.5 text-base font-bold">
              <span>Total final</span>
              <span className="font-mono">
                {formatCurrency(simulacion?.total ?? 0)}
              </span>
            </div>
          </div>

          {totalEfectivoPagos > 0 && (
            <div className="grid grid-cols-2 items-end gap-3">
              <div className="flex flex-col gap-1">
                <Label htmlFor="pos-efectivo-recibido">
                  Efectivo recibido (cálculo local de vuelto)
                </Label>
                <Input
                  id="pos-efectivo-recibido"
                  type="number"
                  step="0.01"
                  value={efectivoRecibido}
                  onChange={(event) => setEfectivoRecibido(event.target.value)}
                />
              </div>
              <div className="rounded-lg border border-border bg-background p-2 text-right">
                <div className="text-xs text-muted-foreground">Vuelto</div>
                <div className="font-mono text-lg font-bold text-primary">
                  {formatCurrency(vuelto)}
                </div>
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 border-t border-border pt-4">
            <Button variant="outline" onClick={() => setCobroOpen(false)}>
              Cancelar
            </Button>
            <Button
              disabled={
                !pagosCubrenSubtotal ||
                crearVentaMutation.isPending ||
                simularMutation.isPending
              }
              onClick={handleConfirmarVenta}
            >
              {crearVentaMutation.isPending
                ? "Confirmando..."
                : "Confirmar venta"}
            </Button>
          </div>
        </div>
      </Modal>

      {/* Modal Ticket post-cobro */}
      <Modal
        open={Boolean(ticketVenta)}
        onOpenChange={(open) => {
          if (!open) {
            setTicketVenta(null);
            scanInputRef.current?.focus();
          }
        }}
        title={ticketVenta ? `Comprobante Venta #${ticketVenta.id}` : "Ticket"}
        size="sm"
      >
        {ticketVenta && (
          <div className="flex flex-col gap-4">
            <div className="no-print flex items-center justify-between gap-2">
              <div className="flex gap-1">
                <Button
                  size="xs"
                  variant={ticketWidth === 58 ? "default" : "outline"}
                  onClick={() => setTicketWidth(58)}
                >
                  58mm
                </Button>
                <Button
                  size="xs"
                  variant={ticketWidth === 80 ? "default" : "outline"}
                  onClick={() => setTicketWidth(80)}
                >
                  80mm
                </Button>
              </div>
              <Button size="sm" onClick={() => window.print()}>
                <Printer />
                Imprimir
              </Button>
            </div>

            <TicketImprimible
              venta={ticketVenta}
              configuracion={configuracion}
              widthMm={ticketWidth}
            />
          </div>
        )}
      </Modal>
    </section>
  );
};
