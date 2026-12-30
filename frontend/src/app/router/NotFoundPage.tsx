import { FileQuestion } from "lucide-react";
import { Link } from "react-router";
import { Button } from "@/shared/components/ui/button";

export const NotFoundPage = () => (
  <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
    <section className="flex w-full max-w-md flex-col items-center gap-4 rounded-xl border border-border bg-card p-6 text-center shadow-sm">
      <div className="flex size-12 items-center justify-center rounded-full bg-muted text-muted-foreground">
        <FileQuestion className="size-6" aria-hidden="true" />
      </div>
      <div className="space-y-1">
        <p className="font-mono text-xs font-medium text-muted-foreground">
          Error 404
        </p>
        <h1 className="text-lg font-semibold tracking-tight">
          Página no encontrada
        </h1>
        <p className="text-sm text-muted-foreground">
          La dirección que buscaste no existe o fue movida.
        </p>
      </div>
      <Button render={<Link to="/" />} nativeButton={false}>
        Ir al inicio
      </Button>
    </section>
  </main>
);
