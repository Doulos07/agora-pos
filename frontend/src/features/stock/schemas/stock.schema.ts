import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";

export const mermaSchema = z.object({
  productoId: z
    .string()
    .min(1, "Seleccioná un producto")
    .register(formFieldRegistry, {
      control: "select",
      label: "Producto",
      placeholder: "Seleccionar producto...",
    }),
  cantidad: z
    .number({ error: "La cantidad es obligatoria" })
    .finite()
    .positive("La cantidad debe ser mayor a cero")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Cantidad",
    }),
  motivo: z
    .string()
    .trim()
    .min(1, "El motivo es obligatorio")
    .register(formFieldRegistry, {
      control: "textarea",
      label: "Motivo",
      placeholder: "Ej. Producto vencido / rotura en depósito",
      rows: 2,
    }),
});

export const ajusteStockSchema = z.object({
  productoId: z
    .string()
    .min(1, "Seleccioná un producto")
    .register(formFieldRegistry, {
      control: "select",
      label: "Producto",
      placeholder: "Seleccionar producto...",
    }),
  direccion: z.enum(["ENTRADA", "SALIDA"]).register(formFieldRegistry, {
    control: "select",
    label: "Dirección",
    options: [
      { label: "Entrada (sumar stock)", value: "ENTRADA" },
      { label: "Salida (restar stock)", value: "SALIDA" },
    ],
  }),
  cantidad: z
    .number({ error: "La cantidad es obligatoria" })
    .finite()
    .positive("La cantidad debe ser mayor a cero")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Cantidad",
    }),
  motivo: z
    .string()
    .trim()
    .min(1, "El motivo es obligatorio")
    .register(formFieldRegistry, {
      control: "textarea",
      label: "Motivo",
      placeholder: "Ej. Ajuste por inventario físico",
      rows: 2,
    }),
});

export type MermaFormValues = z.infer<typeof mermaSchema>;
export type AjusteStockFormValues = z.infer<typeof ajusteStockSchema>;
