import { httpClient } from "@/shared/api/httpClient";
import type { PageResponse } from "@/shared/types/api.types";
import type {
  AuditoriaEventoResponse,
  AuditoriaFiltros,
} from "../types/auditoria.types";

const BASE_URL = "/auditoria";

const buscar = async (
  filtros: AuditoriaFiltros = {},
): Promise<PageResponse<AuditoriaEventoResponse>> => {
  const { data } = await httpClient.get<
    PageResponse<AuditoriaEventoResponse>
  >(BASE_URL, {
    params: filtros,
  });
  return data;
};

export const auditoriaApi = {
  buscar,
};
