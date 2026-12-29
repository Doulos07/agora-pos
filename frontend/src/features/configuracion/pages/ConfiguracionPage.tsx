import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Button } from "@/shared/components/ui/button";
import {
  useConfiguracionQuery,
  useUpdateConfiguracionMutation,
} from "../hooks/useConfiguracion";
import {
  configuracionSchema,
  type ConfiguracionFormValues,
} from "../schemas/configuracion.schema";
import type {
  ConfiguracionLocalActualizarRequest,
  ConfiguracionLocalResponse,
} from "../types/configuracion.types";

const CONFIGURACION_PERMISSION = "configuracion:gestionar";

const toFormValues = (
  data: ConfiguracionLocalResponse,
): ConfiguracionFormValues => ({
  nombreFantasia: data.nombreFantasia,
  razonSocial: data.razonSocial ?? "",
  cuit: data.cuit ?? "",
  direccion: data.direccion ?? "",
  telefono: data.telefono ?? "",
  zonaHoraria: data.zonaHoraria,
  limiteCreditoDefault: data.limiteCreditoDefault,
  permiteStockNegativo: data.permiteStockNegativo,
});

const toRequestPayload = (
  values: ConfiguracionFormValues,
): ConfiguracionLocalActualizarRequest => ({
  nombreFantasia: values.nombreFantasia,
  razonSocial: values.razonSocial || null,
  cuit: values.cuit || null,
  direccion: values.direccion || null,
  telefono: values.telefono || null,
  zonaHoraria: values.zonaHoraria,
  limiteCreditoDefault: values.limiteCreditoDefault,
  permiteStockNegativo: values.permiteStockNegativo,
});

export const ConfiguracionPage = () => {
  const canManage = usePermission({ permission: CONFIGURACION_PERMISSION });
  const { data, isLoading, isError, error } = useConfiguracionQuery();
  const updateMutation = useUpdateConfiguracionMutation();

  const form = useForm<ConfiguracionFormValues>({
    resolver: zodResolver(configuracionSchema),
    values: data ? toFormValues(data) : undefined,
  });

  const onSubmit = (values: ConfiguracionFormValues) => {
    updateMutation.mutate(toRequestPayload(values), {
      onSuccess: () => {
        toast.success("Configuración guardada correctamente");
      },
      onError: (mutationError) => {
        handleFormApiError(mutationError, form, {
          fields: Object.keys(configuracionSchema.shape),
          fallbackMessage: "No se pudo guardar la configuración.",
        });
      },
    });
  };

  if (isLoading) {
    return (
      <div className="text-sm text-muted-foreground">
        Cargando configuración...
      </div>
    );
  }

  if (isError || !data) {
    return (
      <section className="flex flex-col gap-3 rounded-xl border border-border bg-background p-6">
        <p className="text-sm text-destructive">
          No se pudo cargar la configuración del local.
        </p>
        <Button
          variant="outline"
          size="sm"
          onClick={() => toastApiError(error)}
          className="self-start"
        >
          Ver detalle
        </Button>
      </section>
    );
  }

  return (
    <section className="mx-auto flex w-full max-w-2xl flex-col gap-6">
      <header className="flex flex-col gap-1">
        <h1 className="text-2xl font-semibold tracking-tight text-foreground">
          Configuración del local
        </h1>
        <p className="text-sm text-muted-foreground">
          {canManage
            ? "Modificá los datos del comercio y guardá los cambios cuando termines."
            : "Tenés acceso de solo lectura a la configuración del local."}
        </p>
      </header>

      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-6 rounded-xl border border-border bg-background p-6 shadow-sm"
      >
        <fieldset disabled={!canManage || updateMutation.isPending}>
          <SchemaFields
            schema={configuracionSchema}
            form={form}
            className="grid grid-cols-1 gap-4 md:grid-cols-2 [&>*:last-child]:md:col-span-2"
          />
        </fieldset>

        {canManage && (
          <div className="flex items-center justify-end gap-2 border-t border-border pt-4">
            <Button
              type="button"
              variant="outline"
              disabled={!form.formState.isDirty || updateMutation.isPending}
              onClick={() => form.reset(toFormValues(data))}
            >
              Descartar
            </Button>
            <Button
              type="submit"
              disabled={!form.formState.isDirty || updateMutation.isPending}
            >
              {updateMutation.isPending ? "Guardando..." : "Guardar cambios"}
            </Button>
          </div>
        )}
      </form>
    </section>
  );
};
