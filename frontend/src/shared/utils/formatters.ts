const DEFAULT_LOCALE = "es-AR";
const DEFAULT_TIME_ZONE = "America/Argentina/Buenos_Aires";

const currencyFormatter = new Intl.NumberFormat(DEFAULT_LOCALE, {
  style: "currency",
  currency: "ARS",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const compactCurrencyFormatter = new Intl.NumberFormat(DEFAULT_LOCALE, {
  style: "currency",
  currency: "ARS",
  notation: "compact",
  maximumFractionDigits: 1,
});

const percentFormatter = new Intl.NumberFormat(DEFAULT_LOCALE, {
  style: "percent",
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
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
 * Formatea un importe compacto para ejes de gráficos (ej. `$ 12,5 mil`).
 */
export const formatCompactCurrency = (value: number): string => {
  if (!Number.isFinite(value)) {
    return compactCurrencyFormatter.format(0);
  }
  return compactCurrencyFormatter.format(value);
};

/**
 * Formatea una proporción (0–1) como porcentaje `es-AR` (ej. `35,2 %`).
 */
export const formatPercent = (ratio: number): string => {
  if (!Number.isFinite(ratio)) {
    return percentFormatter.format(0);
  }
  return percentFormatter.format(ratio);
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
  // Evita que un LocalDate "YYYY-MM-DD" se parsee como medianoche UTC y retroceda un día en UTC-3
  if (/^\d{4}-\d{2}-\d{2}$/.test(isoString)) {
    const [y, m, d] = isoString.split("-").map(Number);
    const localDate = new Date(Date.UTC(y ?? 1970, (m ?? 1) - 1, d ?? 1, 12));
    return new Intl.DateTimeFormat(DEFAULT_LOCALE, {
      dateStyle: "short",
      timeZone,
    }).format(localDate);
  }

  const date = new Date(isoString);
  if (Number.isNaN(date.getTime())) {
    return isoString;
  }

  return new Intl.DateTimeFormat(DEFAULT_LOCALE, {
    dateStyle: "short",
    timeZone,
  }).format(date);
};
