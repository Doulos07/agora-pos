import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { proveedoresApi } from "../api/proveedoresApi";
import type {
  ProveedorFiltros,
  ProveedorRequest,
} from "../types/proveedores.types";

export const proveedoresKeys = {
  all: ["proveedores"] as const,
  list: (filtros: ProveedorFiltros = {}) =>
    ["proveedores", "list", filtros] as const,
};

export const useProveedoresQuery = (filtros: ProveedorFiltros = {}) =>
  useQuery({
    queryKey: proveedoresKeys.list(filtros),
    queryFn: () => proveedoresApi.buscar(filtros),
  });

export const useCrearProveedorMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: ProveedorRequest) => proveedoresApi.crear(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: proveedoresKeys.all }),
  });
};

export const useEditarProveedorMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: ProveedorRequest }) =>
      proveedoresApi.editar(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: proveedoresKeys.all }),
  });
};

export const useToggleProveedorMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar ? proveedoresApi.activar(id) : proveedoresApi.desactivar(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: proveedoresKeys.all }),
  });
};
