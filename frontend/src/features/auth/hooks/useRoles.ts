import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { rolesApi } from "../api/rolesApi";
import type { RolRequest } from "../types/auth.types";
import { authKeys } from "./useAuth";

export const rolKeys = {
  all: ["roles"] as const,
  permisos: () => [...rolKeys.all, "permisos"] as const,
};

export const useRolesQuery = () => {
  return useQuery({
    queryKey: rolKeys.all,
    queryFn: rolesApi.listar,
  });
};

export const usePermisosQuery = () => {
  return useQuery({
    queryKey: rolKeys.permisos(),
    queryFn: rolesApi.listarPermisos,
  });
};

export const useCrearRolMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: RolRequest) => rolesApi.crear(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: rolKeys.all });
    },
  });
};

export const useEditarRolMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: RolRequest }) =>
      rolesApi.editar(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: rolKeys.all });
      queryClient.invalidateQueries({ queryKey: authKeys.me() });
    },
  });
};
