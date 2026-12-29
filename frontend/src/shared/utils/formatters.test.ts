import { describe, expect, it } from "vitest";
import { formatCurrency, formatDateTime } from "./formatters";

describe("formatters", () => {
  it("formatea importes en es-AR", () => {
    const formatted = formatCurrency(1234.5);
    expect(formatted).toContain("1.234,50");
    expect(formatted).toContain("$");
  });

  it("devuelve $ 0,00 para valores no numéricos", () => {
    expect(formatCurrency("invalido")).toContain("0,00");
  });

  it("convierte OffsetDateTime UTC a la zona horaria indicada", () => {
    const formatted = formatDateTime(
      "2026-12-29T15:30:00Z",
      "America/Argentina/Buenos_Aires",
    );
    expect(formatted).toContain("12:30");
    expect(formatted).toContain("29/12");
  });
});
