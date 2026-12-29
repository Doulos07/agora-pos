import { useQuery } from "@tanstack/react-query";
import { auditoriaApi } from "../api/auditoriaApi";
import type { AuditoriaFiltros } from "../types/auditoria.types";

export const auditoriaKeys = {
  all: ["auditoria"] as const,
  list: (filtros: AuditoriaFiltros) => [...auditoriaKeys.all, filtros] as const,
};

export const useAuditoriaQuery = (filtros: AuditoriaFiltros) => {
  return useQuery({
    queryKey: auditoriaKeys.list(filtros),
    queryFn: () => auditoriaApi.buscar(filtros),
  });
};
