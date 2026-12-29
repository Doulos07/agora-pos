import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";

export const clienteSchema = z.object({
  dni: z
    .string()
    .trim()
    .min(1, "El DNI es obligatorio")
    .max(20, "Máximo 20 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "DNI",
      placeholder: "Ej. 30123456",
    }),
  nombreCompleto: z
    .string()
    .trim()
    .min(1, "El nombre completo es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre completo",
    }),
  telefono: z
    .string()
    .trim()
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
  limiteCredito: z
    .number({ error: "Ingresá un límite válido" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Límite de crédito",
      description: "Dejar 0 para usar sin fiado.",
    }),
});

export const cobroClienteSchema = z.object({
  clienteId: z.string().min(1, "Seleccioná un cliente"),
  cuentaFondoId: z.string().min(1, "Seleccioná una cuenta de fondo"),
  formaPago: z.enum([
    "EFECTIVO",
    "TRANSFERENCIA",
    "DEBITO",
    "CREDITO",
    "QR",
    "CHEQUE",
  ]),
  monto: z
    .number({ error: "El monto es obligatorio" })
    .finite()
    .positive("El monto debe ser mayor a cero"),
  comprobantePago: z.string().trim().max(200),
  observacion: z.string().trim(),
});

export type ClienteFormValues = z.infer<typeof clienteSchema>;
export type CobroClienteFormValues = z.infer<typeof cobroClienteSchema>;
