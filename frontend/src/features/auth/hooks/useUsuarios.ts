import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { usuariosApi } from "../api/usuariosApi";
import type {
  ActualizarUsuarioRequest,
  CambiarPasswordRequest,
  CrearUsuarioRequest,
} from "../types/auth.types";

export const usuarioKeys = {
  all: ["usuarios"] as const,
  list: (soloActivos: boolean) => [...usuarioKeys.all, { soloActivos }] as const,
};

export const useUsuariosQuery = (soloActivos = false) => {
  return useQuery({
    queryKey: usuarioKeys.list(soloActivos),
    queryFn: () => usuariosApi.listar(soloActivos),
  });
};

export const useCrearUsuarioMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: CrearUsuarioRequest) => usuariosApi.crear(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: usuarioKeys.all });
    },
  });
};

export const useEditarUsuarioMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: ActualizarUsuarioRequest;
    }) => usuariosApi.editar(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: usuarioKeys.all });
    },
  });
};

export const useCambiarPasswordMutation = () => {
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: CambiarPasswordRequest;
    }) => usuariosApi.cambiarPassword(id, payload),
  });
};

export const useToggleUsuarioEstadoMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar ? usuariosApi.activar(id) : usuariosApi.desactivar(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: usuarioKeys.all });
    },
  });
};
