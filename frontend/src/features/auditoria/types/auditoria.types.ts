export type EntidadAuditada =
  | "CLIENTE"
  | "PROVEEDOR"
  | "CONFIGURACION_LOCAL"
  | "USUARIO"
  | "MEDIO_PAGO";

export type AccionAuditoria =
  | "CREAR"
  | "ACTUALIZAR"
  | "DESACTIVAR"
  | "ACTIVAR";

export interface AuditoriaEventoResponse {
  id: number;
  entidad: EntidadAuditada;
  entidadId: number;
  accion: AccionAuditoria;
  usuarioId: number;
  usuarioEmail: string;
  fecha: string;
  datosAnteriores: Record<string, unknown> | null;
  datosNuevos: Record<string, unknown> | null;
}

export interface AuditoriaFiltros {
  entidad?: EntidadAuditada;
  entidadId?: number;
  accion?: AccionAuditoria;
  usuarioId?: number;
  desde?: string;
  hasta?: string;
  page?: number;
  size?: number;
}
