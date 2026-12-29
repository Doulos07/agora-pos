import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { stockApi } from "../api/stockApi";
import type {
  RegistrarAjusteStockRequest,
  RegistrarMermaRequest,
} from "../types/stock.types";

export const stockKeys = {
  all: ["stock"] as const,
  kardex: (productoId: number) => [...stockKeys.all, "kardex", productoId] as const,
};

export const useKardexQuery = (productoId: number | null) =>
  useQuery({
    queryKey: stockKeys.kardex(productoId ?? 0),
    queryFn: () => stockApi.listarKardex(productoId ?? 0),
    enabled: Boolean(productoId),
  });

export const useRegistrarMermaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: RegistrarMermaRequest) =>
      stockApi.registrarMerma(payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: stockKeys.kardex(variables.productoId) });
      qc.invalidateQueries({ queryKey: ["productos"] });
    },
  });
};

export const useRegistrarAjusteMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: RegistrarAjusteStockRequest) =>
      stockApi.registrarAjuste(payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: stockKeys.kardex(variables.productoId) });
      qc.invalidateQueries({ queryKey: ["productos"] });
    },
  });
};
