import { expect, test } from "@playwright/test";

/**
 * Ciclo operativo completo contra una DB aislada con seed demo.
 * Solo corre cuando E2E_FULL_CYCLE=1 (por ejemplo en CI) para no ensuciar
 * la base de desarrollo local.
 *
 * Flujo cubierto:
 * 1. Abrir turno de caja en /pos/turno
 * 2. Registrar venta en /pos con ítem libre
 * 3. Registrar devolución parcial con categoría normalizada (motivoCategoria)
 * 4. Registrar cobro de cuenta corriente sobre cliente demo
 * 5. Cerrar turno con arqueo ciego
 */
test.describe("Ciclo operativo completo (DB aislada)", () => {
  test.skip(
    process.env.E2E_FULL_CYCLE !== "1",
    "Se ejecuta solo con E2E_FULL_CYCLE=1 contra una DB efímera.",
  );

  test("abrir turno, vender, devolver con categoría, cobrar CC y cerrar caja", async ({
    page,
  }) => {
    test.setTimeout(60_000);

    await test.step("0. Login como supervisor", async () => {
      await page.goto("/login");
      await page.getByLabel("Correo electrónico").fill("supervisor@agora.local");
      await page.getByLabel("Contraseña").fill("supervisor123");
      await page.getByRole("button", { name: "Iniciar sesión" }).click();
      await expect(page).toHaveURL(/\/admin$/);
    });

    await test.step("1. Abrir turno en /pos/turno", async () => {
      await page.goto("/pos/turno");
      const cajaSelect = page.getByLabel("Caja física");
      const firstCajaValue = await cajaSelect
        .locator("option")
        .nth(1)
        .getAttribute("value");
      expect(firstCajaValue).toBeTruthy();
      await cajaSelect.selectOption(firstCajaValue ?? "");
      await page.getByRole("button", { name: "Abrir turno" }).click();
      await expect(page.getByText(/Turno abierto/i)).toBeVisible();
    });

    await test.step("2. Vender ítem libre en efectivo en /pos", async () => {
      await page.goto("/pos");
      await page.getByRole("button", { name: /Ítem libre/i }).click();
      await page.getByLabel("Descripción").fill("Venta ciclo E2E");
      const rubroSelect = page.getByLabel("Rubro");
      const firstRubro = await rubroSelect
        .locator("option")
        .nth(1)
        .getAttribute("value");
      await rubroSelect.selectOption(firstRubro ?? "");
      await page.getByLabel("Precio unitario").fill("2000");
      await page.getByRole("button", { name: "Agregar al carrito" }).click();

      await page.getByRole("button", { name: /Cobrar \(F4\)/i }).click();
      // Efectivo demo tiene 5% de descuento: omitimos el ajuste para ingresar $ 2.000
      // exactos en la caja recién abierta ($ 0) y poder devolver $ 2.000 en efectivo.
      await page.getByLabel("Omitir ajuste").check();
      await expect(
        page.getByRole("dialog").getByText("Descuentos por medio"),
      ).toHaveCount(0);
      await page
        .getByLabel("Billetes rápidos")
        .getByRole("button", { name: /^Exacto \(\$\s*2\.000,00\)$/ })
        .click();
      await page.getByRole("button", { name: "Confirmar venta" }).click();
      await expect(page.getByText(/confirmada/i)).toBeVisible();
      await page
        .getByRole("dialog")
        .getByRole("button", { name: "Cerrar", exact: true })
        .click();
    });

    await test.step("3. Registrar devolución en /admin/ventas y validar /admin/devoluciones", async () => {
      await page.goto("/admin/ventas");
      await page
        .getByRole("button", { name: /Devolución venta/i })
        .first()
        .click();
      const dialog = page.getByRole("dialog");
      await dialog.getByLabel(/^Devolver /).first().fill("1");
      const mpSelect = dialog.getByLabel("Medio de pago de reintegro");
      const efectivoOpt = await mpSelect
        .locator("option")
        .filter({ hasText: /Efectivo/i })
        .first()
        .getAttribute("value");
      await mpSelect.selectOption(efectivoOpt ?? "");
      await dialog.getByLabel("Categoría del motivo").selectOption("DEFECTUOSO");
      await dialog.getByLabel("Detalle del motivo").fill("Prueba ciclo E2E");
      await dialog.getByRole("button", { name: "Registrar devolución" }).click();
      await expect(page.getByText(/Devolución #/i)).toBeVisible();

      await page.goto("/admin/devoluciones");
      await expect(
        page.getByRole("heading", { name: "Impacto por categoría" }),
      ).toBeVisible();
      await expect(page.getByText("Prueba ciclo E2E")).toBeVisible();
    });

    await test.step("4. Cobrar cuenta corriente en /pos/cobros", async () => {
      await page.goto("/pos/cobros");
      await page.getByRole("combobox", { name: "Cliente" }).click();
      await page.getByRole("option").first().click();
      const fondoSelect = page.getByLabel("Cuenta de fondo destino");
      const firstFondo = await fondoSelect
        .locator("option")
        .nth(1)
        .getAttribute("value");
      await fondoSelect.selectOption(firstFondo ?? "");
      await page.getByLabel("Monto a cobrar").fill("500");
      await page.getByRole("button", { name: "Registrar cobro" }).click();
      const confirmarExceso = page.getByRole("button", {
        name: "Confirmar cobro",
      });
      const cobroOk = page.getByText(/Cobro #/i);
      await Promise.race([
        confirmarExceso.waitFor({ state: "visible", timeout: 5000 }).catch(() => {}),
        cobroOk.waitFor({ state: "visible", timeout: 5000 }).catch(() => {}),
      ]);
      if (await confirmarExceso.isVisible()) {
        await confirmarExceso.click();
      }
      await expect(cobroOk).toBeVisible();
    });

    await test.step("5. Cerrar turno con arqueo ciego", async () => {
      await page.goto("/pos/turno");
      await page.getByLabel("Efectivo declarado en caja").fill("1000");
      await page.getByRole("button", { name: "Cerrar turno de caja" }).click();
      await page.getByRole("button", { name: "Sí, cerrar turno" }).click();
      await expect(page.getByText(/Turno cerrado correctamente/i)).toBeVisible();
    });
  });
});
