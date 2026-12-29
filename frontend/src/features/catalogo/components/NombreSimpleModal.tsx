import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  nombreSimpleSchema,
  type NombreSimpleFormValues,
} from "../schemas/catalogo.schema";
import type { CategoriaResponse, RubroResponse } from "../types/catalogo.types";

type SimpleEntity = CategoriaResponse | RubroResponse;

interface NombreSimpleModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  entity: SimpleEntity | null;
  loading: boolean;
  onSave: (nombre: string, onError: (error: unknown) => void) => void;
}

export const NombreSimpleModal = ({
  open,
  onOpenChange,
  title,
  entity,
  loading,
  onSave,
}: NombreSimpleModalProps) => {
  const form = useForm<NombreSimpleFormValues>({
    resolver: zodResolver(nombreSimpleSchema),
    values: { nombre: entity?.nombre ?? "" },
  });

  const onSubmit = (values: NombreSimpleFormValues) => {
    onSave(values.nombre, (error) => {
      handleFormApiError(error, form, {
        fields: Object.keys(nombreSimpleSchema.shape),
      });
    });
  };

  return (
    <Modal open={open} onOpenChange={onOpenChange} title={title} size="sm">
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={nombreSimpleSchema} form={form} />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel="Guardar"
          loading={loading}
        />
      </form>
    </Modal>
  );
};
