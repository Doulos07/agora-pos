import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { DevolucionesPage } from "./DevolucionesPage";

const API = "http://localhost:3000/api";

describe("DevolucionesPage", () => {
  it("muestra KPIs objetivos, gráfico por categoría y permite filtrar", async () => {
    const user = userEvent.setup();

    server.use(
      http.get(`${API}/configuracion`, () =>
        HttpResponse.json({
          id: 1,
          nombreFantasia: "Ágora Test",
          razonSocial: null,
          cuit: null,
          direccion: null,
          telefono: null,
          zonaHoraria: "America/Argentina/Buenos_Aires",
          limiteCreditoDefault: 0,
          permiteStockNegativo: false,
        }),
      ),
      http.get(`${API}/devoluciones`, () =>
        HttpResponse.json([
          {
            id: 1,
            idempotencyKey: "k-1",
            ventaId: 50,
            sesionCajaId: 2,
            usuarioId: 1,
            usuarioNombre: "Admin",
            medioPagoId: 1,
            medioPagoNombre: "Efectivo",
            total: 2000,
            motivoCategoria: "DANADO",
            motivo: "Envase abierto",
            fecha: "2026-12-29T15:00:00Z",
            items: [
              {
                id: 1,
                ventaItemId: 10,
                descripcion: "Agua 1.5L",
                cantidad: 1,
                cantidadUnidades: 1,
                monto: 2000,
                reingresaStock: false,
              },
            ],
          },
          {
            id: 2,
            idempotencyKey: "k-2",
            ventaId: 51,
            sesionCajaId: 2,
            usuarioId: 1,
            usuarioNombre: "Admin",
            medioPagoId: 1,
            medioPagoNombre: "Efectivo",
            total: 1000,
            motivoCategoria: "CAMBIO",
            motivo: "Cambio de sabor",
            fecha: "2026-12-29T16:00:00Z",
            items: [
              {
                id: 2,
                ventaItemId: 11,
                descripcion: "Alfajor",
                cantidad: 1,
                cantidadUnidades: 1,
                monto: 1000,
                reingresaStock: true,
              },
            ],
          },
        ]),
      ),
    );

    renderWithProviders(<DevolucionesPage />, { route: "/admin/devoluciones" });

    expect(await screen.findByText("Envase abierto")).toBeInTheDocument();
    expect(screen.getByText(/\$\s*3\.000,00/)).toBeInTheDocument();
    expect(screen.getByText(/\$\s*1\.500,00/)).toBeInTheDocument();
    expect(screen.getByText("1 / 2")).toBeInTheDocument();
    expect(screen.getByText("Impacto por categoría")).toBeInTheDocument();
    expect(screen.queryByText(/Impacto por motivo/i)).not.toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: /Exportar CSV/i }),
    ).toBeEnabled();

    await user.selectOptions(screen.getByLabelText("Categoría"), "CAMBIO");
    expect(screen.queryByText("Envase abierto")).not.toBeInTheDocument();
    expect(screen.getByText("Cambio de sabor")).toBeInTheDocument();
  });
});
