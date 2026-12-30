import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { MovimientosFondoPage } from "./MovimientosFondoPage";

const API = "http://localhost:3000/api";

describe("MovimientosFondoPage (RBAC)", () => {
  it("no consulta cuentas-contable y solo habilita TRANSFERENCIA sin contabilidad:gestionar", async () => {
    tokenStorage.setTokens("access-token", "refresh-token");
    let cuentasContableCalled = false;

    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 3,
          nombreCompleto: "Supervisor Ágora",
          email: "supervisor@agora.local",
          activo: true,
          roles: ["SUPERVISOR"],
          permisos: ["cajas:auditar", "cajas:operar"],
        }),
      ),
      http.get(`${API}/contabilidad/cuentas-fondo`, () =>
        HttpResponse.json([
          {
            id: 1,
            cuentaContableId: 10,
            nombre: "Caja Principal",
            tipo: "EFECTIVO",
            saldoActual: 15000,
            activo: true,
          },
        ]),
      ),
      http.get(`${API}/contabilidad/cuentas-contable`, () => {
        cuentasContableCalled = true;
        return HttpResponse.json({ status: 403, message: "Forbidden" }, { status: 403 });
      }),
      http.get(`${API}/movimientos-fondo`, () => HttpResponse.json([])),
      http.get(`${API}/configuracion`, () =>
        HttpResponse.json({
          id: 1,
          nombreFantasia: "Ágora",
          razonSocial: null,
          cuit: null,
          direccion: null,
          telefono: null,
          zonaHoraria: "America/Argentina/Buenos_Aires",
          limiteCreditoDefault: 10000,
          permiteStockNegativo: false,
        }),
      ),
    );

    renderWithProviders(<MovimientosFondoPage />, {
      route: "/admin/movimientos-fondo",
    });

    const selectTipo = await screen.findByLabelText("Tipo de movimiento");
    const options = Array.from(selectTipo.querySelectorAll("option")).map(
      (opt) => opt.value,
    );

    expect(options).toEqual(["TRANSFERENCIA"]);
    expect(
      await screen.findByText(/transferencias vinculadas a una caja física abierta/i),
    ).toBeInTheDocument();
    expect(cuentasContableCalled).toBe(false);
  });
});
