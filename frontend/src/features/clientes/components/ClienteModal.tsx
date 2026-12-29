import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearClienteMutation,
  useEditarClienteMutation,
} from "../hooks/useClientes";
import { clienteSchema, type ClienteFormValues } from "../schemas/clientes.schema";
import type { ClienteResponse } from "../types/clientes.types";

interface ClienteModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  cliente: ClienteResponse | null;
  limiteDefault: number;
}

export const ClienteModal = ({
  open,
  onOpenChange,
  cliente,
  limiteDefault,
}: ClienteModalProps) => {
  const crearMutation = useCrearClienteMutation();
  const editarMutation = useEditarClienteMutation();
  const isEditing = Boolean(cliente);

  const form = useForm<ClienteFormValues>({
    resolver: zodResolver(clienteSchema),
    values: cliente
      ? {
          dni: cliente.dni,
          nombreCompleto: cliente.nombreCompleto,
          telefono: cliente.telefono ?? "",
          telefonoOpcional: cliente.telefonoOpcional ?? "",
          limiteCredito: cliente.limiteCredito,
        }
      : {
          dni: "",
          nombreCompleto: "",
          telefono: "",
          telefonoOpcional: "",
          limiteCredito: limiteDefault,
        },
  });

  const onSubmit = (values: ClienteFormValues) => {
    const payload = {
      dni: values.dni,
      nombreCompleto: values.nombreCompleto,
      telefono: values.telefono || null,
      telefonoOpcional: values.telefonoOpcional || null,
      limiteCredito: values.limiteCredito,
    };

    const opts = {
      onSuccess: () => {
        toast.success(isEditing ? "Cliente actualizado" : "Cliente creado");
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(clienteSchema.shape),
        });
      },
    };

    if (cliente) {
      editarMutation.mutate({ id: cliente.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar cliente" : "Nuevo cliente"}
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={clienteSchema} form={form} />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear cliente"}
          loading={crearMutation.isPending || editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
