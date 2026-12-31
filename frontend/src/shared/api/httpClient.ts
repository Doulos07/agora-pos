import axios, { AxiosError, type InternalAxiosRequestConfig } from "axios";
import type { AuthTokens } from "@/shared/types/api.types";
import { tokenStorage } from "./tokenStorage";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "/api";

const AUTH_EXCLUDED_PATHS = [
  "/auth/login",
  "/auth/refresh",
  "/auth/logout",
] as const;

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

export const httpClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    "Content-Type": "application/json",
  },
});

// Callback que AuthProvider registra para limpiar sesión y redirigir a /login
let onSessionExpired: (() => void) | null = null;

export const setOnSessionExpired = (handler: () => void): void => {
  onSessionExpired = handler;
};

// Mutex compartido para que N respuestas 401 disparen un solo POST /auth/refresh
let refreshPromise: Promise<string> | null = null;

const isExcludedAuthRoute = (url?: string): boolean => {
  if (!url) return false;
  return AUTH_EXCLUDED_PATHS.some((path) => url.includes(path));
};

const renovarAccessToken = async (): Promise<string> => {
  const refreshToken = tokenStorage.getRefreshToken();
  if (!refreshToken) {
    throw new Error("No hay refresh token disponible");
  }

  // Usamos axios directo (no httpClient) para no pasar por este mismo interceptor
  const { data } = await axios.post<AuthTokens>(
    `${API_BASE_URL}/auth/refresh`,
    { refreshToken },
  );

  tokenStorage.setTokens(data.accessToken, data.refreshToken);

  return data.accessToken;
};

httpClient.interceptors.request.use((config) => {
  const accessToken = tokenStorage.getAccessToken();
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

httpClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined;

    if (
      !originalRequest ||
      error.response?.status !== 401 ||
      originalRequest._retry ||
      isExcludedAuthRoute(originalRequest.url)
    ) {
      return Promise.reject(error);
    }

    originalRequest._retry = true;

    try {
      if (!refreshPromise) {
        refreshPromise = renovarAccessToken().finally(() => {
          refreshPromise = null;
        });
      }

      const newAccessToken = await refreshPromise;
      originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
      return httpClient(originalRequest);
    } catch (refreshError) {
      const hasNoRefreshToken = !tokenStorage.getRefreshToken();
      const isUnauthorized =
        axios.isAxiosError(refreshError) &&
        refreshError.response?.status === 401;

      if (hasNoRefreshToken || isUnauthorized) {
        tokenStorage.clear();
        onSessionExpired?.();
      }
      return Promise.reject(refreshError);
    }
  },
);
