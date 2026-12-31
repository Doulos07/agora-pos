import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { pedidosApi } from "../api/pedidosApi";
import type {
  CancelarPedidoRequest,
  CrearPedidoRequest,
  PedidoFiltros,
} from "../types/pedidos.types";

export const pedidosKeys = {
  all: ["pedidos"] as const,
  list: (filtros: PedidoFiltros = {}) => ["pedidos", "list", filtros] as const,
  detail: (id: number) => ["pedidos", "detail", id] as const,
};

export const usePedidosQuery = (
  filtros: PedidoFiltros = {},
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: pedidosKeys.list(filtros),
    queryFn: () => pedidosApi.listar(filtros),
    enabled: options?.enabled ?? true,
  });

export const usePedidoQuery = (id: number | null) =>
  useQuery({
    queryKey: pedidosKeys.detail(id ?? 0),
    queryFn: () => pedidosApi.obtener(id ?? 0),
    enabled: Boolean(id),
  });

export const useCrearPedidoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearPedidoRequest) => pedidosApi.crear(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: pedidosKeys.all });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
    },
  });
};

export const useMarcarPedidoListoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => pedidosApi.marcarListo(id),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: pedidosKeys.all });
    },
  });
};

export const useCancelarPedidoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload?: CancelarPedidoRequest;
    }) => pedidosApi.cancelar(id, payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: pedidosKeys.all });
      qc.invalidateQueries({ queryKey: ["productos"] });
      qc.invalidateQueries({ queryKey: ["stock"] });
    },
  });
};
