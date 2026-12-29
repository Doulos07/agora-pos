import { useEffect, useRef } from "react";

interface UseBarcodeScannerOptions {
  enabled?: boolean;
  onScan: (code: string) => void;
  maxIntervalMs?: number;
  minLength?: number;
}

/**
 * Escucha lecturas de escáner de código de barras USB (modo teclado).
 * Siempre entrega el código como `string` para preservar ceros iniciales.
 */
export const useBarcodeScanner = ({
  enabled = true,
  onScan,
  maxIntervalMs = 80,
  minLength = 3,
}: UseBarcodeScannerOptions): void => {
  const onScanRef = useRef(onScan);

  useEffect(() => {
    onScanRef.current = onScan;
  }, [onScan]);

  useEffect(() => {
    if (!enabled) return;

    let buffer = "";
    let lastTimestamp = 0;

    const handleKeyDown = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null;
      if (
        target &&
        (target.tagName === "INPUT" ||
          target.tagName === "TEXTAREA" ||
          target.tagName === "SELECT" ||
          target.isContentEditable)
      ) {
        return;
      }

      const now = Date.now();
      if (now - lastTimestamp > maxIntervalMs) {
        buffer = "";
      }
      lastTimestamp = now;

      if (event.key === "Enter") {
        const scanned = buffer.trim();
        buffer = "";
        if (scanned.length >= minLength) {
          event.preventDefault();
          onScanRef.current(scanned);
        }
        return;
      }

      if (event.key.length === 1 && !event.ctrlKey && !event.altKey && !event.metaKey) {
        buffer += event.key;
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => {
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [enabled, maxIntervalMs, minLength]);
};
