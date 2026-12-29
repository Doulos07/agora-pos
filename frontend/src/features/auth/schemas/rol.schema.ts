import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";

export const rolSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre del rol es obligatorio")
    .max(100, "El nombre no puede superar los 100 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre del rol",
      placeholder: "Ej. SUPERVISOR",
    }),
  descripcion: z
    .string()
    .trim()
    .register(formFieldRegistry, {
      control: "textarea",
      label: "Descripción",
      placeholder: "Alcance operativo del rol (opcional)",
      rows: 2,
    }),
  permisoIds: z
    .array(z.number().int().positive())
    .min(1, "El rol debe tener al menos un permiso asignado"),
});

export type RolFormValues = z.infer<typeof rolSchema>;
