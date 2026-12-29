const DEFAULT_LOCALE = "es-AR";
const DEFAULT_TIME_ZONE = "America/Argentina/Buenos_Aires";

const currencyFormatter = new Intl.NumberFormat(DEFAULT_LOCALE, {
  style: "currency",
  currency: "ARS",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

/**
 * Formatea un importe en formato `es-AR` (ej. `$ 1.234,50`).
 */
export const formatCurrency = (value: number | string): string => {
  const numericValue = typeof value === "string" ? Number(value) : value;
  if (!Number.isFinite(numericValue)) {
    return currencyFormatter.format(0);
  }
  return currencyFormatter.format(numericValue);
};

/**
 * Formatea un `OffsetDateTime` ISO-8601 usando la `zona_horaria` configurada.
 */
export const formatDateTime = (
  isoString: string,
  timeZone: string = DEFAULT_TIME_ZONE,
): string => {
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return isoString;
  }

  return new Intl.DateTimeFormat(DEFAULT_LOCALE, {
    dateStyle: "short",
    timeStyle: "short",
    timeZone,
  }).format(date);
};

/**
 * Formatea una fecha (`LocalDate` o `OffsetDateTime` ISO-8601) usando la `zona_horaria` configurada.
 */
export const formatDate = (
  isoString: string,
  timeZone: string = DEFAULT_TIME_ZONE,
): string => {
  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return isoString;
  }

  return new Intl.DateTimeFormat(DEFAULT_LOCALE, {
    dateStyle: "short",
    timeZone,
  }).format(date);
};
