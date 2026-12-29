import { describe, expect, it } from "vitest";
import {
  crearMedioPagoSchema,
  movimientoFondoSchema,
} from "./cajas.schema";

describe("cajas.schema (RN-CAJ-06 / RN-CAJ-07 / RN-PRO-02)", () => {
  it("rechaza transferencia a la misma cuenta", () => {
    const res = movimientoFondoSchema.safeParse({
      tipo: "TRANSFERENCIA",
      cuentaFondoOrigenId: "1",
      cuentaFondoDestinoId: "1",
      cuentaContableContrapartidaId: "",
      monto: 1000,
      motivo: "Prueba",
    });
    expect(res.success).toBe(false);
  });

  it("exige contrapartida en GASTO", () => {
    const res = movimientoFondoSchema.safeParse({
      tipo: "GASTO",
      cuentaFondoOrigenId: "1",
      cuentaFondoDestinoId: "",
      cuentaContableContrapartidaId: "",
      monto: 500,
      motivo: "Limpieza",
    });
    expect(res.success).toBe(false);
  });

  it("acepta TRANSFERENCIA válida sin contrapartida", () => {
    const res = movimientoFondoSchema.safeParse({
      tipo: "TRANSFERENCIA",
      cuentaFondoOrigenId: "1",
      cuentaFondoDestinoId: "2",
      cuentaContableContrapartidaId: "",
      monto: 5000,
      motivo: "Pase a caja fuerte",
    });
    expect(res.success).toBe(true);
  });

  it("rechaza medio de pago con recargo y descuento simultáneos", () => {
    const res = crearMedioPagoSchema.safeParse({
      nombre: "Mixto inválido",
      formaPago: "TARJETA",
      cuentaFondoId: "",
      esCuentaCorriente: false,
      usaFondoCaja: false,
      recargoPorcentaje: 10,
      descuentoPorcentaje: 5,
    });
    expect(res.success).toBe(false);
  });
});
