export type TipoMovimientoStock =
  | "VENTA"
  | "COMPRA"
  | "MERMA"
  | "AJUSTE"
  | "DEVOLUCION_CLIENTE"
  | "ANULACION_VENTA"
  | "ANULACION_COMPRA"
  | "RESERVA_PEDIDO"
  | "LIBERACION_PEDIDO";

export type DireccionMovimientoStock = "ENTRADA" | "SALIDA";

export interface MovimientoStockResponse {
  id: number;
  productoId: number;
  productoNombre: string;
  usuarioId: number;
  usuarioNombre: string;
  tipo: TipoMovimientoStock;
  direccion: DireccionMovimientoStock;
  cantidad: number;
  motivo: string | null;
  ventaItemId: number | null;
  compraItemId: number | null;
  devolucionItemId: number | null;
  pedidoItemId: number | null;
  fecha: string;
}

export interface RegistrarMermaRequest {
  productoId: number;
  cantidad: number;
  motivo: string;
}

export interface RegistrarAjusteStockRequest {
  productoId: number;
  direccion: DireccionMovimientoStock;
  cantidad: number;
  motivo: string;
}
