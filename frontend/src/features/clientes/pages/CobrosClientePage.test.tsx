import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { CobrosClientePage } from "./CobrosClientePage";

const API = "http://localhost:3000/api";

const setupHandlers = () => {
  server.use(
    http.get(`${API}/clientes`, () =>
      HttpResponse.json([
        {
          id: 1,
          nombreCompleto: "Juan Pérez",
          dni: "30123456",
          telefono: "2215551001",
          email: null,
          direccion: null,
          limiteCredito: 50000,
          saldo: 15000,
          creditoDisponible: 35000,
          activo: true,
        },
        {
          id: 2,
          nombreCompleto: "María González",
          dni: "32987654",
          telefono: null,
          email: null,
          direccion: null,
          limiteCredito: 30000,
          saldo: 0,
          creditoDisponible: 30000,
          activo: true,
        },
      ]),
    ),
    http.get(`${API}/contabilidad/cuentas-fondo`, () =>
      HttpResponse.json([
        {
          id: 10,
          nombre: "Caja Principal",
          tipo: "EFECTIVO",
          cuentaContableId: 1,
          cuentaContableNombre: "Caja",
          activo: true,
          saldo: 10000,
        },
        {
          id: 20,
          nombre: "Banco Nación",
          tipo: "BANCO",
          cuentaContableId: 2,
          cuentaContableNombre: "Banco",
          activo: true,
          saldo: 50000,
        },
      ]),
    ),
  );
};

describe("CobrosClientePage", () => {
  it("filtra cliente por DNI y fondos compatibles según forma de pago", async () => {
    const user = userEvent.setup();
    setupHandlers();

    renderWithProviders(<CobrosClientePage />, { route: "/pos/cobros" });

    const clienteTrigger = await screen.findByRole("combobox", {
      name: "Cliente",
    });
    await user.click(clienteTrigger);
    const searchInput = await screen.findByPlaceholderText(
      "Buscar por nombre o DNI...",
    );
    await user.type(searchInput, "30123456");
    await user.click(await screen.findByRole("option", { name: /Juan Pérez/ }));
    expect(screen.getAllByText(/Debe \$ 15\.000,00/).length).toBeGreaterThan(0);

    // En EFECTIVO solo ofrece Caja Principal
    const fondoSelect = screen.getByLabelText("Cuenta de fondo destino");
    expect(
      await screen.findByRole("option", { name: /Caja Principal/i }),
    ).toBeInTheDocument();
    expect(fondoSelect).not.toHaveTextContent("Banco Nación");

    // Al cambiar a TRANSFERENCIA solo ofrece Banco Nación
    await user.selectOptions(
      screen.getByLabelText("Forma de pago"),
      "TRANSFERENCIA",
    );
    expect(
      await screen.findByRole("option", { name: /Banco Nación/i }),
    ).toBeInTheDocument();
    expect(fondoSelect).not.toHaveTextContent("Caja Principal");
  });

  it("mapea fieldErrors (400) y conserva el formulario ante 422", async () => {
    const user = userEvent.setup();
    setupHandlers();

    server.use(
      http.post(`${API}/cobros-cliente`, async ({ request }) => {
        const body = (await request.json()) as { monto: number };
        if (body.monto === 1000) {
          return HttpResponse.json(
            {
              timestamp: "2026-12-30T12:00:00Z",
              status: 400,
              error: "Bad Request",
              message: "Error de validación",
              path: "/api/cobros-cliente",
              fieldErrors: {
                monto: "Monto rechazado por el servidor",
              },
            },
            { status: 400 },
          );
        }
        return HttpResponse.json(
          {
            timestamp: "2026-12-30T12:00:00Z",
            status: 422,
            error: "Unprocessable Content",
            message: "La forma de pago no coincide con la cuenta de fondo",
            path: "/api/cobros-cliente",
          },
          { status: 422 },
        );
      }),
    );

    renderWithProviders(<CobrosClientePage />, { route: "/pos/cobros" });

    const clienteTrigger = await screen.findByRole("combobox", {
      name: "Cliente",
    });
    await screen.findByRole("option", { name: /Caja Principal/i });
    await user.click(clienteTrigger);
    await user.click(await screen.findByRole("option", { name: /Juan Pérez/ }));
    await user.selectOptions(screen.getByLabelText("Cuenta de fondo destino"), "10");

    const montoInput = screen.getByLabelText("Monto a cobrar");
    await user.clear(montoInput);
    await user.type(montoInput, "1000");
    await user.click(screen.getByRole("button", { name: "Registrar cobro" }));

    expect(
      await screen.findByText("Monto rechazado por el servidor"),
    ).toBeInTheDocument();

    // Ante 422 conserva cliente y monto
    await user.clear(montoInput);
    await user.type(montoInput, "5000");
    await user.click(screen.getByRole("button", { name: "Registrar cobro" }));

    expect(
      await screen.findByText(
        "La forma de pago no coincide con la cuenta de fondo",
      ),
    ).toBeInTheDocument();
    expect(montoInput).toHaveValue("5000");
  });
});
