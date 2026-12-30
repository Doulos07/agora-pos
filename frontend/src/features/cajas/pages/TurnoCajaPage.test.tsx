import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { TurnoCajaPage } from "./TurnoCajaPage";

const API = "http://localhost:3000/api";

describe("TurnoCajaPage (RN-CAJ-03 arqueo ciego y RN-CAJ-08 apertura)", () => {
  it("precarga saldoActual al seleccionar una caja para abrir turno", async () => {
    const user = userEvent.setup();

    server.use(
      http.get(`${API}/sesiones-caja/activa`, () =>
        HttpResponse.json({ message: "Sin sesión" }, { status: 404 }),
      ),
      http.get(`${API}/sesiones-caja/abiertas`, () => HttpResponse.json([])),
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
      http.get(`${API}/cajas`, () =>
        HttpResponse.json([
          {
            id: 1,
            nombre: "Caja 1",
            ubicacion: "Entrada",
            activo: true,
            cuentaFondoId: 10,
            saldoActual: 25500.5,
          },
        ]),
      ),
    );

    renderWithProviders(<TurnoCajaPage />, { route: "/pos/turno" });

    const cajaSelect = await screen.findByLabelText("Caja física");
    await user.selectOptions(cajaSelect, "1");

    await waitFor(() => {
      expect(screen.getByLabelText("Monto inicial")).toHaveValue(25500.5);
    });
  });

  it("en el cierre solo solicita efectivoDeclarado sin mostrar esperado ni diferencia", async () => {
    server.use(
      http.get(`${API}/sesiones-caja/activa`, () =>
        HttpResponse.json({
          id: 99,
          cajaId: 1,
          cajaNombre: "Caja 1",
          usuarioApertura: "Cajero",
          montoInicial: 10000,
          efectivoDeclarado: null,
          estado: "ABIERTA",
          fechaApertura: "2026-12-29T12:00:00Z",
          fechaCierre: null,
        }),
      ),
      http.get(`${API}/cajas`, () => HttpResponse.json([])),
    );

    renderWithProviders(<TurnoCajaPage />, { route: "/pos/turno" });

    expect(
      await screen.findByLabelText("Efectivo declarado en caja"),
    ).toBeInTheDocument();
    expect(screen.queryByText(/efectivo esperado/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/diferencia/i)).not.toBeInTheDocument();
  });

  it("exige ingresar el conteo y pide confirmación especial al declarar 0 (sin romper arqueo ciego)", async () => {
    const user = userEvent.setup();
    let sentBody: unknown = null;

    server.use(
      http.get(`${API}/sesiones-caja/activa`, () =>
        HttpResponse.json({
          id: 99,
          cajaId: 1,
          cajaNombre: "Caja 1",
          usuarioApertura: "Cajero",
          montoInicial: 10000,
          efectivoDeclarado: null,
          estado: "ABIERTA",
          fechaApertura: "2026-12-29T12:00:00Z",
          fechaCierre: null,
        }),
      ),
      http.get(`${API}/cajas`, () => HttpResponse.json([])),
      http.post(`${API}/sesiones-caja/99/cerrar`, async ({ request }) => {
        sentBody = await request.json();
        return HttpResponse.json({
          id: 99,
          cajaId: 1,
          cajaNombre: "Caja 1",
          usuarioApertura: "Cajero",
          montoInicial: 10000,
          efectivoDeclarado: 0,
          estado: "CERRADA",
          fechaApertura: "2026-12-29T12:00:00Z",
          fechaCierre: "2026-12-29T18:00:00Z",
        });
      }),
    );

    renderWithProviders(<TurnoCajaPage />, { route: "/pos/turno" });

    const input = await screen.findByLabelText("Efectivo declarado en caja");
    expect(input).toHaveValue(null);

    await user.click(screen.getByRole("button", { name: "Cerrar turno de caja" }));
    expect(
      await screen.findByText(/Ingresá el efectivo contado en caja/i),
    ).toBeInTheDocument();
    expect(sentBody).toBeNull();

    await user.type(input, "0");
    await user.click(screen.getByRole("button", { name: "Cerrar turno de caja" }));

    expect(
      await screen.findByText(/Verificá que no haya billetes ni monedas en caja/i),
    ).toBeInTheDocument();
    expect(screen.queryByText(/efectivo esperado/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/diferencia/i)).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Sí, cerrar turno" }));
    await waitFor(() => {
      expect(sentBody).toEqual({ efectivoDeclarado: 0 });
    });
  });

  it("oculta 'Sesiones abiertas en el local' a VENDEDOR y lo muestra a SUPERVISOR", async () => {
    const setupForeignOpen = (permisos: string[], roles: string[]) => {
      tokenStorage.setTokens("access-token", "refresh-token");
      server.use(
        http.get(`${API}/auth/me`, () =>
          HttpResponse.json({
            id: 2,
            nombreCompleto: "Usuario Test",
            email: "test@agora.local",
            activo: true,
            roles,
            permisos,
          }),
        ),
        http.get(`${API}/sesiones-caja/activa`, () =>
          HttpResponse.json({ message: "Sin sesión" }, { status: 404 }),
        ),
        http.get(`${API}/sesiones-caja/abiertas`, () =>
          HttpResponse.json([
            {
              id: 7,
              cajaId: 1,
              cajaNombre: "Caja 1",
              usuarioApertura: "Admin Ágora",
              montoInicial: 5000,
              efectivoDeclarado: null,
              estado: "ABIERTA",
              fechaApertura: "2026-12-30T12:00:00Z",
              fechaCierre: null,
            },
          ]),
        ),
        http.get(`${API}/cajas`, () => HttpResponse.json([])),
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
      );
    };

    setupForeignOpen(["cajas:operar", "ventas:crear"], ["VENDEDOR"]);
    const { unmount } = renderWithProviders(<TurnoCajaPage />, {
      route: "/pos/turno",
    });
    expect(await screen.findByText("Abrir sesión de caja")).toBeInTheDocument();
    expect(
      screen.queryByText("Sesiones abiertas en el local"),
    ).not.toBeInTheDocument();
    unmount();

    setupForeignOpen(
      ["cajas:operar", "cajas:auditar", "cajas:gestionar"],
      ["SUPERVISOR"],
    );
    renderWithProviders(<TurnoCajaPage />, { route: "/pos/turno" });
    expect(
      await screen.findByText("Sesiones abiertas en el local"),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Usar en esta PC" }),
    ).toBeInTheDocument();
  });
});
