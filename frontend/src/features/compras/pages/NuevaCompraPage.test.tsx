import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { NuevaCompraPage } from "./NuevaCompraPage";

const API = "http://localhost:3000/api";

describe("NuevaCompraPage", () => {
  it("calcula subtotal por bulto y conserva los datos ante un 422", async () => {
    const user = userEvent.setup();
    server.use(
      http.get(`${API}/proveedores`, () =>
        HttpResponse.json([
          {
            id: 1,
            razonSocial: "Distribuidora Norte",
            cuit: "30700000001",
            telefono: null,
            email: null,
            direccion: null,
            saldo: 0,
            activo: true,
          },
        ]),
      ),
      http.get(`${API}/productos`, () =>
        HttpResponse.json([
          {
            id: 5,
            nombre: "Fideos Tallarín 500g",
            sku: "ALM-001",
            plu: null,
            categoriaId: 1,
            categoriaNombre: "Almacén",
            rubroId: 1,
            rubroNombre: "Autoservicio",
            unidadMedida: "UNIDAD",
            precioCompra: 650,
            precioVenta: 1150,
            stockActual: 20,
            stockMinimo: 10,
            controlaStock: true,
            imagenUrl: null,
            activo: true,
          },
        ]),
      ),
      http.post(`${API}/compras`, () =>
        HttpResponse.json(
          {
            timestamp: "2026-12-30T12:00:00Z",
            status: 422,
            error: "Unprocessable Content",
            message: "Falta configuración contable de compras",
            path: "/api/compras",
          },
          { status: 422 },
        ),
      ),
    );

    renderWithProviders(<NuevaCompraPage />, { route: "/admin/compras/nueva" });

    const provTrigger = await screen.findByRole("combobox", {
      name: "Proveedor",
    });
    await user.click(provTrigger);
    await user.click(
      await screen.findByRole("option", { name: /Distribuidora Norte/ }),
    );

    const prodTrigger = screen.getByRole("combobox", {
      name: "Producto ítem 1",
    });
    await user.click(prodTrigger);
    await user.click(
      await screen.findByRole("option", { name: /Fideos Tallarín 500g/ }),
    );

    const cantidadInput = screen.getByLabelText("Cantidad bultos ítem 1");
    const unidadesInput = screen.getByLabelText("Unidades por bulto ítem 1");
    await user.clear(cantidadInput);
    await user.type(cantidadInput, "2");
    await user.clear(unidadesInput);
    await user.type(unidadesInput, "10");

    // 2 bultos * 10 unid * $650 = $ 13.000,00
    expect(
      (await screen.findAllByText(/\$\s*13\.000,00/)).length,
    ).toBeGreaterThan(0);

    await user.click(screen.getByRole("button", { name: "Confirmar compra" }));
    expect(
      await screen.findByText("Falta configuración contable de compras"),
    ).toBeInTheDocument();
    expect(provTrigger).toHaveTextContent("Distribuidora Norte");
  });
});
