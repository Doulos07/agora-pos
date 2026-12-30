import { expect, test } from "@playwright/test";

test.describe("Auth y RBAC en vivo", () => {
  test("VENDEDOR inicia sesión, cae en /pos, no ve costos ni secciones restringidas", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("Correo electrónico").fill("vendedor@agora.local");
    await page.getByLabel("Contraseña").fill("vendedor123");
    await page.getByRole("button", { name: "Iniciar sesión" }).click();

    await expect(page).toHaveURL(/\/pos$/);
    await expect(page.getByText("Mostrador")).toBeVisible();

    // No debe ver la columna Costo en Productos
    await page.goto("/admin/productos");
    await expect(
      page.getByRole("heading", { name: "Productos" }),
    ).toBeVisible();
    await expect(
      page.getByRole("columnheader", { name: "Costo" }),
    ).toHaveCount(0);
    await expect(
      page.getByRole("columnheader", { name: "Precio venta" }),
    ).toBeVisible();

    // Rutas restringidas muestran pantalla de permisos insuficientes
    for (const restricted of [
      "/admin/configuracion",
      "/admin/devoluciones",
      "/admin/movimientos-fondo",
      "/admin/contabilidad/plan-cuentas",
    ]) {
      await page.goto(restricted);
      await expect(
        page.getByRole("heading", { name: "Permisos insuficientes" }),
      ).toBeVisible();
    }
  });
});
