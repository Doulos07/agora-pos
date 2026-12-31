import type { EstadoOperacion } from "@/features/compras";

export interface CrearVentaItemRequest {
  productoId: number | null;
  productoCodigoId: number | null;
  descripcion: string | null;
  rubroId: number | null;
  cantidad: number;
  precioUnitario: number | null;
}

export interface CrearVentaPagoRequest {
  medioPagoId: number;
  montoBase: number;
  omitirAjuste: boolean;
}

export interface SimularVentaRequest {
  items: CrearVentaItemRequest[];
  pagos?: CrearVentaPagoRequest[];
}

export interface CrearVentaRequest {
  idempotencyKey: string;
  sesionCajaId: number;
  clienteId: number | null;
  pedidoId?: number | null;
  items: CrearVentaItemRequest[];
  pagos: CrearVentaPagoRequest[];
}

export interface AnularVentaRequest {
  motivo: string;
  cuentaFondoReversaId: number | null;
}

export interface VentaItemResponse {
  id: number | null;
  productoId: number | null;
  productoCodigoId: number | null;
  promocionId: number | null;
  promocionNombre: string | null;
  descripcion: string;
  rubroId: number;
  rubroNombre: string;
  cantidad: number;
  unidadesPorBulto: number;
  cantidadUnidades: number;
  precioUnitario: number;
  descuentoMonto: number;
  subtotal: number;
}

export interface VentaPagoResponse {
  id: number | null;
  medioPagoId: number;
  medioPagoNombre: string;
  montoBase: number;
  recargo: number;
  descuento: number;
  monto: number;
}

export interface SimularVentaResponse {
  subtotalBruto: number;
  ahorroPromociones: number;
  subtotal: number;
  descuentoTotal: number;
  recargoTotal: number;
  total: number;
  items: VentaItemResponse[];
  pagos: VentaPagoResponse[];
}

export interface VentaResponse {
  id: number;
  idempotencyKey: string;
  sesionCajaId: number;
  cajaNombre: string | null;
  usuarioId: number;
  usuarioNombre: string;
  clienteId: number | null;
  clienteNombre: string | null;
  subtotal: number;
  descuentoTotal: number;
  recargoTotal: number;
  total: number;
  estado: EstadoOperacion;
  fecha: string;
  anuladaEn: string | null;
  anuladaPorUsuario: string | null;
  motivoAnulacion: string | null;
  items: VentaItemResponse[];
  pagos: VentaPagoResponse[];
}

export interface CrearDevolucionItemRequest {
  ventaItemId: number;
  cantidad: number;
  reingresaStock: boolean;
}

export type MotivoDevolucionCategoria =
  | "DEFECTUOSO"
  | "VENCIDO"
  | "DANADO"
  | "ERROR_VENTA"
  | "CAMBIO"
  | "ARREPENTIMIENTO"
  | "OTRO";

export interface CrearDevolucionRequest {
  idempotencyKey: string;
  ventaId: number;
  sesionCajaId: number;
  medioPagoId: number;
  motivoCategoria?: MotivoDevolucionCategoria;
  motivo: string;
  items: CrearDevolucionItemRequest[];
}

export interface DevolucionItemResponse {
  id: number;
  ventaItemId: number;
  descripcion: string;
  cantidad: number;
  cantidadUnidades: number;
  monto: number;
  reingresaStock: boolean;
}

export interface DevolucionResponse {
  id: number;
  idempotencyKey: string;
  ventaId: number;
  sesionCajaId: number;
  usuarioId: number;
  usuarioNombre: string;
  medioPagoId: number;
  medioPagoNombre: string;
  total: number;
  motivoCategoria: MotivoDevolucionCategoria;
  motivo: string;
  fecha: string;
  items: DevolucionItemResponse[];
}

export interface LiquidacionRubroItemResponse {
  rubroId: number;
  rubroNombre: string;
  ventasBrutas: number;
  devoluciones: number;
  ventasNetas: number;
  cmvNeto: number;
  margenBruto: number;
}

export interface LiquidacionRubrosResponse {
  desde: string;
  hasta: string;
  zonaHoraria: string;
  totalVentasBrutas: number;
  totalDevoluciones: number;
  totalVentasNetas: number;
  totalCmvNeto: number;
  totalMargenBruto: number;
  rubros: LiquidacionRubroItemResponse[];
}
