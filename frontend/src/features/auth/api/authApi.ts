import { httpClient } from "@/shared/api/httpClient";
import type {
  AuthResponse,
  LoginRequest,
  RefreshTokenRequest,
  UsuarioActualResponse,
} from "../types/auth.types";

const BASE_URL = "/auth";

const login = async (payload: LoginRequest): Promise<AuthResponse> => {
  const { data } = await httpClient.post<AuthResponse>(
    `${BASE_URL}/login`,
    payload,
  );
  return data;
};

const refresh = async (payload: RefreshTokenRequest): Promise<AuthResponse> => {
  const { data } = await httpClient.post<AuthResponse>(
    `${BASE_URL}/refresh`,
    payload,
  );
  return data;
};

const logout = async (payload: RefreshTokenRequest): Promise<void> => {
  await httpClient.post(`${BASE_URL}/logout`, payload);
};

const getMe = async (): Promise<UsuarioActualResponse> => {
  const { data } = await httpClient.get<UsuarioActualResponse>(
    `${BASE_URL}/me`,
  );
  return data;
};

export const authApi = {
  login,
  refresh,
  logout,
  getMe,
};
