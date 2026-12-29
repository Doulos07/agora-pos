import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";

export const proveedorSchema = z.object({
  razonSocial: z
    .string()
    .trim()
    .min(1, "La razón social es obligatoria")
    .register(formFieldRegistry, {
      control: "input",
      label: "Razón social",
    }),
  nombreFantasia: z
    .string()
    .trim()
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre de fantasía",
      placeholder: "Opcional",
    }),
  cuit: z
    .string()
    .trim()
    .max(20, "Máximo 20 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "CUIT",
      placeholder: "Ej. 30-12345678-9",
    }),
  telefono: z
    .string()
    .trim()
    .min(1, "El teléfono es obligatorio")
    .max(50, "Máximo 50 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "tel",
      label: "Teléfono",
    }),
  telefonoOpcional: z
    .string()
    .trim()
    .max(50, "Máximo 50 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "tel",
      label: "Teléfono alternativo",
    }),
});

export type ProveedorFormValues = z.infer<typeof proveedorSchema>;
