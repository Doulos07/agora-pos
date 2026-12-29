import { act, renderHook } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { generateUuidV4, useIdempotencyKey } from "./useIdempotencyKey";

const UUID_V4_REGEX =
  /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

describe("useIdempotencyKey", () => {
  it("mantiene la misma clave entre re-renders y la rota al llamar rotateKey", () => {
    const { result, rerender } = renderHook(() => useIdempotencyKey());
    const firstKey = result.current.key;

    expect(firstKey).toMatch(UUID_V4_REGEX);

    rerender();
    expect(result.current.key).toBe(firstKey);

    let rotatedKey = "";
    act(() => {
      rotatedKey = result.current.rotateKey();
    });

    expect(rotatedKey).toMatch(UUID_V4_REGEX);
    expect(rotatedKey).not.toBe(firstKey);
    expect(result.current.key).toBe(rotatedKey);
  });

  it("usa fallback con getRandomValues cuando randomUUID no existe", () => {
    const originalRandomUUID = globalThis.crypto.randomUUID;
    vi.stubGlobal("crypto", {
      getRandomValues: globalThis.crypto.getRandomValues.bind(
        globalThis.crypto,
      ),
      randomUUID: undefined,
    });

    try {
      const uuid = generateUuidV4();
      expect(uuid).toMatch(UUID_V4_REGEX);
    } finally {
      vi.stubGlobal("crypto", {
        ...globalThis.crypto,
        randomUUID: originalRandomUUID,
      });
    }
  });
});
