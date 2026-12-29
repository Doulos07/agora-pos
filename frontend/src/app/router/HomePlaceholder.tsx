import { useMeQuery } from "@/features/auth";

export const HomePlaceholder = () => {
  const { data: usuario } = useMeQuery();

  return (
    <section className="flex flex-col gap-2">
      <h1 className="text-2xl font-semibold tracking-tight text-foreground">
        Panel principal
      </h1>
      <p className="text-sm text-muted-foreground">
        Sesión iniciada como{" "}
        <span className="font-medium text-foreground">
          {usuario?.nombreCompleto ?? usuario?.email}
        </span>
        . A medida que sumemos módulos, los accesos aparecerán en el menú
        lateral según tus permisos.
      </p>
    </section>
  );
};
