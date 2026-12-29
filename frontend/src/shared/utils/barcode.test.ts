import { describe, expect, it } from "vitest";
import { validarCodigoBarrasEan } from "./barcode";

describe("validarCodigoBarrasEan", () => {
  it("acepta EAN-13, EAN-8, UPC-A y GTIN-14 válidos (con cero inicial)", () => {
    expect(validarCodigoBarrasEan("7790895000997")).toEqual({
      esEstandarValido: true,
      formato: "EAN-13",
      advertencia: null,
    });
    expect(validarCodigoBarrasEan("07790895000997")).toEqual({
      esEstandarValido: true,
      formato: "GTIN-14",
      advertencia: null,
    });
    expect(validarCodigoBarrasEan("17790895000994")).toEqual({
      esEstandarValido: true,
      formato: "GTIN-14",
      advertencia: null,
    });
    expect(validarCodigoBarrasEan("96385074")).toEqual({
      esEstandarValido: true,
      formato: "EAN-8",
      advertencia: null,
    });
    expect(validarCodigoBarrasEan("036000291452")).toEqual({
      esEstandarValido: true,
      formato: "UPC-A",
      advertencia: null,
    });
  });

  it("advierte cuando el dígito verificador EAN-13 o GTIN-14 no coincide", () => {
    const ean13 = validarCodigoBarrasEan("7790895000998");
    expect(ean13.esEstandarValido).toBe(false);
    expect(ean13.formato).toBe("EAN-13");
    expect(ean13.advertencia).toContain("EAN-13");
    expect(ean13.advertencia).toContain("esperado 7");

    const gtin14 = validarCodigoBarrasEan("07790895000998");
    expect(gtin14.esEstandarValido).toBe(false);
    expect(gtin14.formato).toBe("GTIN-14");
    expect(gtin14.advertencia).toContain("GTIN-14");
    expect(gtin14.advertencia).toContain("esperado 7");
  });

  it("advierte ante longitud inusual o código alfanumérico interno", () => {
    const corto = validarCodigoBarrasEan("12345");
    expect(corto.esEstandarValido).toBe(false);
    expect(corto.advertencia).toContain("5 dígitos");

    const interno = validarCodigoBarrasEan("INT-001");
    expect(interno.esEstandarValido).toBe(false);
    expect(interno.advertencia).toContain("no numéricos");
  });

  it("no advierte cuando el input está vacío", () => {
    expect(validarCodigoBarrasEan("   ")).toEqual({
      esEstandarValido: false,
      formato: null,
      advertencia: null,
    });
  });
});
