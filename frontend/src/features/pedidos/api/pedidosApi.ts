import { httpClient } from "@/shared/api/httpClient";
import type {
  CancelarPedidoRequest,
  CrearPedidoRequest,
  PedidoFiltros,
  PedidoResponse,
} from "../types/pedidos.types";

const BASE_URL = "/pedidos";

const listar = async (filtros: PedidoFiltros = {}): Promise<PedidoResponse[]> => {
  const { data } = await httpClient.get<PedidoResponse[]>(BASE_URL, {
    params: {
      estado: filtros.estado || undefined,
      clienteId: filtros.clienteId || undefined,
      desde: filtros.desde || undefined,
      hasta: filtros.hasta || undefined,
    },
  });
  return data;
};

const obtener = async (id: number): Promise<PedidoResponse> => {
  const { data } = await httpClient.get<PedidoResponse>(`${BASE_URL}/${id}`);
  return data;
};

const crear = async (payload: CrearPedidoRequest): Promise<PedidoResponse> => {
  const { data } = await httpClient.post<PedidoResponse>(BASE_URL, payload);
  return data;
};

const marcarListo = async (id: number): Promise<PedidoResponse> => {
  const { data } = await httpClient.patch<PedidoResponse>(
    `${BASE_URL}/${id}/listo`,
  );
  return data;
};

const cancelar = async (
  id: number,
  payload: CancelarPedidoRequest = {},
): Promise<PedidoResponse> => {
  const { data } = await httpClient.post<PedidoResponse>(
    `${BASE_URL}/${id}/cancelar`,
    payload,
  );
  return data;
};

export const pedidosApi = {
  listar,
  obtener,
  crear,
  marcarListo,
  cancelar,
};
