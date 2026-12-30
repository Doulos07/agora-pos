import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { describe, expect, it, vi } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { EtiquetasModal } from "./EtiquetasModal";

const API = "http://localhost:3000/api";

describe("EtiquetasModal", () => {
  it("muestra precio, unidad y badge de promoción vigente", async () => {
    server.use(
      http.get(`${API}/promociones`, () =>
        HttpResponse.json([
          {
            id: 1,
            nombre: "Promo bebidas",
            tipo: "PORCENTAJE",
            porcentajeDescuento: 15,
            cantidadRequerida: null,
            cantidadPaga: null,
            precioPromocional: null,
            categoriaId: 3,
            categoriaNombre: "Bebidas",
            rubroId: null,
            rubroNombre: null,
            fechaInicio: null,
            fechaFin: null,
            activo: true,
            productos: [],
          },
        ]),
      ),
    );

    renderWithProviders(
      <EtiquetasModal
        open={true}
        onOpenChange={vi.fn()}
        productos={[
          {
            id: 10,
            nombre: "Coca-Cola 2.25L",
            sku: "BEB-001",
            plu: null,
            categoriaId: 3,
            categoriaNombre: "Bebidas",
            rubroId: 1,
            rubroNombre: "Autoservicio",
            unidadMedida: "UNIDAD",
            precioCompra: null,
            precioVenta: 3200,
            stockActual: 25,
            stockMinimo: 5,
            controlaStock: true,
            imagenUrl: null,
            activo: true,
          },
        ]}
      />,
    );

    expect(await screen.findByText("Coca-Cola 2.25L")).toBeInTheDocument();
    expect(screen.getByText(/\$\s*3\.200,00/)).toBeInTheDocument();
    expect(await screen.findByText("15% OFF")).toBeInTheDocument();
    expect(screen.getByText("SKU BEB-001")).toBeInTheDocument();
  });
});
