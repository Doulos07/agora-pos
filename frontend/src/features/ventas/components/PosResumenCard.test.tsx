import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { renderWithProviders } from "@/test/renderWithProviders";
import { PosResumenCard } from "./PosResumenCard";

const clientes = [
  {
    id: 1,
    dni: "30123456",
    nombreCompleto: "Juan Pérez",
    telefono: "2215551001",
    telefonoOpcional: null,
    limiteCredito: 50000,
    saldo: 0,
    creditoDisponible: 50000,
    activo: true,
  },
  {
    id: 2,
    dni: "32987654",
    nombreCompleto: "María González",
    telefono: "2215551002",
    telefonoOpcional: null,
    limiteCredito: 30000,
    saldo: 5000,
    creditoDisponible: 25000,
    activo: true,
  },
];

describe("PosResumenCard (select con buscador integrado)", () => {
  it("filtra la lista de clientes por nombreCompleto y por DNI desde el mismo select", async () => {
    const user = userEvent.setup();
    const onClienteChange = vi.fn();

    renderWithProviders(
      <PosResumenCard
        cajaNombre="Caja 1"
        clientes={clientes}
        clienteId="1"
        onClienteChange={onClienteChange}
        simulacion={null}
        canCobrar={false}
        onCobrar={vi.fn()}
      />,
    );

    const trigger = screen.getByRole("combobox", {
      name: "Cliente (opcional / Fiado)",
    });
    expect(trigger).toHaveTextContent("Juan Pérez");

    await user.click(trigger);
    const searchInput = await screen.findByPlaceholderText(
      "Buscar por nombre o DNI...",
    );

    // Filtra por DNI de María
    await user.type(searchInput, "32987");
    expect(
      screen.getByRole("option", { name: /María González/ }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("option", { name: /Juan Pérez/ }),
    ).not.toBeInTheDocument();

    // Limpia y filtra por nombre de María
    await user.clear(searchInput);
    await user.type(searchInput, "gonz");
    await user.click(screen.getByRole("option", { name: /María González/ }));

    expect(onClienteChange).toHaveBeenCalledWith("2");
  });
});
