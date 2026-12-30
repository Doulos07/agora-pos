export { TicketImprimible } from "./components/TicketImprimible";
export {
  useAnularVentaMutation,
  useCrearDevolucionMutation,
  useCrearVentaMutation,
  useDevolucionesVentaQuery,
  useLiquidacionRubrosQuery,
  useSimularVentaMutation,
  useVentaQuery,
  useVentasRangoQuery,
  ventasKeys,
} from "./hooks/useVentas";
export { DevolucionesPage } from "./pages/DevolucionesPage";
export { LiquidacionRubrosPage } from "./pages/LiquidacionRubrosPage";
export { PosPage } from "./pages/PosPage";
export { VentasHistorialPage } from "./pages/VentasHistorialPage";
export type {
  DevolucionResponse,
  LiquidacionRubrosResponse,
  SimularVentaResponse,
  VentaResponse,
} from "./types/ventas.types";
