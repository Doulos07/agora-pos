import type { AuthTokens } from "@/shared/types/api.types";

// ========== Auth Request ==========
export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

export interface LoginPinRequest {
  usuarioId: number;
  pin: string;
  refreshToken?: string | null;
}

export interface EstablecerPinRequest {
  pin: string;
}

export interface OperadorPinResponse {
  id: number;
  nombreCompleto: string;
}

// ========== Auth Response ==========
interface DatosCompartidos {
  nombreCompleto: string;
  email: string;
  roles: string[];
}

export interface AuthResponse extends DatosCompartidos, AuthTokens {
  tokenType: string;
  usuarioId: number;
}

export interface UsuarioActualResponse extends DatosCompartidos {
  id: number;
  activo: boolean;
  permisos: string[];
}

// ========== Usuarios ==========
export interface UsuarioResponse {
  id: number;
  nombreCompleto: string;
  email: string;
  activo: boolean;
  tienePin?: boolean;
  creadoEn: string;
  actualizadoEn: string;
  roles: string[];
}

export interface CrearUsuarioRequest {
  nombreCompleto: string;
  email: string;
  password: string;
  rolIds: number[];
}

export interface ActualizarUsuarioRequest {
  nombreCompleto: string;
  email: string;
  rolIds: number[];
}

export interface CambiarPasswordRequest {
  nuevaPassword: string;
}

// ========== Roles y Permisos ==========
export interface PermisoResponse {
  id: number;
  codigo: string;
  modulo: string;
  descripcion: string | null;
}

export interface RolResponse {
  id: number;
  nombre: string;
  descripcion: string | null;
  permisos: PermisoResponse[];
}

export interface RolRequest {
  nombre: string;
  descripcion: string | null;
  permisoIds: number[];
}
