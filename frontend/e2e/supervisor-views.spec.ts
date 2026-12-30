import { expect, test } from "@playwright/test";

test.describe("Vistas operativas de SUPERVISOR", () => {
  test("navega con Ctrl+K, valida Movimientos sin 403 y alineación, Devoluciones, Etiquetas y modo oscuro", async ({
    page,
  }) => {
    const forbiddenRequests: string[] = [];
    page.on("response", (res) => {
      if (res.status() === 403) {
        forbiddenRequests.push(`${res.request().method()} ${res.url()}`);
      }
    });

    await page.goto("/login");
    await page.getByLabel("Correo electrónico").fill("supervisor@agora.local");
    await page.getByLabel("Contraseña").fill("supervisor123");
    await page.getByRole("button", { name: "Iniciar sesión" }).click();

    await expect(page).toHaveURL(/\/admin$/);
    await expect(page.getByText("Top rubros del mes")).toBeVisible();
    await expect(page.getByText("Últimas ventas de hoy")).toBeVisible();
    await expect(page.getByText("Alertas de reposición")).toBeVisible();
    await expect(page.getByText("Turnos de caja abiertos")).toBeVisible();

    // Navegación rápida Ctrl+K hacia Movimientos de fondo
    await page.keyboard.press("Control+k");
    const search = page.getByPlaceholder("Buscar pantalla o módulo...");
    await expect(search).toBeVisible();
    await search.fill("mov. de fondo");
    await page.keyboard.press("Enter");

    await expect(page).toHaveURL(/\/admin\/movimientos-fondo$/);
    await expect(
      page.getByRole("heading", { name: "Movimientos de fondo" }),
    ).toBeVisible();

    // Solo TRANSFERENCIA disponible sin contabilidad:gestionar
    const tipoOptions = await page
      .getByLabel("Tipo de movimiento")
      .locator("option")
      .allTextContents();
    expect(tipoOptions).toHaveLength(1);
    expect(tipoOptions[0]).toMatch(/Transferencia/i);

    // Las dos cards (form arriba + historial abajo) tienen el mismo ancho
    const formCard = page
      .locator("[data-slot='card']")
      .filter({ hasText: "Nuevo movimiento" });
    const histCard = page
      .locator("[data-slot='card']")
      .filter({ hasText: "Historial de movimientos" });
    const formBox = await formCard.boundingBox();
    const histBox = await histCard.boundingBox();
    expect(formBox).not.toBeNull();
    expect(histBox).not.toBeNull();
    expect(Math.abs((formBox?.width ?? 0) - (histBox?.width ?? 0))).toBeLessThanOrEqual(2);

    // Devoluciones con gráfico normalizado "Impacto por categoría"
    await page.goto("/admin/devoluciones");
    await expect(
      page.getByRole("heading", { name: "Devoluciones" }),
    ).toBeVisible();
    await expect(page.getByText("Reintegro promedio")).toBeVisible();
    await expect(page.getByText("Impacto por motivo")).toHaveCount(0);
    await expect(page.getByLabel("Categoría", { exact: true })).toBeVisible();
    await expect(
      page.getByRole("heading", { name: "Impacto por categoría" }),
    ).toBeVisible();

    // Liquidación Simple <-> Contable
    await page.goto("/admin/reportes/liquidacion-rubros");
    await expect(page.getByText("Ganancia estimada").first()).toBeVisible();
    await page.getByRole("button", { name: "Contable" }).click();
    await expect(page.getByText("Margen bruto").first()).toBeVisible();

    // Etiquetas imprimibles desde Productos
    await page.goto("/admin/productos");
    await page.getByRole("button", { name: "Etiquetas" }).click();
    await expect(
      page.getByRole("heading", { name: /Etiquetas de góndola/i }),
    ).toBeVisible();
    await page.getByRole("button", { name: "Cerrar" }).click();

    // Modo oscuro persistente
    await page.getByRole("button", { name: "Cambiar a modo oscuro" }).click();
    await expect(page.locator("html")).toHaveClass(/dark/);
    await page.reload();
    await expect(page.locator("html")).toHaveClass(/dark/);

    expect(forbiddenRequests).toEqual([]);
  });
});
