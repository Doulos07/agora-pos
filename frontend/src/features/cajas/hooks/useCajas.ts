import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useSyncExternalStore } from "react";
import { cajasApi } from "../api/cajasApi";
import type {
  ActualizarMedioPagoRequest,
  CerrarSesionCajaRequest,
  CrearCajaRequest,
  CrearMedioPagoRequest,
  CrearSesionCajaRequest,
  MovimientoFondoFiltros,
  MovimientoFondoRequest,
  SesionFiltros,
} from "../types/cajas.types";

export const cajasKeys = {
  cajas: ["cajas"] as const,
  mediosPago: (soloActivos = false) => ["medios-pago", { soloActivos }] as const,
  miSesion: () => ["sesiones-caja", "activa"] as const,
  sesionesAdmin: (filtros: SesionFiltros = {}) =>
    ["sesiones-caja", "admin", filtros] as const,
  movimientosFondo: (filtros: MovimientoFondoFiltros = {}) =>
    ["movimientos-fondo", filtros] as const,
};

export const useCajasQuery = () =>
  useQuery({
    queryKey: cajasKeys.cajas,
    queryFn: cajasApi.listarCajas,
  });

export const useCrearCajaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearCajaRequest) => cajasApi.crearCaja(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: cajasKeys.cajas }),
  });
};

export const useEditarCajaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: CrearCajaRequest }) =>
      cajasApi.editarCaja(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: cajasKeys.cajas }),
  });
};

export const useToggleCajaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar ? cajasApi.activarCaja(id) : cajasApi.desactivarCaja(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: cajasKeys.cajas }),
  });
};

export const useMediosPagoQuery = (
  soloActivos = false,
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: cajasKeys.mediosPago(soloActivos),
    queryFn: () => cajasApi.listarMediosPago(soloActivos),
    enabled: options?.enabled ?? true,
  });

export const useCrearMedioPagoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearMedioPagoRequest) =>
      cajasApi.crearMedioPago(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["medios-pago"] }),
  });
};

export const useEditarMedioPagoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: ActualizarMedioPagoRequest;
    }) => cajasApi.editarMedioPago(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["medios-pago"] }),
  });
};

export const useToggleMedioPagoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? cajasApi.activarMedioPago(id)
        : cajasApi.desactivarMedioPago(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["medios-pago"] }),
  });
};

export const useMiSesionActivaQuery = (enabled = true) =>
  useQuery({
    queryKey: cajasKeys.miSesion(),
    queryFn: cajasApi.obtenerMiSesionActiva,
    enabled,
    retry: false,
  });

export const useSesionesAbiertasQuery = (enabled = true) =>
  useQuery({
    queryKey: ["sesiones-caja", "abiertas"] as const,
    queryFn: cajasApi.listarSesionesAbiertas,
    enabled,
  });

export const TERMINAL_CAJA_STORAGE_KEY = "agora_pos_caja_id";
const TERMINAL_CAJA_EVENT = "agora-terminal-caja-change";

const subscribeTerminalCaja = (onChange: () => void) => {
  window.addEventListener(TERMINAL_CAJA_EVENT, onChange);
  window.addEventListener("storage", onChange);
  return () => {
    window.removeEventListener(TERMINAL_CAJA_EVENT, onChange);
    window.removeEventListener("storage", onChange);
  };
};

const getTerminalCajaSnapshot = (): string | null => {
  if (typeof window === "undefined") return null;
  return window.localStorage.getItem(TERMINAL_CAJA_STORAGE_KEY);
};

export const setTerminalCajaId = (cajaId: number): void => {
  if (typeof window === "undefined") return;
  window.localStorage.setItem(TERMINAL_CAJA_STORAGE_KEY, String(cajaId));
  window.dispatchEvent(new Event(TERMINAL_CAJA_EVENT));
};

export const clearTerminalCajaId = (): void => {
  if (typeof window === "undefined") return;
  window.localStorage.removeItem(TERMINAL_CAJA_STORAGE_KEY);
  window.dispatchEvent(new Event(TERMINAL_CAJA_EVENT));
};

export const useTerminalCajaId = (): string | null =>
  useSyncExternalStore(
    subscribeTerminalCaja,
    getTerminalCajaSnapshot,
    () => null,
  );

/**
 * Resuelve la sesión de caja operativa respetando la terminal física:
 * 1) Prioriza la sesión abierta propia del usuario.
 * 2) Si no tiene sesión propia, toma únicamente una sesión ABIERTA cuya caja
 *    coincida con la vinculada a esta computadora (`agora_pos_caja_id`),
 *    evitando que una PC nueva (ej. Caja 2) secuestre Caja 1 por accidente.
 */
export const useSesionCajaOperativaQuery = (enabled = true) => {
  const terminalCajaId = useTerminalCajaId();
  const mia = useMiSesionActivaQuery(enabled);
  const abiertas = useSesionesAbiertasQuery(
    enabled && !mia.isLoading && !mia.data,
  );
  const sesionesAbiertas = abiertas.data ?? [];
  const sesionDeEstaPc = terminalCajaId
    ? (sesionesAbiertas.find((s) => String(s.cajaId) === terminalCajaId) ??
      null)
    : null;
  const sesionActiva = mia.data ?? sesionDeEstaPc;
  const esSesionAjena = !mia.data && Boolean(sesionActiva);
  const isLoading = mia.isLoading || (!mia.data && abiertas.isLoading);

  return {
    sesionActiva,
    esSesionAjena,
    sesionesAbiertas,
    terminalCajaId,
    isLoading,
  };
};

export const useAbrirSesionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearSesionCajaRequest) =>
      cajasApi.abrirSesion(payload),
    onSuccess: (sesion) => {
      setTerminalCajaId(sesion.cajaId);
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: cajasKeys.cajas });
    },
  });
};

export const useCerrarSesionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      sesionId,
      payload,
    }: {
      sesionId: number;
      payload: CerrarSesionCajaRequest;
    }) => cajasApi.cerrarSesion(sesionId, payload),
    onSuccess: () => {
      // Limpia inmediatamente la sesión activa para no mostrar la sesión ya cerrada
      qc.setQueryData(cajasKeys.miSesion(), null);
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: cajasKeys.cajas });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
    },
  });
};

export const useSesionesAdminQuery = (
  filtros: SesionFiltros = {},
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: cajasKeys.sesionesAdmin(filtros),
    queryFn: () => cajasApi.listarSesionesAdmin(filtros),
    enabled: options?.enabled ?? true,
  });

export const useMovimientosFondoQuery = (
  filtros: MovimientoFondoFiltros = {},
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: cajasKeys.movimientosFondo(filtros),
    queryFn: () => cajasApi.listarMovimientosFondo(filtros),
    enabled: options?.enabled ?? true,
  });

export const useRegistrarMovimientoFondoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: MovimientoFondoRequest) =>
      cajasApi.registrarMovimientoFondo(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["movimientos-fondo"] });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: cajasKeys.cajas });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
    },
  });
};
