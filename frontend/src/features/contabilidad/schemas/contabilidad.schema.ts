import { z } from "zod";
import { formFieldRegistry, type SelectOption } from "@/shared/schemas/formRegistry";

export const TIPOS_CUENTA_CONTABLE: readonly SelectOption[] = [
  { label: "Activo", value: "ACTIVO" },
  { label: "Pasivo", value: "PASIVO" },
  { label: "Patrimonio Neto", value: "PATRIMONIO_NETO" },
  { label: "Ingreso", value: "INGRESO" },
  { label: "Egreso", value: "EGRESO" },
];

export const TIPOS_CUENTA_FONDO: readonly SelectOption[] = [
  { label: "Efectivo", value: "EFECTIVO" },
  { label: "Banco", value: "BANCO" },
  { label: "Billetera virtual", value: "BILLETERA_VIRTUAL" },
];

export const cuentaContableSchema = z.object({
  codigo: z
    .string()
    .trim()
    .min(1, "El código es obligatorio")
    .max(50, "El código no puede superar los 50 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Código",
      placeholder: "Ej. 1.1.01",
    }),
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre es obligatorio")
    .max(255, "El nombre no puede superar los 255 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre",
      placeholder: "Ej. Caja Central",
    }),
  tipo: z
    .enum(["ACTIVO", "PASIVO", "PATRIMONIO_NETO", "INGRESO", "EGRESO"])
    .register(formFieldRegistry, {
      control: "select",
      label: "Tipo",
      options: TIPOS_CUENTA_CONTABLE,
    }),
  padreId: z.string().register(formFieldRegistry, {
    control: "select",
    label: "Cuenta padre",
    placeholder: "Ninguna (cuenta raíz)",
  }),
  imputable: z.boolean().register(formFieldRegistry, {
    control: "switch",
    label: "Cuenta imputable",
    description:
      "Solo las cuentas imputables reciben líneas de asiento; las no imputables agrupan subcuentas.",
  }),
});

export const crearCuentaFondoSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre es obligatorio")
    .max(255, "El nombre no puede superar los 255 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre del fondo",
      placeholder: "Ej. Caja Fuerte Principal",
    }),
  tipo: z
    .enum(["EFECTIVO", "BANCO", "BILLETERA_VIRTUAL"])
    .register(formFieldRegistry, {
      control: "select",
      label: "Tipo de fondo",
      options: TIPOS_CUENTA_FONDO,
    }),
  cuentaContableId: z
    .string()
    .min(1, "Seleccioná una cuenta contable")
    .register(formFieldRegistry, {
      control: "select",
      label: "Cuenta contable (ACTIVO imputable)",
      placeholder: "Seleccionar cuenta...",
    }),
});

export const editarCuentaFondoSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre es obligatorio")
    .max(255, "El nombre no puede superar los 255 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre del fondo",
    }),
});

const lineaAsientoSchema = z
  .object({
    cuentaContableId: z.number().int().positive("Seleccioná una cuenta"),
    debe: z.number().finite().min(0, "Debe no puede ser negativo"),
    haber: z.number().finite().min(0, "Haber no puede ser negativo"),
  })
  .refine((linea) => (linea.debe > 0) !== (linea.haber > 0), {
    message: "Cada línea debe tener importe en Debe o en Haber (no ambos ni cero)",
    path: ["debe"],
  });

export const crearAsientoSchema = z
  .object({
    descripcion: z
      .string()
      .trim()
      .min(1, "La descripción del asiento es obligatoria"),
    lineas: z
      .array(lineaAsientoSchema)
      .min(2, "El asiento debe tener al menos dos líneas"),
  })
  .refine(
    (data) => {
      const totalDebe = Math.round(
        data.lineas.reduce((sum, l) => sum + l.debe, 0) * 100,
      );
      const totalHaber = Math.round(
        data.lineas.reduce((sum, l) => sum + l.haber, 0) * 100,
      );
      return totalDebe > 0 && totalDebe === totalHaber;
    },
    {
      message: "La suma del Debe debe igualar la suma del Haber",
      path: ["lineas"],
    },
  );

export type CuentaContableFormValues = z.infer<typeof cuentaContableSchema>;
export type CrearCuentaFondoFormValues = z.infer<typeof crearCuentaFondoSchema>;
export type EditarCuentaFondoFormValues = z.infer<
  typeof editarCuentaFondoSchema
>;
export type CrearAsientoFormValues = z.infer<typeof crearAsientoSchema>;
