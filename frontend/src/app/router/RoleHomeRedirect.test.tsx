import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { Route, Routes } from "react-router";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { RoleHomeRedirect } from "./RoleHomeRedirect";

const API = "http://localhost:3000/api";

describe("RoleHomeRedirect", () => {
  it("redirige a VENDEDOR hacia /pos aunque tenga productos:ver", async () => {
    tokenStorage.setTokens("access-token", "refresh-token");
    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 2,
          nombreCompleto: "Vendedor Ágora",
          email: "vendedor@agora.local",
          activo: true,
          roles: ["VENDEDOR"],
          permisos: [
            "cajas:operar",
            "clientes:cobrar",
            "productos:ver",
            "ventas:crear",
            "ventas:ver",
          ],
        }),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route path="/" element={<RoleHomeRedirect />} />
        <Route path="/pos" element={<div>Pantalla POS</div>} />
        <Route path="/admin" element={<div>Pantalla Admin</div>} />
      </Routes>,
      { route: "/" },
    );

    expect(await screen.findByText("Pantalla POS")).toBeInTheDocument();
  });

  it("redirige a SUPERVISOR hacia /admin", async () => {
    tokenStorage.setTokens("access-token", "refresh-token");
    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 3,
          nombreCompleto: "Supervisor Ágora",
          email: "supervisor@agora.local",
          activo: true,
          roles: ["SUPERVISOR"],
          permisos: [
            "cajas:auditar",
            "cajas:operar",
            "productos:gestionar",
            "productos:ver",
            "ventas:crear",
          ],
        }),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route path="/" element={<RoleHomeRedirect />} />
        <Route path="/pos" element={<div>Pantalla POS</div>} />
        <Route path="/admin" element={<div>Pantalla Admin</div>} />
      </Routes>,
      { route: "/" },
    );

    expect(await screen.findByText("Pantalla Admin")).toBeInTheDocument();
  });
});
