import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ventasApi } from "../api/ventasApi";
import type {
  AnularVentaRequest,
  CrearDevolucionRequest,
  CrearVentaRequest,
  SimularVentaRequest,
} from "../types/ventas.types";

export const ventasKeys = {
  all: ["ventas"] as const,
  rango: (desde: string, hasta: string) =>
    ["ventas", "rango", desde, hasta] as const,
  sesion: (sesionId: number) => ["ventas", "sesion", sesionId] as const,
  detail: (id: number) => ["ventas", "detail", id] as const,
  devoluciones: (ventaId: number) =>
    ["ventas", ventaId, "devoluciones"] as const,
  devolucionesRango: (desde: string, hasta: string) =>
    ["devoluciones", "rango", desde, hasta] as const,
  liquidacion: (desde: string, hasta: string) =>
    ["reportes", "liquidacion-rubros", desde, hasta] as const,
};

export const useVentasRangoQuery = (desde: string, hasta: string) =>
  useQuery({
    queryKey: ventasKeys.rango(desde, hasta),
    queryFn: () => ventasApi.listarPorRango(desde, hasta),
    enabled: Boolean(desde && hasta),
  });

export const useVentaQuery = (id: number | null) =>
  useQuery({
    queryKey: ventasKeys.detail(id ?? 0),
    queryFn: () => ventasApi.obtener(id ?? 0),
    enabled: Boolean(id),
  });

export const useDevolucionesRangoQuery = (
  desde: string,
  hasta: string,
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: ventasKeys.devolucionesRango(desde, hasta),
    queryFn: () => ventasApi.listarDevolucionesPorRango(desde, hasta),
    enabled: Boolean(desde && hasta) && (options?.enabled ?? true),
  });

export const useDevolucionesVentaQuery = (ventaId: number | null) =>
  useQuery({
    queryKey: ventasKeys.devoluciones(ventaId ?? 0),
    queryFn: () => ventasApi.listarDevolucionesPorVenta(ventaId ?? 0),
    enabled: Boolean(ventaId),
  });

export const useSimularVentaMutation = () =>
  useMutation({
    mutationFn: (payload: SimularVentaRequest) => ventasApi.simular(payload),
  });

export const useCrearVentaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearVentaRequest) => ventasApi.crear(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ventasKeys.all });
      qc.invalidateQueries({ queryKey: ["reportes", "liquidacion-rubros"] });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
      qc.invalidateQueries({ queryKey: ["clientes"] });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
      qc.invalidateQueries({ queryKey: ["cajas"] });
      qc.invalidateQueries({ queryKey: ["pedidos"] });
    },
  });
};

export const useAnularVentaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: AnularVentaRequest;
    }) => ventasApi.anular(id, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ventasKeys.all });
      qc.invalidateQueries({ queryKey: ["reportes", "liquidacion-rubros"] });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
      qc.invalidateQueries({ queryKey: ["clientes"] });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
      qc.invalidateQueries({ queryKey: ["cajas"] });
      qc.invalidateQueries({ queryKey: ["pedidos"] });
    },
  });
};

export const useCrearDevolucionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearDevolucionRequest) =>
      ventasApi.crearDevolucion(payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: ventasKeys.all });
      qc.invalidateQueries({ queryKey: ["reportes", "liquidacion-rubros"] });
      qc.invalidateQueries({ queryKey: ["devoluciones"] });
      qc.invalidateQueries({
        queryKey: ventasKeys.devoluciones(variables.ventaId),
      });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
      qc.invalidateQueries({ queryKey: ["clientes"] });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
      qc.invalidateQueries({ queryKey: ["cajas"] });
      qc.invalidateQueries({ queryKey: ["pedidos"] });
    },
  });
};

export const useLiquidacionRubrosQuery = (desde: string, hasta: string) =>
  useQuery({
    queryKey: ventasKeys.liquidacion(desde, hasta),
    queryFn: () => ventasApi.liquidacionPorRubro(desde, hasta),
    enabled: Boolean(desde && hasta),
  });
