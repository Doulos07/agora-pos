import { httpClient } from "@/shared/api/httpClient";
import type {
  AnularVentaRequest,
  CrearDevolucionRequest,
  CrearVentaRequest,
  DevolucionResponse,
  LiquidacionRubrosResponse,
  SimularVentaRequest,
  SimularVentaResponse,
  VentaResponse,
} from "../types/ventas.types";

const VENTAS_URL = "/ventas";
const DEVOLUCIONES_URL = "/devoluciones";
const REPORTES_URL = "/reportes/ventas";

const listarPorSesion = async (
  sesionCajaId: number,
): Promise<VentaResponse[]> => {
  const { data } = await httpClient.get<VentaResponse[]>(
    `${VENTAS_URL}/sesion/${sesionCajaId}`,
  );
  return data;
};

/** `desde` y `hasta` deben enviarse en formato ISO-8601 `OffsetDateTime`. */
const listarPorRango = async (
  desde: string,
  hasta: string,
): Promise<VentaResponse[]> => {
  const { data } = await httpClient.get<VentaResponse[]>(VENTAS_URL, {
    params: { desde, hasta },
  });
  return data;
};

const obtener = async (id: number): Promise<VentaResponse> => {
  const { data } = await httpClient.get<VentaResponse>(`${VENTAS_URL}/${id}`);
  return data;
};

const simular = async (
  payload: SimularVentaRequest,
  signal?: AbortSignal,
): Promise<SimularVentaResponse> => {
  const { data } = await httpClient.post<SimularVentaResponse>(
    `${VENTAS_URL}/simular`,
    payload,
    { signal },
  );
  return data;
};

const crear = async (payload: CrearVentaRequest): Promise<VentaResponse> => {
  const { data } = await httpClient.post<VentaResponse>(VENTAS_URL, payload);
  return data;
};

const anular = async (
  id: number,
  payload: AnularVentaRequest,
): Promise<VentaResponse> => {
  const { data } = await httpClient.post<VentaResponse>(
    `${VENTAS_URL}/${id}/anular`,
    payload,
  );
  return data;
};

const listarDevolucionesPorRango = async (
  desde: string,
  hasta: string,
): Promise<DevolucionResponse[]> => {
  const { data } = await httpClient.get<DevolucionResponse[]>(DEVOLUCIONES_URL, {
    params: { desde, hasta },
  });
  return data;
};

const listarDevolucionesPorVenta = async (
  ventaId: number,
): Promise<DevolucionResponse[]> => {
  const { data } = await httpClient.get<DevolucionResponse[]>(
    `${DEVOLUCIONES_URL}/venta/${ventaId}`,
  );
  return data;
};

const crearDevolucion = async (
  payload: CrearDevolucionRequest,
): Promise<DevolucionResponse> => {
  const { data } = await httpClient.post<DevolucionResponse>(
    DEVOLUCIONES_URL,
    payload,
  );
  return data;
};

const liquidacionPorRubro = async (
  desde: string,
  hasta: string,
): Promise<LiquidacionRubrosResponse> => {
  const { data } = await httpClient.get<LiquidacionRubrosResponse>(
    `${REPORTES_URL}/liquidacion-rubros`,
    { params: { desde, hasta } },
  );
  return data;
};

export const ventasApi = {
  listarPorSesion,
  listarPorRango,
  obtener,
  simular,
  crear,
  anular,
  listarDevolucionesPorRango,
  listarDevolucionesPorVenta,
  crearDevolucion,
  liquidacionPorRubro,
};
