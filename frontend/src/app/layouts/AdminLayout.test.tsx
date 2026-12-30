import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { http, HttpResponse } from "msw";
import { Route, Routes } from "react-router";
import { afterEach, describe, expect, it } from "vitest";
import { tokenStorage } from "@/shared/api/tokenStorage";
import { renderWithProviders } from "@/test/renderWithProviders";
import { server } from "@/test/server";
import { AdminLayout } from "./AdminLayout";

const API = "http://localhost:3000/api";

const setupBaseHandlers = () => {
  server.use(
    http.get(`${API}/auth/me`, () =>
      HttpResponse.json({
        id: 1,
        nombreCompleto: "Admin Ágora",
        email: "admin@agora.local",
        activo: true,
        roles: ["SUPERADMIN"],
        permisos: [
          "ventas:ver",
          "ventas:crear",
          "cajas:operar",
          "productos:ver",
          "productos:gestionar",
          "contabilidad:gestionar",
        ],
      }),
    ),
    http.get(`${API}/configuracion`, () =>
      HttpResponse.json({
        id: 1,
        nombreFantasia: "Mi Comercio",
        razonSocial: null,
        cuit: null,
        direccion: null,
        telefono: null,
        zonaHoraria: "America/Argentina/Buenos_Aires",
        limiteCreditoDefault: 10000,
        permiteStockNegativo: false,
      }),
    ),
    http.get(`${API}/sesiones-caja/activa`, () =>
      HttpResponse.json({
        id: 7,
        cajaId: 1,
        cajaNombre: "Caja 1",
        usuarioApertura: "Admin Ágora",
        montoInicial: 5000,
        efectivoDeclarado: null,
        estado: "ABIERTA",
        fechaApertura: "2026-12-30T12:00:00Z",
        fechaCierre: null,
      }),
    ),
    http.get(`${API}/productos/reposicion`, () =>
      HttpResponse.json([
        { id: 1, nombre: "Yerba" },
        { id: 2, nombre: "Azúcar" },
      ]),
    ),
  );
};

describe("AdminLayout (sidebar, topbar y Ctrl+K)", () => {
  afterEach(() => {
    window.localStorage.clear();
    document.documentElement.classList.remove("dark");
  });

  it("muestra marca, breadcrumb, turno activo, alerta de stock, acordeón y modo oscuro", async () => {
    const user = userEvent.setup();
    tokenStorage.setTokens("access-token", "refresh-token");
    setupBaseHandlers();

    renderWithProviders(
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="productos" element={<div>Vista Productos</div>} />
          <Route
            path="contabilidad/plan-cuentas"
            element={<div>Vista Plan</div>}
          />
        </Route>
      </Routes>,
      { route: "/admin/productos" },
    );

    expect(await screen.findByText("Mi Comercio")).toBeInTheDocument();
    expect(await screen.findByText("Caja 1")).toBeInTheDocument();
    expect(
      await screen.findByRole("link", { name: "2 productos en reposición" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("navigation", { name: "Ubicación actual" }),
    ).toHaveTextContent("Catálogo y Stock");

    // Acordeón
    expect(screen.getByRole("link", { name: "Productos" })).toBeInTheDocument();
    expect(
      screen.queryByRole("link", { name: "Plan de cuentas" }),
    ).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Contabilidad" }));
    expect(
      screen.getByRole("link", { name: "Plan de cuentas" }),
    ).toBeInTheDocument();
    expect(
      screen.queryByRole("link", { name: "Productos" }),
    ).not.toBeInTheDocument();

    // Toggle tema oscuro
    await user.click(
      screen.getByRole("button", { name: "Cambiar a modo oscuro" }),
    );
    expect(document.documentElement.classList.contains("dark")).toBe(true);
    expect(window.localStorage.getItem("agora-theme")).toBe("dark");

    // Paleta rápida Ctrl+K
    await user.click(screen.getByRole("button", { name: "Buscar sección" }));
    const searchInput = await screen.findByPlaceholderText(
      "Buscar pantalla o módulo...",
    );
    await user.type(searchInput, "plan de cuentas");
    await user.keyboard("{Enter}");
    expect(await screen.findByText("Vista Plan")).toBeInTheDocument();

    // Menú de usuario
    await user.click(screen.getByRole("button", { name: /Admin Ágora/i }));
    expect(
      await screen.findByRole("menuitem", { name: "Cerrar sesión" }),
    ).toBeInTheDocument();
  });

  it("permite contraer el sidebar en desktop y lo recuerda en localStorage", async () => {
    const user = userEvent.setup();
    tokenStorage.setTokens("access-token", "refresh-token");
    setupBaseHandlers();

    renderWithProviders(
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="productos" element={<div>Vista Productos</div>} />
        </Route>
      </Routes>,
      { route: "/admin/productos" },
    );

    await screen.findByText("Mi Comercio");
    await user.click(
      screen.getByRole("button", { name: "Contraer menú lateral" }),
    );

    expect(window.localStorage.getItem("agora-sidebar-collapsed")).toBe("true");
    expect(
      screen.getByRole("button", { name: "Expandir menú lateral" }),
    ).toBeInTheDocument();
  });

  it("no secuestra la caja de otra PC si no está vinculada, y sí la muestra al vincularla", async () => {
    tokenStorage.setTokens("access-token", "refresh-token");
    setupBaseHandlers();
    server.use(
      http.get(`${API}/sesiones-caja/activa`, () =>
        HttpResponse.json({ message: "Sin sesión" }, { status: 404 }),
      ),
      http.get(`${API}/sesiones-caja/abiertas`, () =>
        HttpResponse.json([
          {
            id: 7,
            cajaId: 1,
            cajaNombre: "Caja 1",
            usuarioApertura: "Admin Ágora",
            montoInicial: 5000,
            efectivoDeclarado: null,
            estado: "ABIERTA",
            fechaApertura: "2026-12-30T12:00:00Z",
            fechaCierre: null,
          },
        ]),
      ),
    );

    const { unmount } = renderWithProviders(
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="productos" element={<div>Vista Productos</div>} />
        </Route>
      </Routes>,
      { route: "/admin/productos" },
    );

    expect(await screen.findByText(/Sin turno/i)).toBeInTheDocument();
    expect(screen.queryByText("Caja 1")).not.toBeInTheDocument();
    unmount();

    // Si esta misma PC abrió o vinculó Caja 1, sí la reconoce automáticamente
    window.localStorage.setItem("agora_pos_caja_id", "1");
    renderWithProviders(
      <Routes>
        <Route path="/admin" element={<AdminLayout />}>
          <Route path="productos" element={<div>Vista Productos</div>} />
        </Route>
      </Routes>,
      { route: "/admin/productos" },
    );

    expect(await screen.findByText("Caja 1")).toBeInTheDocument();
    expect(screen.queryByText(/Sin turno/i)).not.toBeInTheDocument();
  });
});
