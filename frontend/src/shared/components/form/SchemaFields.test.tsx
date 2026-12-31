import { zodResolver } from "@hookform/resolvers/zod";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { useForm } from "react-hook-form";
import { describe, expect, it, vi } from "vitest";
import { z } from "zod";
import { formFieldRegistry } from "@/shared/schemas/formRegistry";
import { SchemaFields } from "./SchemaFields";

const testSchema = z.object({
  opcionalTextoNum: z
    .string()
    .trim()
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Opcional",
    }),
  obligatorioNum: z
    .number({ error: "Obligatorio" })
    .finite()
    .positive("Mayor a cero")
    .register(formFieldRegistry, {
      control: "input",
      inputType: "number",
      label: "Cantidad",
    }),
});

type TestValues = z.infer<typeof testSchema>;

const TestForm = ({ onSubmit }: { onSubmit: (values: TestValues) => void }) => {
  const form = useForm<TestValues>({
    resolver: zodResolver(testSchema),
    defaultValues: { opcionalTextoNum: "", obligatorioNum: 1 },
  });
  return (
    <form onSubmit={form.handleSubmit(onSubmit)} noValidate>
      <SchemaFields schema={testSchema} form={form} />
      <button type="submit">Enviar</button>
    </form>
  );
};

describe("SchemaFields (inputs numéricos)", () => {
  it("no convierte a NaN ni number cuando el schema es z.string()", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();

    render(<TestForm onSubmit={onSubmit} />);

    // Envío con campo opcional vacío
    await user.click(screen.getByRole("button", { name: "Enviar" }));
    expect(onSubmit).toHaveBeenCalledWith(
      { opcionalTextoNum: "", obligatorioNum: 1 },
      expect.anything(),
    );

    // Envío con valor escrito en el campo opcional
    const opcional = screen.getByLabelText("Opcional");
    await user.type(opcional, "1222");
    await user.click(screen.getByRole("button", { name: "Enviar" }));
    expect(onSubmit).toHaveBeenLastCalledWith(
      { opcionalTextoNum: "1222", obligatorioNum: 1 },
      expect.anything(),
    );
  });

  it("acepta coma y punto decimal en campos numéricos y no muestra NaN al limpiar", async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn();

    render(<TestForm onSubmit={onSubmit} />);

    const cantidad = screen.getByLabelText("Cantidad");
    await user.clear(cantidad);
    expect(cantidad).toHaveValue("");

    await user.type(cantidad, "12,5");
    await user.click(screen.getByRole("button", { name: "Enviar" }));
    expect(onSubmit).toHaveBeenLastCalledWith(
      { opcionalTextoNum: "", obligatorioNum: 12.5 },
      expect.anything(),
    );

    await user.clear(cantidad);
    await user.type(cantidad, "3.25");
    await user.click(screen.getByRole("button", { name: "Enviar" }));
    expect(onSubmit).toHaveBeenLastCalledWith(
      { opcionalTextoNum: "", obligatorioNum: 3.25 },
      expect.anything(),
    );
  });
});
