import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { authApi } from "../api/authApi";
import type {
  EstablecerPinRequest,
  LoginPinRequest,
  LoginRequest,
} from "../types/auth.types";

export const authKeys = {
  all: ["auth"] as const,
  me: () => [...authKeys.all, "me"] as const,
  operadoresPin: () => [...authKeys.all, "operadores-pin"] as const,
};

export const useMeQuery = () => {
  return useQuery({
    queryKey: authKeys.me(),
    queryFn: authApi.getMe,
    enabled: Boolean(tokenStorage.getAccessToken()),
    retry: false,
  });
};

export const useOperadoresPinQuery = (enabled = true) => {
  return useQuery({
    queryKey: authKeys.operadoresPin(),
    queryFn: authApi.listarOperadoresPin,
    enabled,
  });
};

export const useLoginMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: LoginRequest) => authApi.login(payload),
    onSuccess: (data) => {
      tokenStorage.setTokens(data.accessToken, data.refreshToken);
      queryClient.invalidateQueries({ queryKey: authKeys.me() });
    },
  });
};

export const useLoginPinMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: Omit<LoginPinRequest, "refreshToken">) =>
      authApi.loginPin({
        ...payload,
        refreshToken: tokenStorage.getRefreshToken(),
      }),
    onSuccess: (data) => {
      tokenStorage.setTokens(data.accessToken, data.refreshToken);
      queryClient.clear();
      queryClient.invalidateQueries({ queryKey: authKeys.me() });
    },
  });
};

export const useActualizarMiPinMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: EstablecerPinRequest) =>
      authApi.actualizarMiPin(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: authKeys.operadoresPin() });
      queryClient.invalidateQueries({ queryKey: ["usuarios"] });
    },
  });
};

export const useLogoutMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: async () => {
      const refreshToken = tokenStorage.getRefreshToken();
      if (refreshToken) {
        await authApi.logout({ refreshToken });
      }
    },
    onSettled: () => {
      tokenStorage.clear();
      queryClient.clear();
    },
  });
};
