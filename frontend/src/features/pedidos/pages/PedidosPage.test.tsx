import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { PedidosPage } from "./PedidosPage";

const API = "http://localhost:3000/api";

describe("PedidosPage", () => {
  it("lista pedidos, permite crear un encargo con nota y navegar a POS", async () => {
    const user = userEvent.setup();
    let createdBody: unknown = null;

    const pedidosDb = [
      {
        id: 1,
        idempotencyKey: "11111111-1111-4111-8111-111111111111",
        clienteId: 10,
        clienteNombre: "Juan Pérez",
        clienteDni: "30123456",
        usuarioId: 1,
        usuarioNombre: "Admin",
        estado: "PENDIENTE",
        nota: "Retira 18hs",
        ventaId: null,
        fechaCreacion: "2026-12-31T12:00:00Z",
        fechaEntrega: null,
        fechaCancelacion: null,
        motivoCancelacion: null,
        items: [
          {
            id: 1,
            productoId: 5,
            productoNombre: "Yerba 1kg",
            unidadMedida: "UNIDAD",
            precioVentaActual: 3500,
            cantidad: 2,
            controlaStock: true,
          },
        ],
      },
    ];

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
      http.get(`${API}/pedidos`, () => HttpResponse.json(pedidosDb)),
      http.get(`${API}/clientes`, () =>
        HttpResponse.json([
          {
            id: 10,
            dni: "30123456",
            nombreCompleto: "Juan Pérez",
            telefono: "2215551001",
            telefonoOpcional: null,
            limiteCredito: 50000,
            saldo: 0,
            creditoDisponible: 50000,
            activo: true,
          },
        ]),
      ),
      http.get(`${API}/productos`, () =>
        HttpResponse.json([
          {
            id: 5,
            sku: "YER-001",
            nombre: "Yerba 1kg",
            categoriaId: 1,
            categoriaNombre: "Almacén",
            rubroId: 1,
            rubroNombre: "Autoservicio",
            plu: null,
            unidadMedida: "UNIDAD",
            precioCompra: 2000,
            precioVenta: 3500,
            controlaStock: true,
            stockActual: 10,
            stockMinimo: 2,
            imagenUrl: null,
            activo: true,
          },
        ]),
      ),
      http.post(`${API}/pedidos`, async ({ request }) => {
        createdBody = await request.json();
        return HttpResponse.json(
          {
            ...pedidosDb[0],
            id: 2,
            nota: "Sin azúcar",
          },
          { status: 201 },
        );
      }),
    );

    renderWithProviders(<PedidosPage />, { route: "/pos/pedidos" });

    expect(await screen.findByText("Juan Pérez")).toBeInTheDocument();
    expect(screen.getByText(/Retira 18hs/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Nuevo pedido" }));

    await user.click(
      await screen.findByRole("combobox", { name: "Cliente" }),
    );
    await user.type(
      await screen.findByPlaceholderText("Buscar por nombre o DNI..."),
      "30123",
    );
    await user.click(await screen.findByRole("option", { name: /Juan Pérez/ }));

    await user.click(
      screen.getByRole("combobox", { name: "Producto para pedido" }),
    );
    await user.type(
      await screen.findByPlaceholderText("Buscar por nombre, SKU o PLU..."),
      "YER",
    );
    await user.click(await screen.findByRole("option", { name: /Yerba 1kg/ }));

    await user.clear(screen.getByLabelText("Cantidad a agregar"));
    await user.type(screen.getByLabelText("Cantidad a agregar"), "2,5");
    await user.click(screen.getByRole("button", { name: "Agregar producto" }));
    await user.type(screen.getByLabelText("Nota adicional (opcional)"), "Sin azúcar");
    await user.click(
      screen.getByRole("button", { name: "Crear pedido y reservar" }),
    );

    await waitFor(() => {
      expect(createdBody).toMatchObject({
        clienteId: 10,
        nota: "Sin azúcar",
        items: [{ productoId: 5, cantidad: 2.5 }],
      });
    });
  });
});
