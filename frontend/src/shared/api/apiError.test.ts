import { AxiosError, AxiosHeaders, type InternalAxiosRequestConfig } from "axios";
import { renderHook } from "@testing-library/react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { beforeEach, describe, expect, it, vi } from "vitest";
import type { ApiErrorResponse } from "@/shared/types/api.types";
import { handleFormApiError } from "./apiError";

vi.mock("sonner", () => ({
  toast: {
    error: vi.fn(),
  },
}));

const createAxiosError = (data: ApiErrorResponse) => {
  const config: InternalAxiosRequestConfig = {
    headers: new AxiosHeaders(),
  };

  return new AxiosError<ApiErrorResponse>(
    data.message,
    String(data.status),
    config,
    undefined,
    {
      data,
      status: data.status,
      statusText: data.error,
      headers: {},
      config,
    },
  );
};

describe("handleFormApiError", () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it("mapea fieldErrors de un 400 directamente al formulario", () => {
    const { result } = renderHook(() =>
      useForm<{ cuentaFondoId: string }>({
        defaultValues: { cuentaFondoId: "" },
      }),
    );

    const error = createAxiosError({
      timestamp: "2026-12-29T13:42:05Z",
      status: 400,
      error: "Bad Request",
      message: "Error de validación en los datos enviados",
      path: "/api/cajas",
      fieldErrors: {
        cuentaFondoId: "La cuenta de fondo es obligatoria",
      },
    });

    handleFormApiError(error, result.current, { fields: ["cuentaFondoId"] });

    expect(result.current.getFieldState("cuentaFondoId").error?.message).toBe(
      "La cuenta de fondo es obligatoria",
    );
    expect(toast.error).not.toHaveBeenCalled();
  });

  it("muestra toast sin limpiar el formulario ante 409", () => {
    const { result } = renderHook(() =>
      useForm<{ nombre: string }>({
        defaultValues: { nombre: "Caja 1" },
      }),
    );

    const error = createAxiosError({
      timestamp: "2026-12-29T13:42:05Z",
      status: 409,
      error: "Conflict",
      message: "Ya existe una caja con ese nombre",
      path: "/api/cajas",
    });

    handleFormApiError(error, result.current, { fields: ["nombre"] });

    expect(toast.error).toHaveBeenCalledWith("Ya existe una caja con ese nombre");
    expect(result.current.getValues("nombre")).toBe("Caja 1");
  });
});
