import { httpClient } from "@/shared/api/httpClient";
import type {
  ProveedorFiltros,
  ProveedorRequest,
  ProveedorResponse,
} from "../types/proveedores.types";

const BASE_URL = "/proveedores";

const buscar = async (
  filtros: ProveedorFiltros = {},
): Promise<ProveedorResponse[]> => {
  const { data } = await httpClient.get<ProveedorResponse[]>(BASE_URL, {
    params: filtros,
  });
  return data;
};

const obtener = async (id: number): Promise<ProveedorResponse> => {
  const { data } = await httpClient.get<ProveedorResponse>(`${BASE_URL}/${id}`);
  return data;
};

const crear = async (payload: ProveedorRequest): Promise<ProveedorResponse> => {
  const { data } = await httpClient.post<ProveedorResponse>(BASE_URL, payload);
  return data;
};

const editar = async (
  id: number,
  payload: ProveedorRequest,
): Promise<ProveedorResponse> => {
  const { data } = await httpClient.put<ProveedorResponse>(
    `${BASE_URL}/${id}`,
    payload,
  );
  return data;
};

const activar = async (id: number): Promise<void> => {
  await httpClient.patch(`${BASE_URL}/${id}/activar`);
};

const desactivar = async (id: number): Promise<void> => {
  await httpClient.patch(`${BASE_URL}/${id}/desactivar`);
};

export const proveedoresApi = {
  buscar,
  obtener,
  crear,
  editar,
  activar,
  desactivar,
};
