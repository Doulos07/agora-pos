import axios from "axios";
import { httpClient } from "@/shared/api/httpClient";
import type {
  ActualizarMedioPagoRequest,
  CajaDetailResponse,
  CajaListResponse,
  CerrarSesionCajaRequest,
  CrearCajaRequest,
  CrearMedioPagoRequest,
  CrearSesionCajaRequest,
  MedioPagoResponse,
  MovimientoFondoFiltros,
  MovimientoFondoRequest,
  MovimientoFondoResponse,
  SesionCajaAdminResponse,
  SesionCajaOperativaResponse,
  SesionFiltros,
} from "../types/cajas.types";

const CAJAS_URL = "/cajas";
const MEDIOS_PAGO_URL = "/medios-pago";
const SESIONES_URL = "/sesiones-caja";
const MOVIMIENTOS_FONDO_URL = "/movimientos-fondo";

// Cajas físicas
const listarCajas = async (): Promise<CajaListResponse[]> => {
  const { data } = await httpClient.get<CajaListResponse[]>(CAJAS_URL);
  return data;
};

const buscarCaja = async (cajaId: number): Promise<CajaDetailResponse> => {
  const { data } = await httpClient.get<CajaDetailResponse>(
    `${CAJAS_URL}/${cajaId}`,
  );
  return data;
};

const crearCaja = async (
  payload: CrearCajaRequest,
): Promise<CajaDetailResponse> => {
  const { data } = await httpClient.post<CajaDetailResponse>(
    CAJAS_URL,
    payload,
  );
  return data;
};

const editarCaja = async (
  cajaId: number,
  payload: CrearCajaRequest,
): Promise<CajaDetailResponse> => {
  const { data } = await httpClient.put<CajaDetailResponse>(
    `${CAJAS_URL}/${cajaId}`,
    payload,
  );
  return data;
};

const activarCaja = async (cajaId: number): Promise<void> => {
  await httpClient.patch(`${CAJAS_URL}/${cajaId}/activar`);
};

const desactivarCaja = async (cajaId: number): Promise<void> => {
  await httpClient.patch(`${CAJAS_URL}/${cajaId}/desactivar`);
};

// Medios de pago
const listarMediosPago = async (
  soloActivos = false,
): Promise<MedioPagoResponse[]> => {
  const { data } = await httpClient.get<MedioPagoResponse[]>(MEDIOS_PAGO_URL, {
    params: { soloActivos },
  });
  return data;
};

const crearMedioPago = async (
  payload: CrearMedioPagoRequest,
): Promise<MedioPagoResponse> => {
  const { data } = await httpClient.post<MedioPagoResponse>(
    MEDIOS_PAGO_URL,
    payload,
  );
  return data;
};

const editarMedioPago = async (
  id: number,
  payload: ActualizarMedioPagoRequest,
): Promise<MedioPagoResponse> => {
  const { data } = await httpClient.put<MedioPagoResponse>(
    `${MEDIOS_PAGO_URL}/${id}`,
    payload,
  );
  return data;
};

const activarMedioPago = async (id: number): Promise<void> => {
  await httpClient.patch(`${MEDIOS_PAGO_URL}/${id}/activar`);
};

const desactivarMedioPago = async (id: number): Promise<void> => {
  await httpClient.patch(`${MEDIOS_PAGO_URL}/${id}/desactivar`);
};

// Sesiones de caja
const obtenerMiSesionActiva =
  async (): Promise<SesionCajaOperativaResponse | null> => {
    try {
      const { data } = await httpClient.get<SesionCajaOperativaResponse>(
        `${SESIONES_URL}/activa`,
      );
      return data;
    } catch (error) {
      if (axios.isAxiosError(error) && error.response?.status === 404) {
        return null;
      }
      throw error;
    }
  };

const abrirSesion = async (
  payload: CrearSesionCajaRequest,
): Promise<SesionCajaOperativaResponse> => {
  const { data } = await httpClient.post<SesionCajaOperativaResponse>(
    `${SESIONES_URL}/abrir`,
    payload,
  );
  return data;
};

const cerrarSesion = async (
  sesionId: number,
  payload: CerrarSesionCajaRequest,
): Promise<SesionCajaOperativaResponse> => {
  const { data } = await httpClient.post<SesionCajaOperativaResponse>(
    `${SESIONES_URL}/${sesionId}/cerrar`,
    payload,
  );
  return data;
};

const listarSesionesAbiertas = async (): Promise<
  SesionCajaOperativaResponse[]
> => {
  const { data } = await httpClient.get<SesionCajaOperativaResponse[]>(
    `${SESIONES_URL}/abiertas`,
  );
  return data;
};

const listarSesionesAdmin = async (
  filtros: SesionFiltros = {},
): Promise<SesionCajaAdminResponse[]> => {
  const { data } = await httpClient.get<SesionCajaAdminResponse[]>(
    SESIONES_URL,
    { params: filtros },
  );
  return data;
};

// Movimientos de fondo (inmutables: GET + POST)
const listarMovimientosFondo = async (
  filtros: MovimientoFondoFiltros = {},
): Promise<MovimientoFondoResponse[]> => {
  const { data } = await httpClient.get<MovimientoFondoResponse[]>(
    MOVIMIENTOS_FONDO_URL,
    { params: filtros },
  );
  return data;
};

const registrarMovimientoFondo = async (
  payload: MovimientoFondoRequest,
): Promise<MovimientoFondoResponse> => {
  const { data } = await httpClient.post<MovimientoFondoResponse>(
    MOVIMIENTOS_FONDO_URL,
    payload,
  );
  return data;
};

export const cajasApi = {
  listarCajas,
  buscarCaja,
  crearCaja,
  editarCaja,
  activarCaja,
  desactivarCaja,
  listarMediosPago,
  crearMedioPago,
  editarMedioPago,
  activarMedioPago,
  desactivarMedioPago,
  obtenerMiSesionActiva,
  listarSesionesAbiertas,
  abrirSesion,
  cerrarSesion,
  listarSesionesAdmin,
  listarMovimientosFondo,
  registrarMovimientoFondo,
};
