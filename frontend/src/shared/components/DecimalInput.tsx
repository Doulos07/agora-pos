import { useState, type ComponentProps } from "react";
import { Input } from "@/shared/components/ui/input";

interface DecimalInputProps
  extends Omit<
    ComponentProps<typeof Input>,
    "type" | "value" | "onChange" | "inputMode"
  > {
  value: number | string;
  onValueChange: (numeric: number | null, normalized: string) => void;
  allowNegative?: boolean;
  maxDecimals?: number;
}

const normalizeDecimal = (raw: string): string => raw.replace(",", ".");

const parseDecimal = (raw: string): number | null => {
  const normalized = normalizeDecimal(raw.trim());
  if (!normalized || normalized === "-" || normalized === ".") return null;
  const num = Number(normalized);
  return Number.isFinite(num) ? num : null;
};

const isAllowedDraft = (
  raw: string,
  allowNegative: boolean,
  maxDecimals?: number,
): boolean => {
  const pattern = allowNegative ? /^-?\d*[.,]?\d*$/ : /^\d*[.,]?\d*$/;
  if (!pattern.test(raw)) return false;
  if (maxDecimals !== undefined) {
    const normalized = normalizeDecimal(raw);
    const dotIndex = normalized.indexOf(".");
    if (maxDecimals === 0 && dotIndex >= 0) {
      return false;
    }
    if (dotIndex >= 0 && normalized.length - dotIndex - 1 > maxDecimals) {
      return false;
    }
  }
  return true;
};

const formatExternalValue = (value: number | string): string => {
  if (typeof value === "number") {
    return Number.isFinite(value) ? String(value) : "";
  }
  return value;
};

/**
 * Input decimal sin flechas nativas que acepta tanto `.` (teclado numérico)
 * como `,` en cualquier idioma del navegador (Firefox/Chrome `es-AR`).
 */
export const DecimalInput = ({
  value,
  onValueChange,
  allowNegative = false,
  maxDecimals,
  onBlur,
  ...props
}: DecimalInputProps) => {
  const externalText = formatExternalValue(value);
  const [draft, setDraft] = useState(externalText);
  const [lastExternal, setLastExternal] = useState(externalText);

  // Sincroniza el borrador local solo cuando el valor externo cambia de verdad
  // (ej. botón de billete rápido o reset), sin borrar un "." o "," mientras se tipea.
  if (externalText !== lastExternal) {
    setLastExternal(externalText);
    const draftNum = parseDecimal(draft);
    const externalNum = parseDecimal(externalText);
    const sameNumber =
      (draftNum !== null && externalNum !== null && draftNum === externalNum) ||
      (draft.trim() === "" && (externalNum === 0 || externalNum === null));
    if (!sameNumber) {
      setDraft(externalText);
    }
  }

  return (
    <Input
      type="text"
      inputMode="decimal"
      value={draft}
      onChange={(event) => {
        const next = event.target.value;
        if (!isAllowedDraft(next, allowNegative, maxDecimals)) return;
        setDraft(next);
        onValueChange(parseDecimal(next), normalizeDecimal(next));
      }}
      onBlur={(event) => {
        const trimmed = draft.trim();
        if (trimmed.endsWith(".") || trimmed.endsWith(",")) {
          const cleaned = trimmed.slice(0, -1);
          setDraft(cleaned);
          onValueChange(parseDecimal(cleaned), normalizeDecimal(cleaned));
        }
        onBlur?.(event);
      }}
      {...props}
    />
  );
};
