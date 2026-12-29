import { z } from "zod";

export const createEmailSchema = () =>
  z.email("Ingresá un correo válido").trim();

export const createPasswordSchema = (minLength = 1) =>
  z
    .string()
    .min(
      minLength,
      minLength === 1
        ? "Ingresá tu contraseña"
        : `La contraseña debe tener al menos ${minLength} caracteres`,
    );

/** Siempre string para preservar ceros iniciales en códigos de barras. */
export const createCodigoBarrasSchema = () =>
  z.string().trim().min(1, "El código de barras es obligatorio");
