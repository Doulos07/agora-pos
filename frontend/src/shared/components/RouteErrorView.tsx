import { AlertTriangle, RefreshCw } from "lucide-react";
import { isRouteErrorResponse, useRouteError } from "react-router";
import { Button } from "@/shared/components/ui/button";

const isChunkLoadError = (error: unknown): boolean => {
  if (!(error instanceof Error)) return false;
  const text = `${error.name} ${error.message}`;
  return (
    text.includes("Failed to fetch dynamically imported module") ||
    text.includes("Importing a module script failed") ||
    text.includes("Loading chunk") ||
    text.includes("ChunkLoadError")
  );
};

export const RouteErrorView = () => {
  const error = useRouteError();
  const chunkError = isChunkLoadError(error);

  let title = "Ocurrió un error inesperado";
  let description =
    "No se pudo mostrar esta pantalla. Podés recargar o volver al inicio.";

  if (chunkError) {
    title = "Se actualizó la aplicación";
    description =
      "No se pudo cargar este módulo porque hay una nueva versión disponible o falló la red. Recargá la página para continuar.";
  } else if (isRouteErrorResponse(error)) {
    title = `Error ${error.status}`;
    description = error.statusText || description;
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
      <section className="flex w-full max-w-md flex-col items-center gap-4 rounded-xl border border-border bg-card p-6 text-center shadow-sm">
        <div className="flex size-12 items-center justify-center rounded-full bg-destructive/10 text-destructive">
          <AlertTriangle className="size-6" aria-hidden="true" />
        </div>
        <div className="space-y-1">
          <h1 className="text-lg font-semibold tracking-tight">{title}</h1>
          <p className="text-sm text-muted-foreground">{description}</p>
        </div>
        <div className="flex flex-wrap items-center justify-center gap-2 pt-1">
          <Button onClick={() => window.location.reload()}>
            <RefreshCw />
            Recargar página
          </Button>
          <Button
            variant="outline"
            onClick={() => window.location.assign("/")}
          >
            Volver al inicio
          </Button>
        </div>
      </section>
    </main>
  );
};
