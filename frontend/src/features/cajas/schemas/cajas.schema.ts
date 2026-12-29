import { z } from "zod";
import { formFieldRegistry, type SelectOption } from "@/shared/schemas/formRegistry";

export const FORMAS_PAGO_OPTIONS: readonly SelectOption[] = [
  { label: "Efectivo", value: "EFECTIVO" },
  { label: "Transferencia", value: "TRANSFERENCIA" },
  { label: "Débito", value: "DEBITO" },
  { label: "Crédito", value: "CREDITO" },
  { label: "QR", value: "QR" },
  { label: "Cheque", value: "CHEQUE" },
];

export const TIPOS_MOVIMIENTO_FONDO: readonly SelectOption[] = [
  { label: "Transferencia entre fondos", value: "TRANSFERENCIA" },
  { label: "Aporte de socio", value: "APORTE" },
  { label: "Ingreso extra", value: "INGRESO" },
  { label: "Retiro de socio", value: "RETIRO" },
  { label: "Gasto menor", value: "GASTO" },
];

export const cajaSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre de la caja es obligatorio")
    .max(100, "Máximo 100 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre de la caja",
      placeholder: "Ej. Caja 1",
    }),
  ubicacion: z
    .string()
    .trim()
    .max(255, "Máximo 255 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Ubicación",
      placeholder: "Ej. Línea de cajas - Entrada",
    }),
  cuentaFondoId: z
    .string()
    .min(1, "La cuenta de fondo es obligatoria")
    .register(formFieldRegistry, {
      control: "select",
      label: "Cuenta de fondo",
      placeholder: "Seleccionar cuenta de fondo...",
    }),
});

export const crearMedioPagoSchema = z
  .object({
    nombre: z.string().trim().min(1, "El nombre es obligatorio").max(255),
    formaPago: z.string(),
    cuentaFondoId: z.string(),
    esCuentaCorriente: z.boolean(),
    usaFondoCaja: z.boolean(),
    recargoPorcentaje: z.number().finite().min(0, "No puede ser negativo"),
    descuentoPorcentaje: z
      .number()
      .finite()
      .min(0, "No puede ser negativo")
      .max(99.99, "Debe ser menor al 100%"),
  })
  .superRefine((data, ctx) => {
    if (data.recargoPorcentaje > 0 && data.descuentoPorcentaje > 0) {
      ctx.addIssue({
        code: "custom",
        path: ["descuentoPorcentaje"],
        message: "No se puede aplicar recargo y descuento al mismo tiempo (RN-PRO-02)",
      });
    }
  });

export const editarMedioPagoSchema = z
  .object({
    nombre: z
      .string()
      .trim()
      .min(1, "El nombre es obligatorio")
      .max(255)
      .register(formFieldRegistry, {
        control: "input",
        label: "Nombre",
      }),
    recargoPorcentaje: z
      .number({ error: "Ingresá un número válido" })
      .finite()
      .min(0, "No puede ser negativo")
      .register(formFieldRegistry, {
        control: "input",
        inputType: "number",
        label: "Recargo (%)",
      }),
    descuentoPorcentaje: z
      .number({ error: "Ingresá un número válido" })
      .finite()
      .min(0, "No puede ser negativo")
      .max(99.99, "Debe ser menor al 100%")
      .register(formFieldRegistry, {
        control: "input",
        inputType: "number",
        label: "Descuento (%)",
      }),
  })
  .refine(
    (data) => !(data.recargoPorcentaje > 0 && data.descuentoPorcentaje > 0),
    {
      message: "No se puede aplicar recargo y descuento al mismo tiempo (RN-PRO-02)",
      path: ["descuentoPorcentaje"],
    },
  );

export const abrirSesionSchema = z.object({
  cajaId: z.string().min(1, "La caja es obligatoria"),
  montoInicial: z
    .number({ error: "El monto inicial es obligatorio" })
    .finite()
    .min(0, "El monto inicial no puede ser negativo"),
});

export const cerrarSesionSchema = z.object({
  efectivoDeclarado: z
    .string()
    .trim()
    .min(1, "Ingresá el efectivo contado en caja (podés escribir 0 si quedó vacía)")
    .refine(
      (val) => {
        const num = Number(val);
        return Number.isFinite(num) && num >= 0;
      },
      "El efectivo declarado no puede ser negativo",
    )
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Efectivo declarado en caja",
      placeholder: "Contá billetes y monedas (0 si quedó vacía)",
      description:
        "Ingresá el conteo físico real de billetes y monedas (arqueo ciego).",
    }),
});

export const movimientoFondoSchema = z
  .object({
    tipo: z.enum(["TRANSFERENCIA", "APORTE", "INGRESO", "RETIRO", "GASTO"]),
    cuentaFondoOrigenId: z.string(),
    cuentaFondoDestinoId: z.string(),
    cuentaContableContrapartidaId: z.string(),
    monto: z
      .number({ error: "El monto es obligatorio" })
      .finite()
      .positive("El monto debe ser mayor a cero"),
    motivo: z.string().trim().min(1, "El motivo es obligatorio"),
  })
  .superRefine((data, ctx) => {
    const reqOrigen =
      data.tipo === "TRANSFERENCIA" ||
      data.tipo === "RETIRO" ||
      data.tipo === "GASTO";
    const reqDestino =
      data.tipo === "TRANSFERENCIA" ||
      data.tipo === "APORTE" ||
      data.tipo === "INGRESO";
    const reqContrapartida = data.tipo !== "TRANSFERENCIA";

    if (reqOrigen && !data.cuentaFondoOrigenId) {
      ctx.addIssue({
        code: "custom",
        path: ["cuentaFondoOrigenId"],
        message: "La cuenta de origen es obligatoria para este movimiento",
      });
    }
    if (reqDestino && !data.cuentaFondoDestinoId) {
      ctx.addIssue({
        code: "custom",
        path: ["cuentaFondoDestinoId"],
        message: "La cuenta de destino es obligatoria para este movimiento",
      });
    }
    if (
      reqOrigen &&
      reqDestino &&
      data.cuentaFondoOrigenId &&
      data.cuentaFondoOrigenId === data.cuentaFondoDestinoId
    ) {
      ctx.addIssue({
        code: "custom",
        path: ["cuentaFondoDestinoId"],
        message: "La cuenta de origen y destino deben ser distintas",
      });
    }
    if (reqContrapartida && !data.cuentaContableContrapartidaId) {
      ctx.addIssue({
        code: "custom",
        path: ["cuentaContableContrapartidaId"],
        message: "La cuenta contable de contrapartida es obligatoria",
      });
    }
  });

export type CajaFormValues = z.infer<typeof cajaSchema>;
export type CrearMedioPagoFormValues = z.infer<typeof crearMedioPagoSchema>;
export type EditarMedioPagoFormValues = z.infer<typeof editarMedioPagoSchema>;
export type AbrirSesionFormValues = z.infer<typeof abrirSesionSchema>;
export type CerrarSesionFormValues = z.infer<typeof cerrarSesionSchema>;
export type MovimientoFondoFormValues = z.infer<typeof movimientoFondoSchema>;
