import { httpClient } from "@/shared/api/httpClient";
import type {
  ConfiguracionLocalActualizarRequest,
  ConfiguracionLocalResponse,
} from "../types/configuracion.types";

const BASE_URL = "/configuracion";

const getConfiguracion = async (): Promise<ConfiguracionLocalResponse> => {
  const { data } = await httpClient.get<ConfiguracionLocalResponse>(BASE_URL);
  return data;
};

const updateConfiguracion = async (
  payload: ConfiguracionLocalActualizarRequest,
): Promise<ConfiguracionLocalResponse> => {
  const { data } = await httpClient.put<ConfiguracionLocalResponse>(
    BASE_URL,
    payload,
  );
  return data;
};

export const configuracionApi = {
  getConfiguracion,
  updateConfiguracion,
};
