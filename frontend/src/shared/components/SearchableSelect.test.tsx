import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { SearchableSelect } from "./SearchableSelect";

const options = [
  {
    value: "1",
    label: "Juan Pérez",
    description: "DNI 30123456",
    keywords: "30123456",
  },
  {
    value: "2",
    label: "María González",
    description: "DNI 32987654",
    keywords: "32987654",
  },
];

describe("SearchableSelect", () => {
  it("abre el buscador integrado, filtra por label y keywords y selecciona la opción", async () => {
    const user = userEvent.setup();
    const onValueChange = vi.fn();

    render(
      <SearchableSelect
        aria-label="Cliente"
        options={options}
        value=""
        onValueChange={onValueChange}
        emptyOptionLabel="Consumidor final"
        searchPlaceholder="Buscar por nombre o DNI..."
      />,
    );

    await user.click(screen.getByRole("combobox", { name: "Cliente" }));

    const searchInput = await screen.findByPlaceholderText(
      "Buscar por nombre o DNI...",
    );
    await user.type(searchInput, "32987");

    expect(
      screen.getByRole("option", { name: /María González/ }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("option", { name: /Juan Pérez/ }),
    ).not.toBeInTheDocument();

    await user.keyboard("{Enter}");
    expect(onValueChange).toHaveBeenCalledWith("2");
  });
});
