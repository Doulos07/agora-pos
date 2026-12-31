import { useId } from "react";
import { cn } from "cn";
import {
  Controller,
  type FieldValues,
  type Path,
  type UseFormReturn,
} from "react-hook-form";
import { z } from "zod";
import { DecimalInput } from "@/shared/components/DecimalInput";
import {
  formFieldRegistry,
  type SelectOption,
} from "@/shared/schemas/formRegistry";

interface SchemaFieldsProps<TSchema extends z.ZodObject<z.ZodRawShape>> {
  /** Schema de Zod cuyos campos están registrados en `formFieldRegistry`. */
  schema: TSchema;
  /** Instancia de React Hook Form creada con `zodResolver(schema)`. */
  form: UseFormReturn<z.infer<TSchema> & FieldValues>;
  /**
   * Opciones dinámicas cargadas desde el backend (TanStack Query).
   * Evita guardar server state dentro del schema de Zod.
   */
  dynamicOptions?: Partial<
    Record<keyof z.infer<TSchema>, readonly SelectOption[]>
  >;
  className?: string;
}

const fieldControlClassName =
  "w-full rounded-lg border border-input bg-background px-3 py-2 text-sm text-foreground transition-colors outline-none placeholder:text-muted-foreground focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50 aria-invalid:border-destructive aria-invalid:ring-3 aria-invalid:ring-destructive/20";

/**
 * Extrae el mensaje de error de `formState.errors` de forma segura
 * sin depender de `any`.
 */
const getErrorMessage = (
  errors: FieldValues,
  name: string,
): string | undefined => {
  const fieldError = errors[name] as { message?: unknown } | undefined;
  return typeof fieldError?.message === "string"
    ? fieldError.message
    : undefined;
};

/**
 * Determina si un schema Zod espera un `number` (desenvuelve optional/nullable/default).
 * Evita pasar `valueAsNumber: true` a campos opcionales declarados como `z.string()`
 * (ej. PLU o precio especial), que de otro modo entregaban `NaN` o `number` a Zod.
 */
const expectsNumberSchema = (fieldSchema: z.ZodType): boolean => {
  let current: z.ZodType = fieldSchema;
  while (
    current instanceof z.ZodOptional ||
    current instanceof z.ZodNullable ||
    current instanceof z.ZodDefault
  ) {
    current = current.unwrap() as z.ZodType;
  }
  return current instanceof z.ZodNumber;
};

/**
 * Renderiza automáticamente los campos de un formulario a partir de un `z.object(...)`
 * cuyos campos tienen metadata registrada en `formFieldRegistry`.
 *
 * Cómo funciona:
 * 1. Recorre `Object.entries(schema.shape)` en el orden en que se definieron.
 * 2. Busca la metadata (`label`, `control`, `placeholder`, etc.) en `formFieldRegistry`.
 *    Si un campo no está registrado, lo omite (útil para campos ocultos o custom).
 * 3. Separa `id` del DOM y `name` del payload:
 *    - `id` / `htmlFor` se generan con `useId()` para evitar colisiones si el mismo
 *      formulario aparece dos veces (ej. página + modal), salvo que `meta.id` lo pise.
 *    - `name` sale directo de la clave del `z.object`, que es la misma que usa
 *      React Hook Form en `register(name)`, la que viaja en el JSON al backend y la
 *      que coincide 1 a 1 con `fieldErrors` en errores `400`.
 * 4. Para `select`, `multiselect` y `list`, prioriza `dynamicOptions[name]` y usa
 *    `meta.options` como fallback para opciones estáticas.
 */
export const SchemaFields = <TSchema extends z.ZodObject<z.ZodRawShape>>({
  schema,
  form,
  dynamicOptions,
  className,
}: SchemaFieldsProps<TSchema>) => {
  // Prefijo único por instancia del formulario para vincular <label htmlFor> e <input id>.
  const formId = useId();
  const entries = Object.entries(schema.shape) as Array<
    [Path<z.infer<TSchema> & FieldValues>, z.ZodType]
  >;

  return (
    <div className={cn("flex flex-col gap-4", className)}>
      {entries.map(([name, fieldSchema]) => {
        const meta = formFieldRegistry.get(fieldSchema);
        if (!meta) return null;

        const fieldKey = String(name);
        const fieldId = meta.id ?? `${formId}-${fieldKey}`;
        const descriptionId = meta.description
          ? `${fieldId}-description`
          : undefined;
        const error = getErrorMessage(form.formState.errors, fieldKey);
        const errorId = error ? `${fieldId}-error` : undefined;
        const describedBy =
          [descriptionId, errorId].filter(Boolean).join(" ") || undefined;

        // Solo convertimos a number cuando el schema Zod realmente espera un number;
        // los campos opcionales modelados como z.string() conservan "" o texto numérico.
        const isNumberInput =
          meta.control === "input" && meta.inputType === "number";
        const useValueAsNumber =
          isNumberInput && expectsNumberSchema(fieldSchema);

        // `register(name)` inyecta `name`, `ref`, `onChange` y `onBlur` de React Hook Form.
        // Los campos numéricos se renderizan vía `Controller` + `DecimalInput` para aceptar `.` y `,`.
        const fieldProps = isNumberInput ? undefined : form.register(name);

        // Los controles booleanos ponen el checkbox/switch al lado de su etiqueta.
        if (meta.control === "checkbox" || meta.control === "switch") {
          return (
            <div key={fieldKey} className="flex flex-col gap-1">
              <label
                htmlFor={fieldId}
                className="flex cursor-pointer items-center gap-2 text-sm font-medium text-foreground"
              >
                <input
                  id={fieldId}
                  type="checkbox"
                  role={meta.control === "switch" ? "switch" : undefined}
                  aria-invalid={Boolean(error)}
                  aria-describedby={describedBy}
                  className="size-4 rounded border border-input accent-primary focus-visible:ring-3 focus-visible:ring-ring/50"
                  {...fieldProps}
                />
                <span>{meta.label}</span>
              </label>
              {meta.description && (
                <p id={descriptionId} className="text-xs text-muted-foreground">
                  {meta.description}
                </p>
              )}
              {error && (
                <p id={errorId} className="text-xs text-destructive">
                  {error}
                </p>
              )}
            </div>
          );
        }

        // Opciones dinámicas (del backend) tienen prioridad sobre las estáticas del schema.
        const options =
          meta.control === "select" ||
          meta.control === "multiselect" ||
          meta.control === "list"
            ? (dynamicOptions?.[name as keyof z.infer<TSchema>] ??
              meta.options ??
              [])
            : [];

        return (
          <div key={fieldKey} className="flex flex-col gap-1.5">
            <label
              htmlFor={fieldId}
              className="text-sm font-medium text-foreground"
            >
              {meta.label}
            </label>

            {meta.control === "textarea" ? (
              <textarea
                id={fieldId}
                placeholder={meta.placeholder}
                rows={meta.rows ?? 3}
                maxLength={meta.maxLength}
                aria-invalid={Boolean(error)}
                aria-describedby={describedBy}
                className={cn(fieldControlClassName, "resize-y")}
                {...fieldProps}
              />
            ) : meta.control === "select" ? (
              <select
                id={fieldId}
                aria-invalid={Boolean(error)}
                aria-describedby={describedBy}
                className={fieldControlClassName}
                {...fieldProps}
              >
                {meta.placeholder && (
                  <option value="">{meta.placeholder}</option>
                )}
                {options.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            ) : meta.control === "multiselect" || meta.control === "list" ? (
              <select
                id={fieldId}
                multiple
                aria-invalid={Boolean(error)}
                aria-describedby={describedBy}
                className={cn(fieldControlClassName, "min-h-24")}
                {...fieldProps}
              >
                {options.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            ) : meta.control === "input" && isNumberInput ? (
              <Controller
                control={form.control}
                name={name}
                render={({ field }) => (
                  <DecimalInput
                    id={fieldId}
                    name={field.name}
                    ref={field.ref}
                    value={
                      typeof field.value === "number" ||
                      typeof field.value === "string"
                        ? field.value
                        : ""
                    }
                    onValueChange={(num, normalized) => {
                      if (useValueAsNumber) {
                        field.onChange(num ?? Number.NaN);
                      } else {
                        field.onChange(normalized);
                      }
                    }}
                    onBlur={field.onBlur}
                    placeholder={meta.placeholder}
                    autoComplete={meta.autoComplete}
                    aria-invalid={Boolean(error)}
                    aria-describedby={describedBy}
                    className={fieldControlClassName}
                  />
                )}
              />
            ) : meta.control === "input" ? (
              <input
                id={fieldId}
                type={meta.inputType ?? "text"}
                step={isNumberInput ? "any" : undefined}
                placeholder={meta.placeholder}
                autoComplete={meta.autoComplete}
                aria-invalid={Boolean(error)}
                aria-describedby={describedBy}
                className={fieldControlClassName}
                {...fieldProps}
              />
            ) : null}

            {meta.description && (
              <p id={descriptionId} className="text-xs text-muted-foreground">
                {meta.description}
              </p>
            )}
            {error && (
              <p id={errorId} className="text-xs text-destructive">
                {error}
              </p>
            )}
          </div>
        );
      })}
    </div>
  );
};
