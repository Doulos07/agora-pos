import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { contabilidadApi } from "../api/contabilidadApi";
import type {
  ConceptoContable,
  CrearAsientoContableRequest,
  CrearCuentaFondoRequest,
  CuentaContableFiltros,
  CuentaContableRequest,
  CuentaFondoActualizarRequest,
} from "../types/contabilidad.types";

export const contabilidadKeys = {
  all: ["contabilidad"] as const,
  cuentas: (filtros: CuentaContableFiltros = {}) =>
    [...contabilidadKeys.all, "cuentas", filtros] as const,
  cuentasAutomaticas: () => [...contabilidadKeys.all, "automaticas"] as const,
  cuentasFondo: (soloActivos = false) =>
    ["cuentas-fondo", { soloActivos }] as const,
  libroDiario: (desde: string, hasta: string) =>
    [...contabilidadKeys.all, "libro-diario", desde, hasta] as const,
  libroMayor: (cuentaId: number, desde: string, hasta: string) =>
    [...contabilidadKeys.all, "libro-mayor", cuentaId, desde, hasta] as const,
  sumasSaldos: (desde: string, hasta: string) =>
    [...contabilidadKeys.all, "sumas-saldos", desde, hasta] as const,
  reconciliacion: () => [...contabilidadKeys.all, "reconciliacion"] as const,
};

export const useCuentasContableQuery = (
  filtros: CuentaContableFiltros = {},
  options?: { enabled?: boolean },
) => {
  return useQuery({
    queryKey: contabilidadKeys.cuentas(filtros),
    queryFn: () => contabilidadApi.listarCuentasContable(filtros),
    enabled: options?.enabled ?? true,
  });
};

export const useCrearCuentaContableMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CuentaContableRequest) =>
      contabilidadApi.crearCuentaContable(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: [...contabilidadKeys.all, "cuentas"] });
    },
  });
};

export const useEditarCuentaContableMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: CuentaContableRequest;
    }) => contabilidadApi.editarCuentaContable(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: [...contabilidadKeys.all, "cuentas"] });
    },
  });
};

export const useToggleCuentaContableMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async ({ id, activar }: { id: number; activar: boolean }) => {
      if (activar) {
        await contabilidadApi.activarCuentaContable(id);
      } else {
        await contabilidadApi.desactivarCuentaContable(id);
      }
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: [...contabilidadKeys.all, "cuentas"] });
    },
  });
};

export const useCuentasAutomaticasQuery = () => {
  return useQuery({
    queryKey: contabilidadKeys.cuentasAutomaticas(),
    queryFn: contabilidadApi.listarCuentasAutomaticas,
  });
};

export const useAsignarCuentaAutomaticaMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      concepto,
      cuentaContableId,
    }: {
      concepto: ConceptoContable;
      cuentaContableId: number;
    }) =>
      contabilidadApi.asignarCuentaAutomatica(concepto, { cuentaContableId }),
    onSuccess: () => {
      queryClient.invalidateQueries({
        queryKey: contabilidadKeys.cuentasAutomaticas(),
      });
    },
  });
};

export const useCuentasFondoQuery = (
  soloActivos = false,
  options?: { enabled?: boolean },
) => {
  return useQuery({
    queryKey: contabilidadKeys.cuentasFondo(soloActivos),
    queryFn: () => contabilidadApi.listarCuentasFondo(soloActivos),
    enabled: options?.enabled ?? true,
  });
};

export const useCrearCuentaFondoMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearCuentaFondoRequest) =>
      contabilidadApi.crearCuentaFondo(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["cuentas-fondo"] });
    },
  });
};

export const useEditarCuentaFondoMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: CuentaFondoActualizarRequest;
    }) => contabilidadApi.editarCuentaFondo(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["cuentas-fondo"] });
    },
  });
};

export const useToggleCuentaFondoMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? contabilidadApi.activarCuentaFondo(id)
        : contabilidadApi.desactivarCuentaFondo(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["cuentas-fondo"] });
    },
  });
};

export const useCrearAsientoManualMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearAsientoContableRequest) =>
      contabilidadApi.crearAsientoManual(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: contabilidadKeys.all });
      queryClient.invalidateQueries({ queryKey: ["cuentas-fondo"] });
    },
  });
};

export const useLibroDiarioQuery = (desde: string, hasta: string) => {
  return useQuery({
    queryKey: contabilidadKeys.libroDiario(desde, hasta),
    queryFn: () => contabilidadApi.obtenerLibroDiario(desde, hasta),
    enabled: Boolean(desde && hasta),
  });
};

export const useLibroMayorQuery = (
  cuentaContableId: number | null,
  desde: string,
  hasta: string,
) => {
  return useQuery({
    queryKey: contabilidadKeys.libroMayor(cuentaContableId ?? 0, desde, hasta),
    queryFn: () =>
      contabilidadApi.obtenerLibroMayor(cuentaContableId ?? 0, desde, hasta),
    enabled: Boolean(cuentaContableId && desde && hasta),
  });
};

export const useSumasSaldosQuery = (desde: string, hasta: string) => {
  return useQuery({
    queryKey: contabilidadKeys.sumasSaldos(desde, hasta),
    queryFn: () => contabilidadApi.obtenerSumasSaldos(desde, hasta),
    enabled: Boolean(desde && hasta),
  });
};

export const useUltimaReconciliacionQuery = () => {
  return useQuery({
    queryKey: contabilidadKeys.reconciliacion(),
    queryFn: contabilidadApi.obtenerUltimaReconciliacion,
  });
};

export const useEjecutarReconciliacionMutation = () => {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: contabilidadApi.ejecutarReconciliacion,
    onSuccess: (report) => {
      queryClient.setQueryData(contabilidadKeys.reconciliacion(), report);
    },
  });
};
