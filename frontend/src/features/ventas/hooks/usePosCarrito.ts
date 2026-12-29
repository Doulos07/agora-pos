import { useCallback, useEffect, useRef, useState } from "react";
import { toast } from "sonner";
import type { MedioPagoResponse } from "@/features/cajas";
import { catalogoApi, type ProductoResponse } from "@/features/catalogo";
import { toastApiError } from "@/shared/api/apiError";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { validarCodigoBarrasEan } from "@/shared/utils/barcode";
import { useSimularVentaMutation } from "./useVentas";
import type {
  CrearVentaItemRequest,
  CrearVentaPagoRequest,
  SimularVentaResponse,
} from "../types/ventas.types";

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
  const nextUidRef = useRef(1);
  const getUid = () => String(nextUidRef.current++);

  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const simularMutation = useSimularVentaMutation();
  const simularMutate = simularMutation.mutate;

  const [cart, setCart] = useState<CartLine[]>([]);
  const [simulacion, setSimulacion] = useState<SimularVentaResponse | null>(
    null,
  );
  const [pagos, setPagos] = useState<PaymentLine[]>([]);
  const [efectivoRecibido, setEfectivoRecibido] = useState("");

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
    if (cart.length === 0) return;

    const pagosPayload: CrearVentaPagoRequest[] | undefined =
      cobroOpen && pagosCubrenSubtotal
        ? pagos.map((p) => ({
            medioPagoId: Number(p.medioPagoId),
            montoBase: p.montoBase,
            omitirAjuste: canOmitirAjuste ? p.omitirAjuste : false,
          }))
        : undefined;

    simularMutate(
      { items: toItemRequests(cart), pagos: pagosPayload },
      {
        onSuccess: (res) => setSimulacion(res),
        onError: (error) => toastApiError(error),
      },
    );
  }, [cart, cobroOpen, pagos, pagosCubrenSubtotal, canOmitirAjuste, simularMutate]);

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
      if (next.length === 0) setSimulacion(null);
      return next;
    });
    rotateKey();
  };

  const clearCart = () => {
    setCart([]);
    setSimulacion(null);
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
  };

  const addPago = () => {
    const restante = Math.max(
      0,
      ((simulacion?.subtotal ?? 0) * 100 - sumPagosBaseCents) / 100,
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
    cart,
    simulacion,
    simulating: simularMutation.isPending,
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
    initPagos,
    addPago,
    updatePago,
    removePago,
    buildPagosPayload,
    warnInvalidPagos,
  };
};
