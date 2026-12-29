import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";
import { createEmailSchema } from "@/shared/schemas/primitives";

export const crearUsuarioSchema = z.object({
  nombreCompleto: z
    .string()
    .trim()
    .min(1, "El nombre completo es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre completo",
      placeholder: "Ej. Juan Pérez",
    }),
  email: createEmailSchema().register(formFieldRegistry, {
    control: "input",
    inputType: "email",
    label: "Correo electrónico",
    placeholder: "usuario@agora.com",
  }),
  password: z
    .string()
    .min(8, "La contraseña debe tener entre 8 y 100 caracteres")
    .max(100, "La contraseña debe tener entre 8 y 100 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "password",
      label: "Contraseña inicial",
      placeholder: "Mínimo 8 caracteres",
    }),
  rolIds: z
    .array(z.number().int().positive())
    .min(1, "El usuario debe tener al menos un rol asignado"),
});

export const actualizarUsuarioSchema = z.object({
  nombreCompleto: z
    .string()
    .trim()
    .min(1, "El nombre completo es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre completo",
      placeholder: "Ej. Juan Pérez",
    }),
  email: createEmailSchema().register(formFieldRegistry, {
    control: "input",
    inputType: "email",
    label: "Correo electrónico",
    placeholder: "usuario@agora.com",
  }),
  rolIds: z
    .array(z.number().int().positive())
    .min(1, "El usuario debe tener al menos un rol asignado"),
});

export const cambiarPasswordSchema = z.object({
  nuevaPassword: z
    .string()
    .min(8, "La contraseña debe tener entre 8 y 100 caracteres")
    .max(100, "La contraseña debe tener entre 8 y 100 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "password",
      label: "Nueva contraseña",
      placeholder: "Mínimo 8 caracteres",
    }),
});

export type CrearUsuarioFormValues = z.infer<typeof crearUsuarioSchema>;
export type ActualizarUsuarioFormValues = z.infer<
  typeof actualizarUsuarioSchema
>;
export type CambiarPasswordFormValues = z.infer<typeof cambiarPasswordSchema>;
