export type EstadoCaja = "ABIERTA" | "CERRADA";

export type FormaPago =
  | "EFECTIVO"
  | "TRANSFERENCIA"
  | "DEBITO"
  | "CREDITO"
  | "QR"
  | "CHEQUE";

/** Valores reales del enum `TipoMovimientoFondo` en backend. */
export type TipoMovimientoFondo =
  | "TRANSFERENCIA"
  | "APORTE"
  | "INGRESO"
  | "RETIRO"
  | "GASTO";

export interface CajaListResponse {
  id: number;
  nombre: string;
  ubicacion: string | null;
  activo: boolean;
  cuentaFondoId: number;
  saldoActual: number | null;
}

export interface CajaDetailResponse extends CajaListResponse {
  creadoEn: string;
  actualizadoEn: string;
}

export interface CrearCajaRequest {
  nombre: string;
  ubicacion: string | null;
  cuentaFondoId: number;
}

export interface MedioPagoResponse {
  id: number;
  nombre: string;
  formaPago: FormaPago | null;
  cuentaFondoId: number | null;
  cuentaFondoNombre: string | null;
  esCuentaCorriente: boolean;
  usaFondoCaja: boolean;
  recargoPorcentaje: number;
  descuentoPorcentaje: number;
  activo: boolean;
}

export interface CrearMedioPagoRequest {
  nombre: string;
  formaPago: FormaPago | null;
  cuentaFondoId: number | null;
  esCuentaCorriente: boolean;
  usaFondoCaja: boolean;
  recargoPorcentaje: number;
  descuentoPorcentaje: number;
}

export interface ActualizarMedioPagoRequest {
  nombre: string;
  recargoPorcentaje: number;
  descuentoPorcentaje: number;
}

export interface CrearSesionCajaRequest {
  cajaId: number;
  montoInicial: number;
}

export interface CerrarSesionCajaRequest {
  efectivoDeclarado: number;
}

/** Vista operativa de cajero (arqueo ciego: sin efectivoEsperado ni diferencia). */
export interface SesionCajaOperativaResponse {
  id: number;
  cajaId: number;
  cajaNombre: string;
  usuarioApertura: string;
  montoInicial: number;
  efectivoDeclarado: number | null;
  estado: EstadoCaja;
  fechaApertura: string;
  fechaCierre: string | null;
}

export interface SesionCajaAdminResponse {
  id: number;
  cajaId: number;
  cajaNombre: string;
  usuarioApertura: string;
  usuarioCierre: string | null;
  montoInicial: number;
  efectivoEsperado: number | null;
  efectivoDeclarado: number | null;
  diferencia: number | null;
  estado: EstadoCaja;
  fechaApertura: string;
  fechaCierre: string | null;
}

export interface SesionFiltros {
  cajaId?: number;
  estado?: EstadoCaja;
  desde?: string;
  hasta?: string;
}

export interface MovimientoFondoFiltros {
  desde?: string;
  hasta?: string;
  tipo?: TipoMovimientoFondo;
  cuentaFondoId?: number;
}

export interface MovimientoFondoRequest {
  idempotencyKey: string;
  tipo: TipoMovimientoFondo;
  cuentaFondoOrigenId: number | null;
  cuentaFondoDestinoId: number | null;
  cuentaContableContrapartidaId: number | null;
  monto: number;
  motivo: string;
}

export interface MovimientoFondoResponse {
  id: number;
  idempotencyKey: string;
  tipo: TipoMovimientoFondo;
  cuentaOrigenId: number | null;
  cuentaOrigenNombre: string | null;
  cuentaDestinoId: number | null;
  cuentaDestinoNombre: string | null;
  cuentaContableContrapartidaId: number | null;
  cuentaContableContrapartidaCodigo: string | null;
  cuentaContableContrapartidaNombre: string | null;
  sesionCajaId: number | null;
  usuarioId: number;
  usuarioNombre: string;
  monto: number;
  motivo: string;
  fecha: string;
}
