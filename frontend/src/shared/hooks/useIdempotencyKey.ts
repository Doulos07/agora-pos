import { useCallback, useEffect, useRef, useState } from "react";

/**
 * Genera un UUID v4 usando `crypto.randomUUID()` cuando está disponible y cae
 * a `crypto.getRandomValues()` como fallback (ej. en LAN sobre HTTP sin HTTPS).
 */
export const generateUuidV4 = (): string => {
  if (
    typeof globalThis.crypto !== "undefined" &&
    typeof globalThis.crypto.randomUUID === "function"
  ) {
    return globalThis.crypto.randomUUID();
  }

  const bytes = new Uint8Array(16);
  globalThis.crypto.getRandomValues(bytes);

  // Versión 4 (RFC 4122) y variante 10xx
  bytes[6] = ((bytes[6] ?? 0) & 0x0f) | 0x40;
  bytes[8] = ((bytes[8] ?? 0) & 0x3f) | 0x80;

  const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0"));

  return [
    hex.slice(0, 4).join(""),
    hex.slice(4, 6).join(""),
    hex.slice(6, 8).join(""),
    hex.slice(8, 10).join(""),
    hex.slice(10, 16).join(""),
  ].join("-");
};

/**
 * Mantiene una clave de idempotencia estable durante reintentos o doble clic.
 * Llamar a `rotateKey()` únicamente tras un `201 Created` o al modificar el payload.
 */
export const useIdempotencyKey = () => {
  const [key, setKey] = useState<string>(() => generateUuidV4());

  const rotateKey = useCallback((): string => {
    const nextKey = generateUuidV4();
    setKey(nextKey);
    return nextKey;
  }, []);

  return { key, rotateKey };
};

/**
 * Rota la `idempotencyKey` únicamente cuando cambian los valores del formulario
 * (omite el montaje inicial), usando `useWatch` en lugar de `form.watch()`
 * para mantener compatibilidad con React Compiler.
 */
export const useRotateKeyOnValuesChange = (
  values: unknown,
  rotateKey: () => string,
): void => {
  const snapshot = JSON.stringify(values);
  const prevSnapshotRef = useRef<string | null>(null);

  useEffect(() => {
    if (prevSnapshotRef.current === null) {
      prevSnapshotRef.current = snapshot;
      return;
    }
    if (prevSnapshotRef.current !== snapshot) {
      prevSnapshotRef.current = snapshot;
      rotateKey();
    }
  }, [snapshot, rotateKey]);
};
