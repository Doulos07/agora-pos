import { expect, test } from "@playwright/test";

test.describe("SUPERADMIN sidebar, contabilidad y billetes rápidos en POS", () => {
  test("acordeón, colapso en desktop y Balance Resumen visual / Contable", async ({
    page,
  }) => {
    await page.goto("/login");
    await page.getByLabel("Correo electrónico").fill("admin@agora.local");
    await page.getByLabel("Contraseña").fill("password");
    await page.getByRole("button", { name: "Iniciar sesión" }).click();

    await expect(page).toHaveURL(/\/admin$/);

    // Acordeón: solo un grupo abierto a la vez
    await page.getByRole("button", { name: "Contabilidad" }).click();
    await expect(
      page.getByRole("link", { name: "Libros y balance" }),
    ).toBeVisible();
    await expect(page.getByRole("link", { name: "Ventas" })).toHaveCount(0);

    await page.getByRole("link", { name: "Libros y balance" }).click();
    await expect(page).toHaveURL(/\/admin\/contabilidad\/libros$/);
    await page.getByRole("button", { name: "Sumas y Saldos" }).click();
    await expect(page.getByText("Lo que tenés").first()).toBeVisible();
    await page.getByRole("button", { name: "Balance contable" }).click();
    await expect(page.getByText("Cuadrado")).toBeVisible();

    // Colapsar sidebar en desktop
    await page.getByRole("button", { name: "Contraer menú lateral" }).click();
    await expect(
      page.getByRole("button", { name: "Expandir menú lateral" }),
    ).toBeVisible();
  });

  test("billetes rápidos y cálculo de vuelto en /pos sin ensuciar la DB real", async ({
    page,
  }) => {
    // Intercepta solo sesión activa, simulación y confirmación de venta para no escribir en DB
    await page.route("**/api/sesiones-caja/activa", (route) =>
      route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          id: 999,
          cajaId: 1,
          cajaNombre: "Caja E2E",
          usuarioApertura: "Admin E2E",
          montoInicial: 10000,
          efectivoDeclarado: null,
          estado: "ABIERTA",
          fechaApertura: "2026-12-30T12:00:00Z",
          fechaCierre: null,
        }),
      }),
    );

    await page.route("**/api/ventas/simular", (route) => {
      const body = route.request().postDataJSON() as {
        pagos?: Array<{ medioPagoId: number; montoBase: number }>;
      } | null;
      const pagos = (body?.pagos ?? []).map((p) => ({
        id: null,
        medioPagoId: p.medioPagoId,
        medioPagoNombre: "Efectivo",
        montoBase: p.montoBase,
        recargo: 0,
        descuento: 0,
        monto: p.montoBase,
      }));

      return route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          subtotalBruto: 2400,
          ahorroPromociones: 0,
          subtotal: 2400,
          descuentoTotal: 0,
          recargoTotal: 0,
          total: 2400,
          items: [
            {
              id: null,
              productoId: null,
              productoCodigoId: null,
              promocionId: null,
              promocionNombre: null,
              descripcion: "Prueba E2E",
              rubroId: 1,
              rubroNombre: "Autoservicio",
              cantidad: 1,
              unidadesPorBulto: 1,
              cantidadUnidades: 1,
              precioUnitario: 2400,
              descuentoMonto: 0,
              subtotal: 2400,
            },
          ],
          pagos,
        }),
      });
    });

    await page.goto("/login");
    await page.getByLabel("Correo electrónico").fill("admin@agora.local");
    await page.getByLabel("Contraseña").fill("password");
    await page.getByRole("button", { name: "Iniciar sesión" }).click();
    await expect(page).toHaveURL(/\/admin$/);

    await page.goto("/pos");
    await expect(page.getByText("Caja E2E").first()).toBeVisible();

    // Agrega un ítem libre para probar PanelCobroModal + billetes rápidos
    await page.getByRole("button", { name: /Ítem libre/i }).click();
    await page.getByLabel("Descripción").fill("Prueba E2E");
    const rubroSelect = page.getByLabel("Rubro");
    const firstRubroValue = await rubroSelect
      .locator("option")
      .nth(1)
      .getAttribute("value");
    expect(firstRubroValue).toBeTruthy();
    await rubroSelect.selectOption(firstRubroValue ?? "");
    await page.getByLabel("Precio unitario").fill("2400");
    await page.getByRole("button", { name: "Agregar al carrito" }).click();

    await page.getByRole("button", { name: /Cobrar \(F4\)/i }).click();
    await expect(
      page.getByRole("heading", { name: "Confirmar cobro" }),
    ).toBeVisible();

    const billetes = page.getByLabel("Billetes rápidos");
    await expect(billetes).toBeVisible();
    await billetes.getByRole("button", { name: /\$\s*5\.000,00/ }).click();

    await expect(page.getByText(/\$\s*2\.600,00/)).toBeVisible();
  });
});
