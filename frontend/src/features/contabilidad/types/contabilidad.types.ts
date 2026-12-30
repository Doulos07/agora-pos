export type TipoCuentaContable =
  | "ACTIVO"
  | "PASIVO"
  | "PATRIMONIO_NETO"
  | "INGRESO"
  | "EGRESO";

export type TipoCuentaFondo = "EFECTIVO" | "BANCO" | "BILLETERA_VIRTUAL";

export type ConceptoContable =
  | "VENTAS"
  | "MERCADERIAS"
  | "DEUDORES"
  | "PROVEEDORES"
  | "AJUSTES_STOCK"
  | "CMV"
  | "DIFERENCIA_CAJA"
  | "DESCUENTOS_OTORGADOS"
  | "RECARGOS_FINANCIEROS";

export type TipoCacheReconciliacion =
  | "CUENTA_FONDO"
  | "STOCK_PRODUCTO"
  | "SALDO_CLIENTE"
  | "SALDO_PROVEEDOR";

// ========== Plan de Cuentas ==========
export interface CuentaContableResponse {
  id: number;
  padreId: number | null;
  codigo: string;
  nombre: string;
  tipo: TipoCuentaContable;
  imputable: boolean;
  activo: boolean;
}

export interface CuentaContableRequest {
  padreId: number | null;
  codigo: string;
  nombre: string;
  tipo: TipoCuentaContable;
  imputable: boolean;
}

export interface CuentaContableFiltros {
  tipo?: TipoCuentaContable;
  imputable?: boolean;
  activo?: boolean;
}

// ========== Cuentas Automáticas ==========
export interface CuentaAutomaticaResponse {
  concepto: ConceptoContable;
  cuentaContableId: number | null;
  cuentaCodigo: string | null;
  cuentaNombre: string | null;
}

export interface AsignarCuentaAutomaticaRequest {
  cuentaContableId: number;
}

// ========== Cuentas de Fondo ==========
export interface CuentaFondoResponse {
  id: number;
  cuentaContableId: number;
  nombre: string;
  tipo: TipoCuentaFondo;
  saldoActual: number | null;
  activo: boolean;
}

export interface CrearCuentaFondoRequest {
  cuentaContableId: number;
  nombre: string;
  tipo: TipoCuentaFondo;
}

export interface CuentaFondoActualizarRequest {
  nombre: string;
}

// ========== Asientos Contables ==========
export interface CrearLineaAsientoRequest {
  cuentaContableId: number;
  debe: number;
  haber: number;
}

export interface CrearAsientoContableRequest {
  descripcion: string;
  lineas: CrearLineaAsientoRequest[];
}

export interface LineaAsientoResponse {
  id: number;
  cuentaContableId: number;
  cuentaCodigo: string;
  cuentaNombre: string;
  debe: number;
  haber: number;
}

export interface AsientoContableDetailResponse {
  id: number;
  descripcion: string;
  fecha: string;
  usuarioNombre: string;
  lineas: LineaAsientoResponse[];
}

// ========== Reportes Contables ==========
export interface LibroDiarioResponse {
  desde: string;
  hasta: string;
  zonaHoraria: string;
  totalDebe: number;
  totalHaber: number;
  asientos: AsientoContableDetailResponse[];
}

export interface LibroMayorMovimientoResponse {
  asientoId: number;
  fecha: string;
  descripcion: string;
  debe: number;
  haber: number;
  saldoAcumulado: number;
}

export interface LibroMayorResponse {
  cuentaContableId: number;
  codigo: string;
  nombre: string;
  tipo: TipoCuentaContable;
  desde: string;
  hasta: string;
  zonaHoraria: string;
  saldoAnterior: number;
  totalDebe: number;
  totalHaber: number;
  saldoFinal: number;
  movimientos: LibroMayorMovimientoResponse[];
}

export interface SumaSaldoItemResponse {
  cuentaContableId: number;
  codigo: string;
  nombre: string;
  tipo: TipoCuentaContable;
  sumaDebe: number;
  sumaHaber: number;
  saldoDeudor: number;
  saldoAcreedor: number;
}

export interface BalanceSumasSaldosResponse {
  desde: string;
  hasta: string;
  zonaHoraria: string;
  totalSumaDebe: number;
  totalSumaHaber: number;
  totalSaldoDeudor: number;
  totalSaldoAcreedor: number;
  cuentas: SumaSaldoItemResponse[];
}

// ========== Reconciliación ==========
export interface DiscrepanciaCache {
  tipo: TipoCacheReconciliacion;
  entidadId: number;
  descripcion: string;
  valorCache: number;
  valorCalculado: number;
  diferencia: number;
}

export interface ReporteReconciliacionResponse {
  ejecutadoEn: string;
  consistente: boolean;
  totalDiscrepancias: number;
  discrepancias: DiscrepanciaCache[];
}
