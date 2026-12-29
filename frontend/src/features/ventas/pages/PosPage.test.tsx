import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { PosPage } from "./PosPage";

const API = "http://localhost:3000/api";

const setupBaseHandlers = () => {
  server.use(
    http.get(`${API}/auth/me`, () =>
      HttpResponse.json({
        id: 1,
        nombreCompleto: "Cajero Test",
        email: "cajero@agora.com",
        activo: true,
        roles: ["VENDEDOR"],
        permisos: ["ventas:crear", "cajas:operar"],
      }),
    ),
    http.get(`${API}/sesiones-caja/activa`, () =>
      HttpResponse.json({
        id: 10,
        cajaId: 1,
        cajaNombre: "Caja 1",
        usuarioApertura: "Cajero Test",
        montoInicial: 5000,
        efectivoDeclarado: null,
        estado: "ABIERTA",
        fechaApertura: "2026-12-29T10:00:00Z",
        fechaCierre: null,
      }),
    ),
    http.get(`${API}/medios-pago`, () =>
      HttpResponse.json([
        {
          id: 1,
          nombre: "Efectivo",
          formaPago: "EFECTIVO",
          cuentaFondoId: 1,
          cuentaFondoNombre: "Caja 1",
          esCuentaCorriente: false,
          usaFondoCaja: true,
          recargoPorcentaje: 0,
          descuentoPorcentaje: 0,
          activo: true,
        },
      ]),
    ),
    http.get(`${API}/clientes`, () => HttpResponse.json([])),
    http.get(`${API}/rubros`, () => HttpResponse.json([])),
    http.get(`${API}/productos`, () => HttpResponse.json([])),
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
    http.get(`${API}/productos/codigo/07790001`, () =>
      HttpResponse.json({
        id: 5,
        productoId: 20,
        productoNombre: "Yerba Mate 1kg",
        rubroId: 2,
        categoriaNombre: "Almacén",
        imagenUrl: null,
        unidadMedida: "UNIDAD",
        codigo: "07790001",
        unidadesPorBulto: 1,
        precioEspecial: null,
        precioPresentacion: 2500,
      }),
    ),
    http.post(`${API}/ventas/simular`, async ({ request }) => {
      const body = (await request.json()) as {
        pagos?: Array<{ medioPagoId: number; montoBase: number }>;
      };
      return HttpResponse.json({
        subtotalBruto: 2500,
        ahorroPromociones: 500,
        subtotal: 2000,
        descuentoTotal: 0,
        recargoTotal: 0,
        total: 2000,
        items: [
          {
            id: null,
            productoId: 20,
            productoCodigoId: 5,
            promocionId: 1,
            promocionNombre: "Promo 20%",
            descripcion: "Yerba Mate 1kg",
            rubroId: 2,
            rubroNombre: "Almacén",
            cantidad: 1,
            unidadesPorBulto: 1,
            cantidadUnidades: 1,
            precioUnitario: 2500,
            descuentoMonto: 500,
            subtotal: 2000,
          },
        ],
        pagos:
          body.pagos?.map((p) => ({
            id: null,
            medioPagoId: p.medioPagoId,
            medioPagoNombre: "Efectivo",
            montoBase: p.montoBase,
            recargo: 0,
            descuento: 0,
            monto: p.montoBase,
          })) ?? [],
      });
    }),
  );
};

describe("PosPage (CU-VEN-04 simulación, vuelto y conservación ante 409)", () => {
  it("conserva el carrito y muestra toast ante un 409 de stock insuficiente", async () => {
    const user = userEvent.setup();
    setupBaseHandlers();

    server.use(
      http.post(`${API}/ventas`, () =>
        HttpResponse.json(
          {
            timestamp: "2026-12-29T12:00:00Z",
            status: 409,
            error: "Conflict",
            message: "Stock insuficiente para Yerba Mate 1kg",
            path: "/api/ventas",
          },
          { status: 409 },
        ),
      ),
    );

    renderWithProviders(<PosPage />, { route: "/pos" });

    const codeInput = await screen.findByLabelText("Código de barras");
    await user.type(codeInput, "07790001{Enter}");

    expect(
      await screen.findByText(/dígito verificador no coincide con un EAN-8/i),
    ).toBeInTheDocument();
    expect(await screen.findByText("Yerba Mate 1kg")).toBeInTheDocument();
    expect(await screen.findByText(/Promo 20%/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Cobrar/i }));

    const efectivoInput = await screen.findByLabelText(
      /Efectivo recibido/i,
    );
    await user.type(efectivoInput, "5000");
    expect(await screen.findByText(/3\.000,00/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Confirmar venta" }));

    expect(
      await screen.findByText("Stock insuficiente para Yerba Mate 1kg"),
    ).toBeInTheDocument();

    // El carrito sigue intacto tras el 409
    await waitFor(() => {
      expect(screen.getByText("Yerba Mate 1kg")).toBeInTheDocument();
    });
  });
});
