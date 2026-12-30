import { describe, expect, it, vi } from "vitest";
import { exportToCsv } from "./csvExport";

describe("exportToCsv", () => {
  it("neutraliza fórmulas peligrosas y usa BOM UTF-8 con separador ;", async () => {
    let capturedBlob: Blob | null = null;
    const origCreate = URL.createObjectURL;
    const origRevoke = URL.revokeObjectURL;
    URL.createObjectURL = vi.fn((blob: Blob | MediaSource) => {
      capturedBlob = blob as Blob;
      return "blob:mock";
    });
    URL.revokeObjectURL = vi.fn();
    const clickSpy = vi
      .spyOn(HTMLAnchorElement.prototype, "click")
      .mockImplementation(() => {});

    exportToCsv(
      "test.csv",
      [
        { header: "Nombre", value: (r) => r.nombre },
        { header: "Total", value: (r) => r.total },
      ],
      [{ nombre: "=CMD|' /C calc'!A0", total: 1234.5 }],
    );

    expect(clickSpy).toHaveBeenCalledOnce();
    expect(capturedBlob).not.toBeNull();
    const bytes = new Uint8Array(await capturedBlob!.arrayBuffer());
    expect(Array.from(bytes.slice(0, 3))).toEqual([0xef, 0xbb, 0xbf]);
    const text = new TextDecoder("utf-8").decode(bytes.slice(3));
    expect(text).toContain("Nombre;Total");
    expect(text).toContain("'=CMD|' /C calc'!A0;1234.5");

    URL.createObjectURL = origCreate;
    URL.revokeObjectURL = origRevoke;
    clickSpy.mockRestore();
  });
});
