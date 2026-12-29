import { httpClient } from "@/shared/api/httpClient";
import type {
  PermisoResponse,
  RolRequest,
  RolResponse,
} from "../types/auth.types";

const BASE_URL = "/roles";

const listar = async (): Promise<RolResponse[]> => {
  const { data } = await httpClient.get<RolResponse[]>(BASE_URL);
  return data;
};

const listarPermisos = async (): Promise<PermisoResponse[]> => {
  const { data } = await httpClient.get<PermisoResponse[]>(
    `${BASE_URL}/permisos`,
  );
  return data;
};

const obtener = async (id: number): Promise<RolResponse> => {
  const { data } = await httpClient.get<RolResponse>(`${BASE_URL}/${id}`);
  return data;
};

const crear = async (payload: RolRequest): Promise<RolResponse> => {
  const { data } = await httpClient.post<RolResponse>(BASE_URL, payload);
  return data;
};

const editar = async (
  id: number,
  payload: RolRequest,
): Promise<RolResponse> => {
  const { data } = await httpClient.put<RolResponse>(
    `${BASE_URL}/${id}`,
    payload,
  );
  return data;
};

export const rolesApi = {
  listar,
  listarPermisos,
  obtener,
  crear,
  editar,
};
