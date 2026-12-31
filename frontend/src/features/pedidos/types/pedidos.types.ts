export type EstadoPedido = "PENDIENTE" | "LISTO" | "ENTREGADO" | "CANCELADO";

export interface PedidoItemResponse {
  id: number;
  productoId: number;
  productoNombre: string;
  unidadMedida: string;
  precioVentaActual: number;
  cantidad: number;
  controlaStock: boolean;
}

export interface PedidoResponse {
  id: number;
  idempotencyKey: string;
  clienteId: number;
  clienteNombre: string;
  clienteDni: string;
  usuarioId: number;
  usuarioNombre: string;
  estado: EstadoPedido;
  nota: string | null;
  ventaId: number | null;
  fechaCreacion: string;
  fechaEntrega: string | null;
  fechaCancelacion: string | null;
  motivoCancelacion: string | null;
  items: PedidoItemResponse[];
}

export interface CrearPedidoItemRequest {
  productoId: number;
  cantidad: number;
}

export interface CrearPedidoRequest {
  idempotencyKey: string;
  clienteId: number;
  nota: string | null;
  items: CrearPedidoItemRequest[];
}

export interface CancelarPedidoRequest {
  motivo?: string | null;
}

export interface PedidoFiltros {
  estado?: EstadoPedido;
  clienteId?: number;
  desde?: string;
  hasta?: string;
}
