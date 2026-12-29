import { httpClient } from "@/shared/api/httpClient";
import type {
  AsignarCuentaAutomaticaRequest,
  AsientoContableDetailResponse,
  BalanceSumasSaldosResponse,
  ConceptoContable,
  CrearAsientoContableRequest,
  CrearCuentaFondoRequest,
  CuentaAutomaticaResponse,
  CuentaContableFiltros,
  CuentaContableRequest,
  CuentaContableResponse,
  CuentaFondoActualizarRequest,
  CuentaFondoResponse,
  LibroDiarioResponse,
  LibroMayorResponse,
  ReporteReconciliacionResponse,
} from "../types/contabilidad.types";

const CUENTAS_CONTABLE_URL = "/contabilidad/cuentas-contable";
const CUENTAS_AUTOMATICAS_URL = "/contabilidad/cuentas-automaticas";
const CUENTAS_FONDO_URL = "/contabilidad/cuentas-fondo";
const ASIENTOS_URL = "/contabilidad/asientos";
const REPORTES_URL = "/reportes/contabilidad";
const RECONCILIACION_URL = "/contabilidad/reconciliacion";

// Plan de cuentas (en singular según backend)
const listarCuentasContable = async (
  filtros: CuentaContableFiltros = {},
): Promise<CuentaContableResponse[]> => {
  const { data } = await httpClient.get<CuentaContableResponse[]>(
    CUENTAS_CONTABLE_URL,
    { params: filtros },
  );
  return data;
};

const crearCuentaContable = async (
  payload: CuentaContableRequest,
): Promise<CuentaContableResponse> => {
  const { data } = await httpClient.post<CuentaContableResponse>(
    CUENTAS_CONTABLE_URL,
    payload,
  );
  return data;
};

const editarCuentaContable = async (
  id: number,
  payload: CuentaContableRequest,
): Promise<CuentaContableResponse> => {
  const { data } = await httpClient.put<CuentaContableResponse>(
    `${CUENTAS_CONTABLE_URL}/${id}`,
    payload,
  );
  return data;
};

const desactivarCuentaContable = async (id: number): Promise<void> => {
  await httpClient.delete(`${CUENTAS_CONTABLE_URL}/${id}`);
};

const activarCuentaContable = async (
  id: number,
): Promise<CuentaContableResponse> => {
  const { data } = await httpClient.patch<CuentaContableResponse>(
    `${CUENTAS_CONTABLE_URL}/${id}/activar`,
  );
  return data;
};

// Cuentas automáticas
const listarCuentasAutomaticas = async (): Promise<
  CuentaAutomaticaResponse[]
> => {
  const { data } = await httpClient.get<CuentaAutomaticaResponse[]>(
    CUENTAS_AUTOMATICAS_URL,
  );
  return data;
};

const asignarCuentaAutomatica = async (
  concepto: ConceptoContable,
  payload: AsignarCuentaAutomaticaRequest,
): Promise<CuentaAutomaticaResponse> => {
  const { data } = await httpClient.put<CuentaAutomaticaResponse>(
    `${CUENTAS_AUTOMATICAS_URL}/${concepto}`,
    payload,
  );
  return data;
};

// Cuentas de fondo
const listarCuentasFondo = async (
  soloActivos = false,
): Promise<CuentaFondoResponse[]> => {
  const { data } = await httpClient.get<CuentaFondoResponse[]>(
    CUENTAS_FONDO_URL,
    { params: { soloActivos } },
  );
  return data;
};

const crearCuentaFondo = async (
  payload: CrearCuentaFondoRequest,
): Promise<CuentaFondoResponse> => {
  const { data } = await httpClient.post<CuentaFondoResponse>(
    CUENTAS_FONDO_URL,
    payload,
  );
  return data;
};

const editarCuentaFondo = async (
  id: number,
  payload: CuentaFondoActualizarRequest,
): Promise<CuentaFondoResponse> => {
  const { data } = await httpClient.put<CuentaFondoResponse>(
    `${CUENTAS_FONDO_URL}/${id}`,
    payload,
  );
  return data;
};

const activarCuentaFondo = async (id: number): Promise<void> => {
  await httpClient.patch(`${CUENTAS_FONDO_URL}/${id}/activar`);
};

const desactivarCuentaFondo = async (id: number): Promise<void> => {
  await httpClient.patch(`${CUENTAS_FONDO_URL}/${id}/desactivar`);
};

// Asientos manuales (solo POST)
const crearAsientoManual = async (
  payload: CrearAsientoContableRequest,
): Promise<AsientoContableDetailResponse> => {
  const { data } = await httpClient.post<AsientoContableDetailResponse>(
    ASIENTOS_URL,
    payload,
  );
  return data;
};

// Reportes contables
const obtenerLibroDiario = async (
  desde: string,
  hasta: string,
): Promise<LibroDiarioResponse> => {
  const { data } = await httpClient.get<LibroDiarioResponse>(
    `${REPORTES_URL}/libro-diario`,
    { params: { desde, hasta } },
  );
  return data;
};

const obtenerLibroMayor = async (
  cuentaContableId: number,
  desde: string,
  hasta: string,
): Promise<LibroMayorResponse> => {
  const { data } = await httpClient.get<LibroMayorResponse>(
    `${REPORTES_URL}/libro-mayor/${cuentaContableId}`,
    { params: { desde, hasta } },
  );
  return data;
};

const obtenerSumasSaldos = async (
  desde: string,
  hasta: string,
): Promise<BalanceSumasSaldosResponse> => {
  const { data } = await httpClient.get<BalanceSumasSaldosResponse>(
    `${REPORTES_URL}/sumas-saldos`,
    { params: { desde, hasta } },
  );
  return data;
};

// Reconciliación (SUPERADMIN)
const obtenerUltimaReconciliacion =
  async (): Promise<ReporteReconciliacionResponse | null> => {
    const response = await httpClient.get<ReporteReconciliacionResponse>(
      `${RECONCILIACION_URL}/ultimo`,
    );
    return response.status === 204 ? null : response.data;
  };

const ejecutarReconciliacion =
  async (): Promise<ReporteReconciliacionResponse> => {
    const { data } = await httpClient.post<ReporteReconciliacionResponse>(
      `${RECONCILIACION_URL}/ejecutar`,
    );
    return data;
  };

export const contabilidadApi = {
  listarCuentasContable,
  crearCuentaContable,
  editarCuentaContable,
  desactivarCuentaContable,
  activarCuentaContable,
  listarCuentasAutomaticas,
  asignarCuentaAutomatica,
  listarCuentasFondo,
  crearCuentaFondo,
  editarCuentaFondo,
  activarCuentaFondo,
  desactivarCuentaFondo,
  crearAsientoManual,
  obtenerLibroDiario,
  obtenerLibroMayor,
  obtenerSumasSaldos,
  obtenerUltimaReconciliacion,
  ejecutarReconciliacion,
};
