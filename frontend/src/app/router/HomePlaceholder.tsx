import { useNavigate } from "react-router";
import { useLogoutMutation, useMeQuery } from "@/features/auth";
import { Button } from "@/shared/components/ui/button";

export const HomePlaceholder = () => {
  const navigate = useNavigate();
  const { data: usuario } = useMeQuery();
  const logoutMutation = useLogoutMutation();

  const handleLogout = () => {
    logoutMutation.mutate(undefined, {
      onSettled: () => {
        navigate("/login", { replace: true });
      },
    });
  };

  return (
    <main className="flex min-h-screen flex-col items-center justify-center gap-4 bg-muted/40 p-4">
      <div className="flex w-full max-w-md flex-col gap-3 rounded-xl border border-border bg-background p-6 shadow-sm">
        <h1 className="text-xl font-semibold text-foreground">Ágora POS</h1>
        <p className="text-sm text-muted-foreground">
          Sesión iniciada como{" "}
          <span className="font-medium text-foreground">
            {usuario?.nombreCompleto ?? usuario?.email}
          </span>
        </p>
        <Button
          variant="outline"
          disabled={logoutMutation.isPending}
          onClick={handleLogout}
          className="self-start"
        >
          {logoutMutation.isPending ? "Cerrando sesión..." : "Cerrar sesión"}
        </Button>
      </div>
    </main>
  );
};
