import axios from "axios";
import { useCallback, useEffect, useRef, useState } from "react";
import { toast } from "sonner";
import type { MedioPagoResponse } from "@/features/cajas";
import { catalogoApi, type ProductoResponse } from "@/features/catalogo";
import { toastApiError } from "@/shared/api/apiError";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { validarCodigoBarrasEan } from "@/shared/utils/barcode";
import { ventasApi } from "../api/ventasApi";
import type {
  CrearVentaItemRequest,
  CrearVentaPagoRequest,
  SimularVentaResponse,
} from "../types/ventas.types";

export const POS_CART_DRAFT_KEY = "agora_pos_cart_draft_v1";

export interface CartLine {
  uid: string;
  productoId: number | null;
  productoCodigoId: number | null;
  descripcion: string;
  rubroId: number | null;
  categoriaNombre?: string | null;
  imagenUrl?: string | null;
  cantidad: number;
  precioUnitario: number | null;
}

export interface PaymentLine {
  uid: string;
  medioPagoId: string;
  montoBase: number;
  omitirAjuste: boolean;
}

const isValidCartLine = (value: unknown): value is CartLine => {
  if (typeof value !== "object" || value === null) return false;
  const candidate = value as Record<string, unknown>;
  return (
    typeof candidate.uid === "string" &&
    (typeof candidate.productoId === "number" ||
      candidate.productoId === null) &&
    (typeof candidate.productoCodigoId === "number" ||
      candidate.productoCodigoId === null) &&
    typeof candidate.descripcion === "string" &&
    (typeof candidate.rubroId === "number" || candidate.rubroId === null) &&
    typeof candidate.cantidad === "number" &&
    Number.isFinite(candidate.cantidad) &&
    candidate.cantidad > 0 &&
    (typeof candidate.precioUnitario === "number" ||
      candidate.precioUnitario === null)
  );
};

const readCartDraft = (): CartLine[] => {
  if (typeof window === "undefined") return [];
  try {
    const raw = window.sessionStorage.getItem(POS_CART_DRAFT_KEY);
    if (!raw) return [];
    const parsed: unknown = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed.filter(isValidCartLine);
  } catch {
    return [];
  }
};

const computeNextUid = (lines: readonly CartLine[]): number => {
  let maxUid = 0;
  for (const line of lines) {
    const numeric = Number(line.uid);
    if (Number.isInteger(numeric) && numeric > maxUid) {
      maxUid = numeric;
    }
  }
  return maxUid + 1;
};

const toCents = (value: number): number => Math.round(value * 100);

export const toItemRequests = (
  items: readonly CartLine[],
): CrearVentaItemRequest[] =>
  items.map((item) => ({
    productoId: item.productoId,
    productoCodigoId: item.productoCodigoId,
    descripcion: item.productoId === null ? item.descripcion : null,
    rubroId: item.rubroId,
    cantidad: item.cantidad,
    precioUnitario: item.productoId === null ? item.precioUnitario : null,
  }));

interface UsePosCarritoOptions {
  mediosPago: readonly MedioPagoResponse[];
  canOmitirAjuste: boolean;
  cobroOpen: boolean;
}

export const usePosCarrito = ({
  mediosPago,
  canOmitirAjuste,
  cobroOpen,
}: UsePosCarritoOptions) => {
  const [cart, setCart] = useState<CartLine[]>(() => readCartDraft());
  const nextUidRef = useRef(computeNextUid(cart));
  const simRequestIdRef = useRef(0);
  const getUid = () => String(nextUidRef.current++);

  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();

  const [simulacion, setSimulacion] = useState<SimularVentaResponse | null>(
    null,
  );
  const [simulating, setSimulating] = useState(false);
  const [simError, setSimError] = useState(false);
  const [pagos, setPagos] = useState<PaymentLine[]>([]);
  const [efectivoRecibido, setEfectivoRecibido] = useState("");

  useEffect(() => {
    try {
      if (cart.length === 0) {
        window.sessionStorage.removeItem(POS_CART_DRAFT_KEY);
      } else {
        window.sessionStorage.setItem(POS_CART_DRAFT_KEY, JSON.stringify(cart));
      }
    } catch {
      // Ignora errores de cuota o sessionStorage restringido
    }
  }, [cart]);

  useEffect(() => {
    if (cart.length === 0) return;

    const handleBeforeUnload = (event: BeforeUnloadEvent) => {
      event.preventDefault();
    };
    window.addEventListener("beforeunload", handleBeforeUnload);
    return () => window.removeEventListener("beforeunload", handleBeforeUnload);
  }, [cart.length]);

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

  useEffect(() => {
    if (cart.length === 0) {
      simRequestIdRef.current += 1;
      return;
    }

    const controller = new AbortController();
    const requestId = ++simRequestIdRef.current;

    const pagosPayload: CrearVentaPagoRequest[] | undefined =
      cobroOpen && pagosCubrenSubtotal
        ? pagos.map((p) => ({
            medioPagoId: Number(p.medioPagoId),
            montoBase: p.montoBase,
            omitirAjuste: canOmitirAjuste ? p.omitirAjuste : false,
          }))
        : undefined;

    const run = async () => {
      setSimulating(true);
      setSimError(false);
      try {
        const res = await ventasApi.simular(
          { items: toItemRequests(cart), pagos: pagosPayload },
          controller.signal,
        );
        if (requestId === simRequestIdRef.current) {
          setSimulacion(res);
          setSimError(false);
        }
      } catch (error) {
        if (axios.isCancel(error) || controller.signal.aborted) {
          return;
        }
        if (requestId === simRequestIdRef.current) {
          setSimError(true);
          toastApiError(error);
        }
      } finally {
        if (requestId === simRequestIdRef.current) {
          setSimulating(false);
        }
      }
    };

    void run();

    return () => {
      controller.abort();
    };
  }, [cart, cobroOpen, pagos, pagosCubrenSubtotal, canOmitirAjuste]);

  const addProductCode = useCallback(
    async (rawCode: string): Promise<boolean> => {
      const codigo = rawCode.trim();
      if (!codigo) return false;

      const validacionEan = validarCodigoBarrasEan(codigo);
      if (validacionEan.advertencia) {
        toast.warning(`Código "${codigo}": ${validacionEan.advertencia}`);
      }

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
              categoriaNombre: pc.categoriaNombre,
              imagenUrl: pc.imagenUrl,
              cantidad: 1,
              precioUnitario: null,
            },
          ];
        });
        rotateKey();
        return true;
      } catch (error) {
        toastApiError(error, `Código "${codigo}" no encontrado`);
        return false;
      }
    },
    [rotateKey],
  );

  const addProductoManual = (producto: ProductoResponse) => {
    setCart((prev) => {
      const existingIndex = prev.findIndex(
        (line) =>
          line.productoId === producto.id && line.productoCodigoId === null,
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
          productoId: producto.id,
          productoCodigoId: null,
          descripcion: producto.nombre,
          rubroId: producto.rubroId,
          categoriaNombre: producto.categoriaNombre,
          imagenUrl: producto.imagenUrl,
          cantidad: 1,
          precioUnitario: null,
        },
      ];
    });
    rotateKey();
  };

  const addItemLibre = (
    descripcion: string,
    rubroId: number,
    cantidad: number,
    precioUnitario: number,
  ) => {
    setCart((prev) => [
      ...prev,
      {
        uid: getUid(),
        productoId: null,
        productoCodigoId: null,
        descripcion,
        rubroId,
        cantidad,
        precioUnitario,
      },
    ]);
    rotateKey();
  };

  const updateCantidad = (uid: string, cantidad: number) => {
    if (!Number.isFinite(cantidad) || cantidad <= 0) return;
    setCart((prev) =>
      prev.map((item) => (item.uid === uid ? { ...item, cantidad } : item)),
    );
    rotateKey();
  };

  const removeLine = (uid: string) => {
    setCart((prev) => {
      const next = prev.filter((item) => item.uid !== uid);
      if (next.length === 0) {
        setSimulacion(null);
        setSimError(false);
        setSimulating(false);
      }
      return next;
    });
    rotateKey();
  };

  const clearCart = () => {
    simRequestIdRef.current += 1;
    setCart([]);
    setSimulacion(null);
    setSimError(false);
    setSimulating(false);
    setPagos([]);
    setEfectivoRecibido("");
    rotateKey();
  };

  const replaceCart = (lines: CartLine[]) => {
    setCart(lines);
    setSimulacion(null);
    setSimError(false);
    setSimulating(false);
    setPagos([]);
    setEfectivoRecibido("");
    rotateKey();
  };

  const initPagos = () => {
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
    rotateKey();
  };

  const addPago = () => {
    const restante = Math.max(
      0,
      (toCents(simulacion?.subtotal ?? 0) - sumPagosBaseCents) / 100,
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
  };

  const updatePago = (uid: string, patch: Partial<PaymentLine>) => {
    setPagos((prev) =>
      prev.map((p) => (p.uid === uid ? { ...p, ...patch } : p)),
    );
    rotateKey();
  };

  const removePago = (uid: string) => {
    setPagos((prev) => prev.filter((p) => p.uid !== uid));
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

  const buildPagosPayload = (): CrearVentaPagoRequest[] =>
    pagos.map((p) => ({
      medioPagoId: Number(p.medioPagoId),
      montoBase: p.montoBase,
      omitirAjuste: canOmitirAjuste ? p.omitirAjuste : false,
    }));

  const warnInvalidPagos = () => {
    toast.error(
      "La suma de los pagos base debe igualar el subtotal del ticket.",
    );
  };

  return {
    idempotencyKey,
    rotateKey,
    cart,
    simulacion,
    simulating,
    simError,
    pagos,
    sumPagosBaseCents,
    pagosCubrenSubtotal,
    efectivoRecibido,
    setEfectivoRecibido,
    totalEfectivoPagos,
    vuelto,
    addProductCode,
    addProductoManual,
    addItemLibre,
    updateCantidad,
    removeLine,
    clearCart,
    replaceCart,
    initPagos,
    addPago,
    updatePago,
    removePago,
    buildPagosPayload,
    warnInvalidPagos,
  };
};
