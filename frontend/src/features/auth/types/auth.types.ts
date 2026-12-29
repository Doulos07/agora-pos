import type { AuthTokens } from "@/shared/types/api.types";

// ========== Request ==========
export interface LoginRequest {
  email: string;
  password: string;
}

export interface RefreshTokenRequest {
  refreshToken: string;
}

// ========== Response ==========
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
