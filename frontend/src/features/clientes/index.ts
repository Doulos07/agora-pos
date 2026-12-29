export {
  clientesKeys,
  useClientesQuery,
  useCobrosClienteQuery,
  useCrearClienteMutation,
  useEditarClienteMutation,
  useRegistrarCobroClienteMutation,
  useToggleClienteMutation,
} from "./hooks/useClientes";
export { ClientesPage } from "./pages/ClientesPage";
export { CobrosClientePage } from "./pages/CobrosClientePage";
export type {
  ClienteFiltros,
  ClienteResponse,
  CobroClienteResponse,
  RegistrarCobroClienteRequest,
} from "./types/clientes.types";
