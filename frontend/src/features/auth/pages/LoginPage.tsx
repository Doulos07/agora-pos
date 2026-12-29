import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Button } from "@/shared/components/ui/button";
import { useLoginMutation } from "../hooks/useAuth";
import { loginSchema, type LoginFormValues } from "../schemas/login.schema";

export const LoginPage = () => {
  const navigate = useNavigate();
  const loginMutation = useLoginMutation();

  const form = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      email: "",
      password: "",
    },
  });

  const onSubmit = (values: LoginFormValues) => {
    loginMutation.mutate(values, {
      onSuccess: (data) => {
        toast.success(`Bienvenido, ${data.nombreCompleto}`);
        navigate("/", { replace: true });
      },
      onError: (error) => {
        handleFormApiError(error, form, {
          fields: Object.keys(loginSchema.shape),
          fallbackMessage: "No se pudo iniciar sesión. Intentá nuevamente.",
        });
      },
    });
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-muted/40 p-4">
      <section className="w-full max-w-sm rounded-xl border border-border bg-background p-6 shadow-sm">
        <header className="mb-6 flex flex-col gap-1">
          <h1 className="text-xl font-semibold tracking-tight text-foreground">
            Ágora POS
          </h1>
          <p className="text-sm text-muted-foreground">
            Ingresá con tu correo y contraseña para continuar.
          </p>
        </header>

        <form
          onSubmit={form.handleSubmit(onSubmit)}
          noValidate
          className="flex flex-col gap-4"
        >
          <SchemaFields schema={loginSchema} form={form} />

          <Button
            type="submit"
            size="lg"
            disabled={loginMutation.isPending}
            className="mt-2 w-full"
          >
            {loginMutation.isPending ? "Ingresando..." : "Iniciar sesión"}
          </Button>
        </form>
      </section>
    </main>
  );
};
