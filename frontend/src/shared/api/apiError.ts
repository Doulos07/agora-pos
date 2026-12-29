import axios from "axios";
import type { FieldValues, Path, UseFormReturn } from "react-hook-form";
import { toast } from "sonner";
import type { ApiErrorResponse } from "@/shared/types/api.types";

const DEFAULT_ERROR_MESSAGE =
  "Error de conexión. Verificá tu red e intentá nuevamente.";

const DEFAULT_FORBIDDEN_MESSAGE =
  "No tenés permisos suficientes para realizar esta acción.";

export const getApiError = (error: unknown): ApiErrorResponse | undefined => {
  if (!axios.isAxiosError<ApiErrorResponse>(error)) {
    return undefined;
  }

  return error.response?.data;
};

/**
 * Muestra un toast consistente para mutaciones que no tienen formulario
 * (ej. eliminar, activar, desactivar).
 */
export const toastApiError = (
  error: unknown,
  fallbackMessage = DEFAULT_ERROR_MESSAGE,
): void => {
  const apiError = getApiError(error);

  if (!apiError) {
    toast.error(fallbackMessage);
    return;
  }

  if (apiError.status === 403) {
    toast.error(apiError.message || DEFAULT_FORBIDDEN_MESSAGE);
    return;
  }

  toast.error(apiError.message || fallbackMessage);
};

interface HandleFormApiErrorOptions {
  /** Mensaje fallback si no hay respuesta HTTP o viene sin `message`. */
  fallbackMessage?: string;
  /** Lista opcional de campos permitidos para mapear con `form.setError`. */
  fields?: readonly string[];
}

/**
 * Manejo unificado de `ApiErrorResponse` para formularios con React Hook Form:
 * - `400` con `fieldErrors`: mapea cada error al input con `form.setError`.
 * - `403`, `409`, `422` y otros: muestra `toast.error` con el `message` del backend
 *   sin limpiar el formulario.
 */
export const handleFormApiError = <TValues extends FieldValues>(
  error: unknown,
  form: UseFormReturn<TValues>,
  options?: HandleFormApiErrorOptions,
): void => {
  const apiError = getApiError(error);

  if (apiError?.status === 400 && apiError.fieldErrors) {
    const allowedFields = options?.fields
      ? new Set(options.fields)
      : undefined;

    let mappedAnyField = false;

    for (const [field, message] of Object.entries(apiError.fieldErrors)) {
      if (!allowedFields || allowedFields.has(field)) {
        form.setError(field as Path<TValues>, { message });
        mappedAnyField = true;
      }
    }

    if (mappedAnyField) return;
  }

  toastApiError(error, options?.fallbackMessage);
};
