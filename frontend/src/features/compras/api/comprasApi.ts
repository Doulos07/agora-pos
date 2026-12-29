import { httpClient } from "@/shared/api/httpClient";
import type {
  AnularCompraRequest,
  CompraPagoResponse,
  CompraResponse,
  CrearCompraRequest,
  RegistrarCompraPagoRequest,
} from "../types/compras.types";

const BASE_URL = "/compras";

const listar = async (proveedorId?: number): Promise<CompraResponse[]> => {
  const { data } = await httpClient.get<CompraResponse[]>(BASE_URL, {
    params: proveedorId ? { proveedorId } : undefined,
  });
  return data;
};

const obtener = async (id: number): Promise<CompraResponse> => {
  const { data } = await httpClient.get<CompraResponse>(`${BASE_URL}/${id}`);
  return data;
};

const crear = async (payload: CrearCompraRequest): Promise<CompraResponse> => {
  const { data } = await httpClient.post<CompraResponse>(BASE_URL, payload);
  return data;
};

const anular = async (
  id: number,
  payload: AnularCompraRequest,
): Promise<CompraResponse> => {
  const { data } = await httpClient.post<CompraResponse>(
    `${BASE_URL}/${id}/anular`,
    payload,
  );
  return data;
};

const listarPagos = async (id: number): Promise<CompraPagoResponse[]> => {
  const { data } = await httpClient.get<CompraPagoResponse[]>(
    `${BASE_URL}/${id}/pagos`,
  );
  return data;
};

const registrarPago = async (
  id: number,
  payload: RegistrarCompraPagoRequest,
): Promise<CompraPagoResponse> => {
  const { data } = await httpClient.post<CompraPagoResponse>(
    `${BASE_URL}/${id}/pagos`,
    payload,
  );
  return data;
};

export const comprasApi = {
  listar,
  obtener,
  crear,
  anular,
  listarPagos,
  registrarPago,
};
