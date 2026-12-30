import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { Route, Routes } from "react-router";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { AdminLayout } from "./AdminLayout";

const API = "http://localhost:3000/api";

describe("AdminLayout sidebar accordion", () => {
  it("abre solo el grupo de la ruta activa y cierra el anterior al expandir otro", async () => {
    const user = userEvent.setup();
    tokenStorage.setTokens("access-token", "refresh-token");

    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 1,
          nombreCompleto: "Admin",
          email: "admin@agora.local",
          activo: true,
          roles: ["SUPERADMIN"],
          permisos: [
            "ventas:ver",
            "ventas:crear",
            "productos:ver",
            "productos:gestionar",
            "contabilidad:gestionar",
          ],
        }),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="productos" element={<div>Productos</div>} />
        </Route>
      </Routes>,
      { route: "/admin/productos" },
    );

    expect(await screen.findByRole("link", { name: "Productos" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Plan de cuentas" })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Contabilidad" }));

    expect(screen.getByRole("link", { name: "Plan de cuentas" })).toBeInTheDocument();
    expect(screen.queryByRole("link", { name: "Productos" })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Contabilidad" }));
    expect(screen.queryByRole("link", { name: "Plan de cuentas" })).not.toBeInTheDocument();
  });
});
