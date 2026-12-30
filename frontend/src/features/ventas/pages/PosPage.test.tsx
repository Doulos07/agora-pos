import { fireEvent, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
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

  it("permite pago mixto, billetes rápidos y muestra omitir ajuste solo con permiso", async () => {
    const user = userEvent.setup();
    tokenStorage.setTokens("access-token", "refresh-token");
    setupBaseHandlers();

    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 2,
          nombreCompleto: "Supervisor Test",
          email: "sup@agora.com",
          activo: true,
          roles: ["SUPERVISOR"],
          permisos: ["ventas:crear", "cajas:operar", "cajas:gestionar"],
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
          {
            id: 2,
            nombre: "Débito",
            formaPago: "TARJETA_DEBITO",
            cuentaFondoId: 2,
            cuentaFondoNombre: "Banco",
            esCuentaCorriente: false,
            usaFondoCaja: false,
            recargoPorcentaje: 10,
            descuentoPorcentaje: 0,
            activo: true,
          },
        ]),
      ),
      http.post(`${API}/ventas/simular`, async ({ request }) => {
        const body = (await request.json()) as {
          pagos?: Array<{
            medioPagoId: number;
            montoBase: number;
            omitirAjuste?: boolean;
          }>;
        };
        const pagos = (body.pagos ?? []).map((p) => {
          const recargo =
            p.medioPagoId === 2 && !p.omitirAjuste ? p.montoBase * 0.1 : 0;
          return {
            id: null,
            medioPagoId: p.medioPagoId,
            medioPagoNombre: p.medioPagoId === 1 ? "Efectivo" : "Débito",
            montoBase: p.montoBase,
            recargo,
            descuento: 0,
            monto: p.montoBase + recargo,
          };
        });
        const recargoTotal = pagos.reduce((s, p) => s + p.recargo, 0);
        return HttpResponse.json({
          subtotalBruto: 2500,
          ahorroPromociones: 500,
          subtotal: 2000,
          descuentoTotal: 0,
          recargoTotal,
          total: 2000 + recargoTotal,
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
          pagos,
        });
      }),
    );

    renderWithProviders(<PosPage />, { route: "/pos" });

    const codeInput = await screen.findByLabelText("Código de barras");
    await user.type(codeInput, "07790001{Enter}");
    expect(await screen.findByText("Yerba Mate 1kg")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Cobrar/i }));

    // Supervisor ve el checkbox Omitir ajuste
    expect(await screen.findByLabelText(/Omitir ajuste/i)).toBeInTheDocument();

    // Billetes rápidos: botón $ 5.000,00 calcula vuelto $ 3.000,00
    await user.click(screen.getByRole("button", { name: /\$\s*5\.000,00/ }));
    expect(await screen.findByText(/\$\s*3\.000,00/)).toBeInTheDocument();

    // Pago mixto: 1000 en efectivo + 1000 en débito (+10% = +100 recargo => total 2100)
    const montoInput = screen.getByLabelText("Monto base");
    await user.clear(montoInput);
    await user.type(montoInput, "1000");
    await user.click(screen.getByRole("button", { name: /Agregar pago/i }));

    const medioSelects = screen.getAllByLabelText("Medio de pago");
    const montoInputs = screen.getAllByLabelText("Monto base");
    await user.selectOptions(medioSelects[1]!, "2");
    await user.clear(montoInputs[1]!);
    await user.type(montoInputs[1]!, "1000");

    expect(await screen.findByText(/\$\s*2\.100,00/)).toBeInTheDocument();
  });

  it("restaura el carrito desde sessionStorage e ignora simulaciones viejas fuera de orden", async () => {
    setupBaseHandlers();

    sessionStorage.setItem(
      "agora_pos_cart_draft_v1",
      JSON.stringify([
        {
          uid: "1",
          productoId: 20,
          productoCodigoId: 5,
          descripcion: "Yerba Mate 1kg",
          rubroId: 2,
          cantidad: 1,
          precioUnitario: null,
        },
      ]),
    );

    let callCount = 0;
    server.use(
      http.post(`${API}/ventas/simular`, async ({ request }) => {
        callCount += 1;
        const myCall = callCount;
        const body = (await request.json()) as {
          items: Array<{ cantidad: number }>;
        };
        const qty = body.items[0]?.cantidad ?? 1;
        if (myCall === 1) {
          await new Promise((resolve) => setTimeout(resolve, 120));
        }
        return HttpResponse.json({
          subtotalBruto: qty * 2500,
          ahorroPromociones: 0,
          subtotal: qty * 2500,
          descuentoTotal: 0,
          recargoTotal: 0,
          total: qty * 2500,
          items: [
            {
              id: null,
              productoId: 20,
              productoCodigoId: 5,
              promocionId: null,
              promocionNombre: null,
              descripcion: "Yerba Mate 1kg",
              rubroId: 2,
              rubroNombre: "Almacén",
              cantidad: qty,
              unidadesPorBulto: 1,
              cantidadUnidades: qty,
              precioUnitario: 2500,
              descuentoMonto: 0,
              subtotal: qty * 2500,
            },
          ],
          pagos: [],
        });
      }),
    );

    renderWithProviders(<PosPage />, { route: "/pos" });

    expect(await screen.findByText("Yerba Mate 1kg")).toBeInTheDocument();

    // Cambia cantidad rápidamente mientras la primera simulación aún no volvió
    const qtyInput = screen.getByLabelText("Cantidad Yerba Mate 1kg");
    fireEvent.change(qtyInput, { target: { value: "2" } });

    // Debe prevalecer el total más nuevo (2 x 2500 = 5000), nunca 2500
    expect(
      (await screen.findAllByText(/\$\s*5\.000,00/)).length,
    ).toBeGreaterThan(0);
    await new Promise((resolve) => setTimeout(resolve, 180));
    expect(screen.getAllByText(/\$\s*5\.000,00/).length).toBeGreaterThan(0);

    // Acepta tanto punto (teclado numérico) como coma como separador decimal
    fireEvent.change(qtyInput, { target: { value: "1.5" } });
    expect(
      (await screen.findAllByText(/\$\s*3\.750,00/)).length,
    ).toBeGreaterThan(0);
    fireEvent.change(qtyInput, { target: { value: "1,2" } });
    expect(
      (await screen.findAllByText(/\$\s*3\.000,00/)).length,
    ).toBeGreaterThan(0);
  });
});
