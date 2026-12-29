export {
  comprasKeys,
  useAnularCompraMutation,
  useCompraQuery,
  useComprasQuery,
  useCrearCompraMutation,
  usePagosCompraQuery,
  useRegistrarCompraPagoMutation,
} from "./hooks/useCompras";
export { ComprasPage } from "./pages/ComprasPage";
export { NuevaCompraPage } from "./pages/NuevaCompraPage";
export type {
  CompraItemResponse,
  CompraPagoResponse,
  CompraResponse,
  EstadoOperacion,
  EstadoPago,
} from "./types/compras.types";
