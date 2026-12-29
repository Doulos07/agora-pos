import { screen } from "@testing-library/react";
import { http, HttpResponse } from "msw";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { Can } from "./Can";

const API = "http://localhost:3000/api";

describe("Can (RBAC)", () => {
  it("muestra contenido cuando el usuario tiene el permiso o rol requerido", async () => {
    tokenStorage.setTokens("access-token", "refresh-token");

    server.use(
      http.get(`${API}/auth/me`, () =>
        HttpResponse.json({
          id: 1,
          nombreCompleto: "Super Admin",
          email: "admin@agora.com",
          activo: true,
          roles: ["SUPERADMIN"],
          permisos: ["ventas:crear", "cajas:operar"],
        }),
      ),
    );

    renderWithProviders(
      <div>
        <Can permission="ventas:crear">
          <span>Puede vender</span>
        </Can>
        <Can role="SUPERADMIN">
          <span>Es superadmin</span>
        </Can>
        <Can anyPermission={["contabilidad:gestionar", "cajas:operar"]}>
          <span>Acceso multi-permiso</span>
        </Can>
        <Can permission="auditoria:ver" fallback={<span>Sin auditoría</span>}>
          <span>Ver auditoría</span>
        </Can>
      </div>,
    );

    expect(await screen.findByText("Puede vender")).toBeInTheDocument();
    expect(screen.getByText("Es superadmin")).toBeInTheDocument();
    expect(screen.getByText("Acceso multi-permiso")).toBeInTheDocument();
    expect(screen.queryByText("Ver auditoría")).not.toBeInTheDocument();
    expect(screen.getByText("Sin auditoría")).toBeInTheDocument();
  });
});
