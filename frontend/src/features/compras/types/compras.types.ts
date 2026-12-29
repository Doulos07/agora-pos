import type { FormaPago } from "@/features/cajas";

export type EstadoOperacion = "CONFIRMADA" | "ANULADA";
export type EstadoPago = "PENDIENTE" | "PARCIAL" | "PAGADO";

export interface CompraItemResponse {
  id: number;
  productoId: number;
  productoNombre: string;
  cantidadBultos: number;
  unidadesPorBulto: number;
  cantidadUnidades: number;
  costoUnitario: number;
  subtotal: number;
}

export interface CompraResponse {
  id: number;
  idempotencyKey: string;
  proveedorId: number;
  proveedorRazonSocial: string;
  usuarioId: number;
  usuarioNombre: string;
  nroComprobante: string | null;
  estado: EstadoOperacion;
  estadoPago: EstadoPago;
  total: number;
  fecha: string;
  anuladaEn: string | null;
  anuladaPorUsuario: string | null;
  motivoAnulacion: string | null;
  items: CompraItemResponse[];
}

export interface CompraPagoResponse {
  id: number;
  idempotencyKey: string;
  compraId: number;
  cuentaFondoId: number;
  cuentaFondoNombre: string;
  formaPago: FormaPago;
  sesionCajaId: number | null;
  usuarioId: number;
  usuarioNombre: string;
  monto: number;
  estadoPagoCompra: EstadoPago;
  saldoPendienteCompra: number;
  comprobantePago: string | null;
  fecha: string;
}

export interface CrearCompraItemRequest {
  productoId: number;
  cantidadBultos: number;
  unidadesPorBulto: number;
  costoUnitario: number;
}

export interface CrearCompraRequest {
  idempotencyKey: string;
  proveedorId: number;
  nroComprobante: string | null;
  items: CrearCompraItemRequest[];
}

export interface RegistrarCompraPagoRequest {
  idempotencyKey: string;
  cuentaFondoId: number;
  formaPago: FormaPago;
  monto: number;
  comprobantePago: string | null;
}

export interface AnularCompraRequest {
  motivo: string;
}
