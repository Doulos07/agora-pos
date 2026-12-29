import { httpClient } from "@/shared/api/httpClient";
import type {
  MovimientoStockResponse,
  RegistrarAjusteStockRequest,
  RegistrarMermaRequest,
} from "../types/stock.types";

const BASE_URL = "/stock";

const listarKardex = async (
  productoId: number,
): Promise<MovimientoStockResponse[]> => {
  const { data } = await httpClient.get<MovimientoStockResponse[]>(
    `${BASE_URL}/productos/${productoId}`,
  );
  return data;
};

const registrarMerma = async (
  payload: RegistrarMermaRequest,
): Promise<MovimientoStockResponse> => {
  const { data } = await httpClient.post<MovimientoStockResponse>(
    `${BASE_URL}/mermas`,
    payload,
  );
  return data;
};

const registrarAjuste = async (
  payload: RegistrarAjusteStockRequest,
): Promise<MovimientoStockResponse> => {
  const { data } = await httpClient.post<MovimientoStockResponse>(
    `${BASE_URL}/ajustes`,
    payload,
  );
  return data;
};

export const stockApi = {
  listarKardex,
  registrarMerma,
  registrarAjuste,
};
