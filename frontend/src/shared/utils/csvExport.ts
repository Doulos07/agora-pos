export interface CsvColumn<T> {
  header: string;
  value: (row: T) => string | number | boolean | null | undefined;
}

const FORMULA_PREFIX = /^[=+\-@\t\r]/;

const sanitizeCsvCell = (
  raw: string | number | boolean | null | undefined,
): string => {
  if (raw === null || raw === undefined) return "";
  let text = String(raw);
  if (FORMULA_PREFIX.test(text)) {
    text = `'${text}`;
  }
  const escaped = text.replace(/"/g, '""');
  return /[;"\n\r]/.test(escaped) ? `"${escaped}"` : escaped;
};

/**
 * Genera y descarga un archivo CSV compatible con Excel (UTF-8 con BOM y `;`).
 */
export const exportToCsv = <T>(
  filename: string,
  columns: readonly CsvColumn<T>[],
  rows: readonly T[],
): void => {
  const headerLine = columns.map((c) => sanitizeCsvCell(c.header)).join(";");
  const dataLines = rows.map((row) =>
    columns.map((c) => sanitizeCsvCell(c.value(row))).join(";"),
  );
  const content = `\uFEFF${[headerLine, ...dataLines].join("\r\n")}`;
  const blob = new Blob([content], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = filename.endsWith(".csv") ? filename : `${filename}.csv`;
  anchor.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
};
