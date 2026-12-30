import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { clientesApi } from "../api/clientesApi";
import type {
  ActualizarClienteRequest,
  ClienteFiltros,
  CrearClienteRequest,
  RegistrarCobroClienteRequest,
} from "../types/clientes.types";

export const clientesKeys = {
  all: ["clientes"] as const,
  list: (filtros: ClienteFiltros = {}) =>
    ["clientes", "list", filtros] as const,
  cobros: (clienteId: number) => ["clientes", clienteId, "cobros"] as const,
};

export const useClientesQuery = (filtros: ClienteFiltros = {}) =>
  useQuery({
    queryKey: clientesKeys.list(filtros),
    queryFn: () => clientesApi.buscarClientes(filtros),
  });

export const useCrearClienteMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearClienteRequest) =>
      clientesApi.crearCliente(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: clientesKeys.all }),
  });
};

export const useEditarClienteMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: ActualizarClienteRequest;
    }) => clientesApi.editarCliente(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: clientesKeys.all }),
  });
};

export const useToggleClienteMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? clientesApi.activarCliente(id)
        : clientesApi.desactivarCliente(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: clientesKeys.all }),
  });
};

export const useCobrosClienteQuery = (clienteId: number | null) =>
  useQuery({
    queryKey: clientesKeys.cobros(clienteId ?? 0),
    queryFn: () => clientesApi.listarCobrosCliente(clienteId ?? 0),
    enabled: Boolean(clienteId),
  });

export const useRegistrarCobroClienteMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: RegistrarCobroClienteRequest) =>
      clientesApi.registrarCobro(payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: clientesKeys.all });
      qc.invalidateQueries({
        queryKey: clientesKeys.cobros(variables.clienteId),
      });
      qc.invalidateQueries({ queryKey: ["cuentas-fondo"] });
      qc.invalidateQueries({ queryKey: ["movimientos-fondo"] });
      qc.invalidateQueries({ queryKey: ["sesiones-caja"] });
      qc.invalidateQueries({ queryKey: ["contabilidad"] });
      qc.invalidateQueries({ queryKey: ["cajas"] });
    },
  });
};
