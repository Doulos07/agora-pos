import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { PromocionesPage } from "./PromocionesPage";

const API = "http://localhost:3000/api";

describe("PromocionesPage", () => {
  it("muestra productos alcanzados y permite editar con PUT manteniendo el tipo", async () => {
    const user = userEvent.setup();
    tokenStorage.setTokens("access-token", "refresh-token");
    let capturedMethod = "";
    let capturedUrl = "";

    const promo = {
      id: 7,
      nombre: "2x1 Alfajores",
      tipo: "LLEVA_PAGA",
      porcentajeDescuento: null,
      cantidadRequerida: 2,
      cantidadPaga: 1,
      precioPromocional: null,
      categoriaId: null,
      categoriaNombre: null,
      rubroId: null,
      rubroNombre: null,
      fechaInicio: null,
      fechaFin: null,
      activo: true,
      productos: [
        { productoId: 10, productoNombre: "Alfajor Havanna", cantidadRequerida: 1 },
      ],
    };

    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 1,
          nombreCompleto: "Admin",
          email: "admin@agora.local",
          activo: true,
          roles: ["SUPERADMIN"],
          permisos: ["productos:gestionar"],
        }),
      ),
      http.get(`${API}/promociones`, () => HttpResponse.json([promo])),
      http.get(`${API}/productos`, () =>
        HttpResponse.json([
          {
            id: 10,
            nombre: "Alfajor Havanna",
            sku: "GOL-01",
            plu: null,
            categoriaId: 1,
            categoriaNombre: "Golosinas",
            rubroId: 1,
            rubroNombre: "Autoservicio",
            unidadMedida: "UNIDAD",
            precioVenta: 1500,
            stockActual: 20,
            stockMinimo: 5,
            controlaStock: true,
            imagenUrl: null,
            activo: true,
          },
        ]),
      ),
      http.get(`${API}/categorias`, () => HttpResponse.json([])),
      http.get(`${API}/rubros`, () => HttpResponse.json([])),
      http.put(`${API}/promociones/7`, async ({ request }) => {
        capturedMethod = request.method;
        capturedUrl = request.url;
        const body = (await request.json()) as { nombre: string };
        return HttpResponse.json({ ...promo, nombre: body.nombre });
      }),
    );

    renderWithProviders(<PromocionesPage />, { route: "/admin/promociones" });

    expect(await screen.findByText("2x1 Alfajores")).toBeInTheDocument();

    // Ver productos alcanzados
    await user.click(
      screen.getByRole("button", { name: "Ver productos de 2x1 Alfajores" }),
    );
    expect((await screen.findAllByText("Alfajor Havanna")).length).toBeGreaterThan(1);
    await user.click(screen.getByRole("button", { name: "Cerrar" }));

    // Editar usando PUT /promociones/7 con tipo deshabilitado
    await user.click(
      screen.getByRole("button", { name: "Editar 2x1 Alfajores" }),
    );
    const nombreInput = await screen.findByLabelText("Nombre");
    const tipoSelect = screen.getByLabelText(/Tipo/i);
    expect(tipoSelect).toBeDisabled();

    await user.clear(nombreInput);
    await user.type(nombreInput, "2x1 Alfajores Clásicos");
    await user.click(screen.getByRole("button", { name: /Guardar cambios/i }));

    expect(
      await screen.findByText(/Promoción actualizada/i),
    ).toBeInTheDocument();
    expect(capturedMethod).toBe("PUT");
    expect(capturedUrl).toContain("/api/promociones/7");
  });
});
