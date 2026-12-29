export type FormatoCodigoGtin = "EAN-8" | "UPC-A" | "EAN-13" | "GTIN-14";

export interface BarcodeValidationResult {
  /** True si coincide con un estándar GS1 (EAN-8, UPC-A, EAN-13 o GTIN-14) con dígito verificador válido. */
  esEstandarValido: boolean;
  formato: FormatoCodigoGtin | null;
  /** Mensaje de advertencia no bloqueante cuando no corresponde a un código GS1 válido. */
  advertencia: string | null;
}

const FORMATOS_POR_LONGITUD: Readonly<Record<number, FormatoCodigoGtin>> = {
  8: "EAN-8",
  12: "UPC-A",
  13: "EAN-13",
  14: "GTIN-14",
};

/**
 * Calcula el dígito verificador GS1 (módulo 10) para la cadena de dígitos sin el último dígito.
 */
const calcularDigitoVerificadorGs1 = (cuerpo: string): number => {
  let suma = 0;
  for (let i = 0; i < cuerpo.length; i += 1) {
    const ch = cuerpo.charCodeAt(cuerpo.length - 1 - i) - 48;
    const peso = i % 2 === 0 ? 3 : 1;
    suma += ch * peso;
  }
  return (10 - (suma % 10)) % 10;
};

/**
 * Valida si un código de barras cumple el formato y dígito verificador GS1
 * (EAN-8, UPC-A, EAN-13 o GTIN-14 / ITF-14).
 *
 * Nunca debe bloquear el alta ni la venta: sirve solo para mostrar una advertencia
 * ante errores de tipeo/escaneo, preservando códigos internos o de balanza.
 */
export const validarCodigoBarrasEan = (
  rawCodigo: string,
): BarcodeValidationResult => {
  const codigo = rawCodigo.trim();
  if (!codigo) {
    return { esEstandarValido: false, formato: null, advertencia: null };
  }

  if (!/^\d+$/.test(codigo)) {
    return {
      esEstandarValido: false,
      formato: null,
      advertencia:
        "No parece un código EAN/UPC/GTIN estándar (contiene caracteres no numéricos).",
    };
  }

  const formato = FORMATOS_POR_LONGITUD[codigo.length];
  if (!formato) {
    return {
      esEstandarValido: false,
      formato: null,
      advertencia: `Longitud inusual (${codigo.length} dígitos): un código estándar tiene 8, 12, 13 o 14 dígitos.`,
    };
  }

  const cuerpo = codigo.slice(0, -1);
  const digitoRecibido = Number(codigo.slice(-1));
  const digitoEsperado = calcularDigitoVerificadorGs1(cuerpo);

  if (digitoRecibido !== digitoEsperado) {
    return {
      esEstandarValido: false,
      formato,
      advertencia: `El dígito verificador no coincide con un ${formato} real (esperado ${digitoEsperado}, recibido ${digitoRecibido}).`,
    };
  }

  return { esEstandarValido: true, formato, advertencia: null };
};
