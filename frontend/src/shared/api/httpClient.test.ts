import { http, HttpResponse } from "msw";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { server } from "@/test/server";
import { httpClient, setOnSessionExpired } from "./httpClient";
import { tokenStorage } from "./tokenStorage";

const API = "http://localhost:3000/api";

describe("httpClient interceptor y mutex de refresh token (RN-SEG-06)", () => {
  beforeEach(() => {
    tokenStorage.clear();
    setOnSessionExpired(() => {});
  });

  it("serializa múltiples 401 concurrentes en un solo POST /auth/refresh", async () => {
    tokenStorage.setTokens("expired-access", "valid-refresh");

    let refreshCalls = 0;

    server.use(
      http.get(`${API}/protected-1`, ({ request }) => {
        if (request.headers.get("authorization") === "Bearer fresh-access") {
          return HttpResponse.json({ ok: 1 });
        }
        return HttpResponse.json({ status: 401 }, { status: 401 });
      }),
      http.get(`${API}/protected-2`, ({ request }) => {
        if (request.headers.get("authorization") === "Bearer fresh-access") {
          return HttpResponse.json({ ok: 2 });
        }
        return HttpResponse.json({ status: 401 }, { status: 401 });
      }),
      http.post(`${API}/auth/refresh`, async () => {
        refreshCalls += 1;
        return HttpResponse.json({
          accessToken: "fresh-access",
          refreshToken: "fresh-refresh",
        });
      }),
    );

    const [res1, res2] = await Promise.all([
      httpClient.get("/protected-1"),
      httpClient.get("/protected-2"),
    ]);

    expect(refreshCalls).toBe(1);
    expect(res1.data).toEqual({ ok: 1 });
    expect(res2.data).toEqual({ ok: 2 });
    expect(tokenStorage.getAccessToken()).toBe("fresh-access");
    expect(tokenStorage.getRefreshToken()).toBe("fresh-refresh");
  });

  it("no intenta refrescar en /auth/login ante un 401", async () => {
    let refreshCalls = 0;

    server.use(
      http.post(`${API}/auth/login`, () =>
        HttpResponse.json(
          {
            timestamp: "2026-12-29T00:00:00Z",
            status: 401,
            error: "Unauthorized",
            message: "Credenciales inválidas",
            path: "/api/auth/login",
          },
          { status: 401 },
        ),
      ),
      http.post(`${API}/auth/refresh`, () => {
        refreshCalls += 1;
        return HttpResponse.json({});
      }),
    );

    await expect(
      httpClient.post("/auth/login", { email: "a@b.com", password: "bad" }),
    ).rejects.toThrow();

    expect(refreshCalls).toBe(0);
  });

  it("limpia tokens y llama onSessionExpired si /auth/refresh responde 401", async () => {
    tokenStorage.setTokens("expired-access", "revoked-refresh");
    const onExpired = vi.fn();
    setOnSessionExpired(onExpired);

    server.use(
      http.get(`${API}/recurso`, () =>
        HttpResponse.json({ status: 401 }, { status: 401 }),
      ),
      http.post(`${API}/auth/refresh`, () =>
        HttpResponse.json({ status: 401 }, { status: 401 }),
      ),
    );

    await expect(httpClient.get("/recurso")).rejects.toThrow();

    expect(tokenStorage.getAccessToken()).toBeNull();
    expect(tokenStorage.getRefreshToken()).toBeNull();
    expect(onExpired).toHaveBeenCalledTimes(1);
  });
});
