import { z } from "zod";
import { formFieldRegistry, type SelectOption } from "@/shared/schemas/formRegistry";

const ZONAS_HORARIAS_OPTIONS: readonly SelectOption[] = [
  { label: "Argentina — Buenos Aires", value: "America/Argentina/Buenos_Aires" },
  { label: "Argentina — Córdoba", value: "America/Argentina/Cordoba" },
  { label: "Argentina — Mendoza", value: "America/Argentina/Mendoza" },
  { label: "Argentina — Salta", value: "America/Argentina/Salta" },
  { label: "Uruguay — Montevideo", value: "America/Montevideo" },
  { label: "Chile — Santiago", value: "America/Santiago" },
  { label: "Brasil — São Paulo", value: "America/Sao_Paulo" },
  { label: "UTC", value: "UTC" },
];

export const configuracionSchema = z.object({
  nombreFantasia: z
    .string()
    .trim()
    .min(1, "El nombre de fantasía es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "text",
      label: "Nombre de fantasía",
      placeholder: "Ej. Ágora Centro",
    }),
  razonSocial: z
    .string()
    .trim()
    .register(formFieldRegistry, {
      control: "input",
      inputType: "text",
      label: "Razón social",
      placeholder: "Opcional",
    }),
  cuit: z
    .string()
    .trim()
    .max(20, "El CUIT no puede superar los 20 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "text",
      label: "CUIT",
      placeholder: "Ej. 20-12345678-9",
    }),
  direccion: z
    .string()
    .trim()
    .register(formFieldRegistry, {
      control: "input",
      inputType: "text",
      label: "Dirección",
      placeholder: "Ej. Av. Siempre Viva 742",
    }),
  telefono: z
    .string()
    .trim()
    .max(50, "El teléfono no puede superar los 50 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "tel",
      label: "Teléfono",
      placeholder: "Ej. +54 11 1234-5678",
    }),
  zonaHoraria: z
    .string()
    .trim()
    .min(1, "La zona horaria es obligatoria")
    .max(50, "La zona horaria no puede superar los 50 caracteres")
    .register(formFieldRegistry, {
      control: "select",
      label: "Zona horaria",
      options: ZONAS_HORARIAS_OPTIONS,
    }),
  limiteCreditoDefault: z
    .number({ error: "El límite de crédito por defecto es obligatorio" })
    .finite("Ingresá un número válido")
    .min(0, "El límite de crédito no puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Límite de crédito por defecto",
      description: "Monto máximo inicial asignado a nuevos clientes con cuenta corriente.",
    }),
  permiteStockNegativo: z.boolean().register(formFieldRegistry, {
    control: "switch",
    label: "Permitir stock negativo",
    description: "Habilita registrar ventas aunque el stock disponible sea cero.",
  }),
});

export type ConfiguracionFormValues = z.infer<typeof configuracionSchema>;
