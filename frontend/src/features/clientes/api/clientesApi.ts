import { httpClient } from "@/shared/api/httpClient";
import type {
  ActualizarClienteRequest,
  ClienteFiltros,
  ClienteResponse,
  CobroClienteResponse,
  CrearClienteRequest,
  RegistrarCobroClienteRequest,
} from "../types/clientes.types";

const CLIENTES_URL = "/clientes";
const COBROS_URL = "/cobros-cliente";

const buscarClientes = async (
  filtros: ClienteFiltros = {},
): Promise<ClienteResponse[]> => {
  const { data } = await httpClient.get<ClienteResponse[]>(CLIENTES_URL, {
    params: filtros,
  });
  return data;
};

const obtenerCliente = async (id: number): Promise<ClienteResponse> => {
  const { data } = await httpClient.get<ClienteResponse>(
    `${CLIENTES_URL}/${id}`,
  );
  return data;
};

const crearCliente = async (
  payload: CrearClienteRequest,
): Promise<ClienteResponse> => {
  const { data } = await httpClient.post<ClienteResponse>(
    CLIENTES_URL,
    payload,
  );
  return data;
};

const editarCliente = async (
  id: number,
  payload: ActualizarClienteRequest,
): Promise<ClienteResponse> => {
  const { data } = await httpClient.put<ClienteResponse>(
    `${CLIENTES_URL}/${id}`,
    payload,
  );
  return data;
};

const activarCliente = async (id: number): Promise<void> => {
  await httpClient.patch(`${CLIENTES_URL}/${id}/activar`);
};

const desactivarCliente = async (id: number): Promise<void> => {
  await httpClient.patch(`${CLIENTES_URL}/${id}/desactivar`);
};

const listarCobrosCliente = async (
  clienteId: number,
): Promise<CobroClienteResponse[]> => {
  const { data } = await httpClient.get<CobroClienteResponse[]>(
    `${COBROS_URL}/cliente/${clienteId}`,
  );
  return data;
};

const registrarCobro = async (
  payload: RegistrarCobroClienteRequest,
): Promise<CobroClienteResponse> => {
  const { data } = await httpClient.post<CobroClienteResponse>(
    COBROS_URL,
    payload,
  );
  return data;
};

export const clientesApi = {
  buscarClientes,
  obtenerCliente,
  crearCliente,
  editarCliente,
  activarCliente,
  desactivarCliente,
  listarCobrosCliente,
  registrarCobro,
};
