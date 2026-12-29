import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { configuracionApi } from "../api/configuracionApi";
import type { ConfiguracionLocalActualizarRequest } from "../types/configuracion.types";

export const configuracionKeys = {
  all: ["configuracion"] as const,
  local: () => [...configuracionKeys.all, "local"] as const,
};

export const useConfiguracionQuery = () => {
  return useQuery({
    queryKey: configuracionKeys.local(),
    queryFn: configuracionApi.getConfiguracion,
  });
};

export const useUpdateConfiguracionMutation = () => {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn: (payload: ConfiguracionLocalActualizarRequest) =>
      configuracionApi.updateConfiguracion(payload),
    onSuccess: (updated) => {
      queryClient.setQueryData(configuracionKeys.local(), updated);
    },
  });
};
