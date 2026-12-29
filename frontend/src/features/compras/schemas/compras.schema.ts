import { z } from "zod";

export const crearCompraSchema = z.object({
  proveedorId: z.string().min(1, "Seleccioná un proveedor"),
  nroComprobante: z.string().trim().max(100),
  items: z
    .array(
      z.object({
        productoId: z.number().int().positive("Seleccioná un producto"),
        cantidadBultos: z.number().finite().positive("Debe ser mayor a cero"),
        unidadesPorBulto: z
          .number()
          .int("Debe ser entero")
          .positive("Debe ser mayor a cero"),
        costoUnitario: z.number().finite().min(0, "No puede ser negativo"),
      }),
    )
    .min(1, "La compra debe tener al menos un ítem"),
});

export const registrarCompraPagoSchema = z.object({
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
});

export const anularCompraSchema = z.object({
  motivo: z.string().trim().min(1, "El motivo de anulación es obligatorio"),
});

export type CrearCompraFormValues = z.infer<typeof crearCompraSchema>;
export type RegistrarCompraPagoFormValues = z.infer<
  typeof registrarCompraPagoSchema
>;
export type AnularCompraFormValues = z.infer<typeof anularCompraSchema>;
