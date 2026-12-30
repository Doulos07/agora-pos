import { httpClient } from "@/shared/api/httpClient";
import type {
  ActualizarUsuarioRequest,
  CambiarPasswordRequest,
  CrearUsuarioRequest,
  EstablecerPinRequest,
  UsuarioResponse,
} from "../types/auth.types";

const BASE_URL = "/usuarios";

const listar = async (soloActivos = false): Promise<UsuarioResponse[]> => {
  const { data } = await httpClient.get<UsuarioResponse[]>(BASE_URL, {
    params: { soloActivos },
  });
  return data;
};

const obtener = async (id: number): Promise<UsuarioResponse> => {
  const { data } = await httpClient.get<UsuarioResponse>(`${BASE_URL}/${id}`);
  return data;
};

const crear = async (
  payload: CrearUsuarioRequest,
): Promise<UsuarioResponse> => {
  const { data } = await httpClient.post<UsuarioResponse>(BASE_URL, payload);
  return data;
};

const editar = async (
  id: number,
  payload: ActualizarUsuarioRequest,
): Promise<UsuarioResponse> => {
  const { data } = await httpClient.put<UsuarioResponse>(
    `${BASE_URL}/${id}`,
    payload,
  );
  return data;
};

const cambiarPassword = async (
  id: number,
  payload: CambiarPasswordRequest,
): Promise<void> => {
  await httpClient.patch(`${BASE_URL}/${id}/password`, payload);
};

const establecerPin = async (
  id: number,
  payload: EstablecerPinRequest,
): Promise<void> => {
  await httpClient.put(`${BASE_URL}/${id}/pin`, payload);
};

const activar = async (id: number): Promise<void> => {
  await httpClient.patch(`${BASE_URL}/${id}/activar`);
};

const desactivar = async (id: number): Promise<void> => {
  await httpClient.patch(`${BASE_URL}/${id}/desactivar`);
};

export const usuariosApi = {
  listar,
  obtener,
  crear,
  editar,
  cambiarPassword,
  establecerPin,
  activar,
  desactivar,
};
