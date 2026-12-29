import { describe, expect, it } from "vitest";
import { crearPromocionSchema } from "./catalogo.schema";

describe("crearPromocionSchema (RN-PRO-04 / RN-PRO-05)", () => {
  const base = {
    nombre: "Promo test",
    porcentajeDescuento: null,
    cantidadRequerida: null,
    cantidadPaga: null,
    precioPromocional: null,
    alcance: "PRODUCTOS" as const,
    categoriaId: "",
    rubroId: "",
    fechaInicio: "",
    fechaFin: "",
    productos: [{ productoId: 1, cantidadRequerida: 1 }],
  };

  it("rechaza LLEVA_PAGA cuando cantidadPaga >= cantidadRequerida", () => {
    const res = crearPromocionSchema.safeParse({
      ...base,
      tipo: "LLEVA_PAGA",
      cantidadRequerida: 2,
      cantidadPaga: 2,
    });
    expect(res.success).toBe(false);
  });

  it("acepta LLEVA_PAGA válido (3x2)", () => {
    const res = crearPromocionSchema.safeParse({
      ...base,
      tipo: "LLEVA_PAGA",
      cantidadRequerida: 3,
      cantidadPaga: 2,
    });
    expect(res.success).toBe(true);
  });

  it("rechaza COMBO con menos de 2 productos", () => {
    const res = crearPromocionSchema.safeParse({
      ...base,
      tipo: "COMBO",
      precioPromocional: 1500,
      productos: [{ productoId: 1, cantidadRequerida: 1 }],
    });
    expect(res.success).toBe(false);
  });

  it("acepta COMBO con 2 productos y precioPromocional positivo", () => {
    const res = crearPromocionSchema.safeParse({
      ...base,
      tipo: "COMBO",
      precioPromocional: 1500,
      productos: [
        { productoId: 1, cantidadRequerida: 1 },
        { productoId: 2, cantidadRequerida: 1 },
      ],
    });
    expect(res.success).toBe(true);
  });
});
