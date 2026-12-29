import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";
import {
  createEmailSchema,
  createPasswordSchema,
} from "@/shared/schemas/primitives";

export const loginSchema = z.object({
  email: createEmailSchema().register(formFieldRegistry, {
    control: "input",
    inputType: "email",
    label: "Correo electrónico",
    placeholder: "usuario@agora.com",
    autoComplete: "email",
  }),
  password: createPasswordSchema().register(formFieldRegistry, {
    control: "input",
    inputType: "password",
    label: "Contraseña",
    placeholder: "Ingresá tu contraseña",
    autoComplete: "current-password",
  }),
});

export type LoginFormValues = z.infer<typeof loginSchema>;
