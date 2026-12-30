import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { comprasApi } from "../api/comprasApi";
import type {
  AnularCompraRequest,
  CrearCompraRequest,
  RegistrarCompraPagoRequest,
} from "../types/compras.types";

export const comprasKeys = {
  all: ["compras"] as const,
  list: (proveedorId?: number) => ["compras", "list", proveedorId] as const,
  detail: (id: number) => ["compras", "detail", id] as const,
  pagos: (id: number) => ["compras", id, "pagos"] as const,
};

export const useComprasQuery = (proveedorId?: number) =>
  useQuery({
    queryKey: comprasKeys.list(proveedorId),
    queryFn: () => comprasApi.listar(proveedorId),
  });

export const useCompraQuery = (id: number | null) =>
  useQuery({
    queryKey: comprasKeys.detail(id ?? 0),
    queryFn: () => comprasApi.obtener(id ?? 0),
    enabled: Boolean(id),
  });

export const usePagosCompraQuery = (id: number | null) =>
  useQuery({
    queryKey: comprasKeys.pagos(id ?? 0),
    queryFn: () => comprasApi.listarPagos(id ?? 0),
    enabled: Boolean(id),
  });

export const useCrearCompraMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearCompraRequest) => comprasApi.crear(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: comprasKeys.all });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
      qc.invalidateQueries({ queryKey: ["proveedores"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
    },
  });
};

export const useAnularCompraMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: AnularCompraRequest;
    }) => comprasApi.anular(id, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: comprasKeys.all });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
      qc.invalidateQueries({ queryKey: ["proveedores"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
    },
  });
};

export const useRegistrarCompraPagoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: RegistrarCompraPagoRequest;
    }) => comprasApi.registrarPago(id, payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: comprasKeys.all });
      qc.invalidateQueries({ queryKey: comprasKeys.pagos(variables.id) });
      qc.invalidateQueries({ queryKey: ["proveedores"] });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
      qc.invalidateQueries({ queryKey: ["cajas"] });
    },
  });
};
