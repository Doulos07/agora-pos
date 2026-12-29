import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { Route, Routes } from "react-router";
import { describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { LoginPage } from "./LoginPage";

const API = "http://localhost:3000/api";

describe("LoginPage", () => {
  it("inicia sesión y guarda los tokens al recibir 200", async () => {
    const user = userEvent.setup();

    server.use(
      http.post(`${API}/auth/login`, () =>
        HttpResponse.json({
          accessToken: "jwt-access",
          refreshToken: "jwt-refresh",
          tokenType: "Bearer",
          usuarioId: 1,
          nombreCompleto: "Ana Admin",
          email: "ana@agora.com",
          roles: ["SUPERADMIN"],
        }),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/" element={<div>Inicio cargado</div>} />
      </Routes>,
      { route: "/login" },
    );

    await user.type(
      screen.getByLabelText("Correo electrónico"),
      "ana@agora.com",
    );
    await user.type(screen.getByLabelText("Contraseña"), "secreto123");
    await user.click(screen.getByRole("button", { name: "Iniciar sesión" }));

    await waitFor(() => {
      expect(screen.getByText("Inicio cargado")).toBeInTheDocument();
    });
    expect(tokenStorage.getAccessToken()).toBe("jwt-access");
    expect(tokenStorage.getRefreshToken()).toBe("jwt-refresh");
  });

  it("mapea fieldErrors del backend (400) sin perder el correo ingresado", async () => {
    const user = userEvent.setup();

    server.use(
      http.post(`${API}/auth/login`, () =>
        HttpResponse.json(
          {
            timestamp: "2026-12-29T00:00:00Z",
            status: 400,
            error: "Bad Request",
            message: "Error de validación",
            path: "/api/auth/login",
            fieldErrors: {
              password: "La contraseña es inválida desde el servidor",
            },
          },
          { status: 400 },
        ),
      ),
    );

    renderWithProviders(<LoginPage />, { route: "/login" });

    const emailInput = screen.getByLabelText("Correo electrónico");
    await user.type(emailInput, "ana@agora.com");
    await user.type(screen.getByLabelText("Contraseña"), "1234");
    await user.click(screen.getByRole("button", { name: "Iniciar sesión" }));

    expect(
      await screen.findByText("La contraseña es inválida desde el servidor"),
    ).toBeInTheDocument();
    expect(emailInput).toHaveValue("ana@agora.com");
  });
});
