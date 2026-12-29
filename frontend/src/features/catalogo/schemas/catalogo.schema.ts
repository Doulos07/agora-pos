import { z } from "zod";
import { formFieldRegistry, type SelectOption } from "@/shared/schemas/formRegistry";
import { createCodigoBarrasSchema } from "@/shared/schemas/primitives";

export const UNIDADES_MEDIDA: readonly SelectOption[] = [
  { label: "Unidad", value: "UNIDAD" },
  { label: "Kilogramo (KG)", value: "KG" },
  { label: "Litro", value: "LITRO" },
];

export const TIPOS_PROMOCION: readonly SelectOption[] = [
  { label: "Porcentaje de descuento", value: "PORCENTAJE" },
  { label: "Lleva X paga Y", value: "LLEVA_PAGA" },
  { label: "Precio por cantidad", value: "PRECIO_CANTIDAD" },
  { label: "Combo", value: "COMBO" },
];

export const nombreSimpleSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre",
      placeholder: "Ej. Bebidas",
    }),
});

export const crearProductoSchema = z.object({
  nombre: z
    .string()
    .trim()
    .min(1, "El nombre del producto es obligatorio")
    .register(formFieldRegistry, {
      control: "input",
      label: "Nombre",
      placeholder: "Ej. Yerba Mate 1kg",
    }),
  sku: z
    .string()
    .trim()
    .max(100, "El SKU no puede superar los 100 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "SKU",
      placeholder: "Opcional",
    }),
  categoriaId: z
    .string()
    .min(1, "La categoría es obligatoria")
    .register(formFieldRegistry, {
      control: "select",
      label: "Categoría",
      placeholder: "Seleccionar categoría...",
    }),
  rubroId: z
    .string()
    .min(1, "El rubro es obligatorio")
    .register(formFieldRegistry, {
      control: "select",
      label: "Rubro",
      placeholder: "Seleccionar rubro...",
    }),
  plu: z
    .string()
    .trim()
    .refine(
      (val) => val === "" || (/^\d+$/.test(val) && Number(val) > 0),
      "El PLU debe ser un entero positivo",
    )
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "PLU",
      placeholder: "Opcional (entero positivo)",
    }),
  unidadMedida: z
    .enum(["UNIDAD", "KG", "LITRO"])
    .register(formFieldRegistry, {
      control: "select",
      label: "Unidad de medida",
      options: UNIDADES_MEDIDA,
    }),
  precioCompra: z
    .number({ error: "El precio de compra es obligatorio" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Precio de compra",
    }),
  precioVenta: z
    .number({ error: "El precio de venta es obligatorio" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Precio de venta",
    }),
  stockMinimo: z
    .number({ error: "El stock mínimo es obligatorio" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Stock mínimo",
    }),
  imagenUrl: z
    .string()
    .trim()
    .max(500, "Máximo 500 caracteres")
    .refine(
      (val) => val === "" || /^(https?:\/\/|\/[^/]).*$/.test(val),
      "La URL debe comenzar con http://, https:// o /",
    )
    .register(formFieldRegistry, {
      control: "input",
      label: "URL de imagen (opcional)",
      placeholder: "https://... o /imagenes/producto.jpg",
    }),
  controlaStock: z.boolean().register(formFieldRegistry, {
    control: "switch",
    label: "Controla stock",
  }),
});

export const editarProductoSchema = crearProductoSchema.omit({
  precioCompra: true,
  precioVenta: true,
});

export const cambiarPreciosSchema = z.object({
  precioCompra: z
    .number({ error: "El precio de compra es obligatorio" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Nuevo precio de compra",
    }),
  precioVenta: z
    .number({ error: "El precio de venta es obligatorio" })
    .finite()
    .min(0, "No puede ser negativo")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Nuevo precio de venta",
    }),
});

export const productoCodigoSchema = z.object({
  codigo: createCodigoBarrasSchema()
    .max(50, "Máximo 50 caracteres")
    .register(formFieldRegistry, {
      control: "input",
      label: "Código de barras",
      placeholder: "Ej. 07791234567890",
    }),
  unidadesPorBulto: z
    .number({ error: "Indicá las unidades por bulto" })
    .int("Debe ser entero")
    .positive("Debe ser mayor a cero")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Unidades por bulto",
    }),
  precioEspecial: z
    .string()
    .trim()
    .refine(
      (val) => val === "" || (Number.isFinite(Number(val)) && Number(val) > 0),
      "El precio especial debe ser mayor a cero",
    )
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Precio especial de presentación (opcional)",
      placeholder: "Dejar vacío para precio estándar × bulto",
    }),
});

export const crearPromocionSchema = z
  .object({
    nombre: z.string().trim().min(1, "El nombre es obligatorio").max(255),
    tipo: z.enum(["PORCENTAJE", "LLEVA_PAGA", "PRECIO_CANTIDAD", "COMBO"]),
    porcentajeDescuento: z.number().finite().min(0).max(100).nullable(),
    cantidadRequerida: z.number().int().positive().nullable(),
    cantidadPaga: z.number().int().positive().nullable(),
    precioPromocional: z.number().finite().positive().nullable(),
    alcance: z.enum(["PRODUCTOS", "CATEGORIA", "RUBRO"]),
    categoriaId: z.string(),
    rubroId: z.string(),
    fechaInicio: z.string(),
    fechaFin: z.string(),
    productos: z.array(
      z.object({
        productoId: z.number().int().positive("Seleccioná un producto"),
        cantidadRequerida: z.number().positive("Debe ser mayor a cero"),
      }),
    ),
  })
  .superRefine((data, ctx) => {
    if (data.tipo === "PORCENTAJE") {
      if (!data.porcentajeDescuento || data.porcentajeDescuento <= 0 || data.porcentajeDescuento > 100) {
        ctx.addIssue({
          code: "custom",
          path: ["porcentajeDescuento"],
          message: "Ingresá un porcentaje entre 0,01 y 100",
        });
      }
    }
    if (data.tipo === "LLEVA_PAGA") {
      if (!data.cantidadRequerida || !data.cantidadPaga || data.cantidadPaga >= data.cantidadRequerida) {
        ctx.addIssue({
          code: "custom",
          path: ["cantidadPaga"],
          message: "La cantidad paga debe ser menor que la requerida (ej. lleva 3 paga 2)",
        });
      }
    }
    if (data.tipo === "PRECIO_CANTIDAD") {
      if (!data.cantidadRequerida || data.cantidadRequerida <= 1) {
        ctx.addIssue({
          code: "custom",
          path: ["cantidadRequerida"],
          message: "La cantidad requerida debe ser mayor a 1",
        });
      }
      if (!data.precioPromocional || data.precioPromocional <= 0) {
        ctx.addIssue({
          code: "custom",
          path: ["precioPromocional"],
          message: "Ingresá un precio promocional mayor a 0",
        });
      }
    }
    if (data.tipo === "COMBO") {
      if (!data.precioPromocional || data.precioPromocional <= 0) {
        ctx.addIssue({
          code: "custom",
          path: ["precioPromocional"],
          message: "Ingresá un precio promocional mayor a 0",
        });
      }
      if (data.productos.length < 2) {
        ctx.addIssue({
          code: "custom",
          path: ["productos"],
          message: "Un COMBO requiere al menos 2 productos",
        });
      }
    }
    if (data.tipo !== "COMBO" && data.alcance === "CATEGORIA" && !data.categoriaId) {
      ctx.addIssue({
        code: "custom",
        path: ["categoriaId"],
        message: "Seleccioná una categoría",
      });
    }
    if (data.tipo !== "COMBO" && data.alcance === "RUBRO" && !data.rubroId) {
      ctx.addIssue({
        code: "custom",
        path: ["rubroId"],
        message: "Seleccioná un rubro",
      });
    }
    if ((data.tipo === "COMBO" || data.alcance === "PRODUCTOS") && data.productos.length === 0) {
      ctx.addIssue({
        code: "custom",
        path: ["productos"],
        message: "Agregá al menos un producto",
      });
    }
  });

export type NombreSimpleFormValues = z.infer<typeof nombreSimpleSchema>;
export type CrearProductoFormValues = z.infer<typeof crearProductoSchema>;
export type EditarProductoFormValues = z.infer<typeof editarProductoSchema>;
export type CambiarPreciosFormValues = z.infer<typeof cambiarPreciosSchema>;
export type ProductoCodigoFormValues = z.infer<typeof productoCodigoSchema>;
export type CrearPromocionFormValues = z.infer<typeof crearPromocionSchema>;
