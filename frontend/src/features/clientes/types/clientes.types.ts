import type { FormaPago } from "@/features/cajas";

export interface ClienteResponse {
  id: number;
  dni: string;
  nombreCompleto: string;
  telefono: string | null;
  telefonoOpcional: string | null;
  limiteCredito: number;
  saldo: number;
  creditoDisponible: number;
  activo: boolean;
}

export interface CrearClienteRequest {
  dni: string;
  nombreCompleto: string;
  telefono: string | null;
  telefonoOpcional: string | null;
  limiteCredito: number | null;
}

export interface ActualizarClienteRequest {
  dni: string;
  nombreCompleto: string;
  telefono: string | null;
  telefonoOpcional: string | null;
  limiteCredito: number;
}

export interface ClienteFiltros {
  texto?: string;
  soloActivos?: boolean;
  soloConDeuda?: boolean;
}

export interface CobroClienteResponse {
  id: number;
  idempotencyKey: string;
  clienteId: number;
  clienteNombre: string;
  cuentaFondoId: number;
  cuentaFondoNombre: string;
  formaPago: FormaPago;
  sesionCajaId: number | null;
  usuarioId: number;
  usuarioNombre: string;
  monto: number;
  saldoClienteResultante: number;
  comprobantePago: string | null;
  observacion: string | null;
  fecha: string;
}

export interface RegistrarCobroClienteRequest {
  idempotencyKey: string;
  clienteId: number;
  cuentaFondoId: number;
  formaPago: FormaPago;
  monto: number;
  comprobantePago: string | null;
  observacion: string | null;
}
