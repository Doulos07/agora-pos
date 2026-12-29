import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearProveedorMutation,
  useEditarProveedorMutation,
} from "../hooks/useProveedores";
import {
  proveedorSchema,
  type ProveedorFormValues,
} from "../schemas/proveedores.schema";
import type { ProveedorResponse } from "../types/proveedores.types";

interface ProveedorModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  proveedor: ProveedorResponse | null;
}

export const ProveedorModal = ({
  open,
  onOpenChange,
  proveedor,
}: ProveedorModalProps) => {
  const crearMutation = useCrearProveedorMutation();
  const editarMutation = useEditarProveedorMutation();
  const isEditing = Boolean(proveedor);

  const form = useForm<ProveedorFormValues>({
    resolver: zodResolver(proveedorSchema),
    values: proveedor
      ? {
          razonSocial: proveedor.razonSocial,
          nombreFantasia: proveedor.nombreFantasia ?? "",
          cuit: proveedor.cuit ?? "",
          telefono: proveedor.telefono,
          telefonoOpcional: proveedor.telefonoOpcional ?? "",
        }
      : {
          razonSocial: "",
          nombreFantasia: "",
          cuit: "",
          telefono: "",
          telefonoOpcional: "",
        },
  });

  const onSubmit = (values: ProveedorFormValues) => {
    const payload = {
      razonSocial: values.razonSocial,
      nombreFantasia: values.nombreFantasia || null,
      cuit: values.cuit || null,
      telefono: values.telefono,
      telefonoOpcional: values.telefonoOpcional || null,
    };

    const opts = {
      onSuccess: () => {
        toast.success(isEditing ? "Proveedor actualizado" : "Proveedor creado");
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(proveedorSchema.shape),
        });
      },
    };

    if (proveedor) {
      editarMutation.mutate({ id: proveedor.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar proveedor" : "Nuevo proveedor"}
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={proveedorSchema} form={form} />
        <FormActions
          onCancel={() => onOpenChange(false)}
          submitLabel={isEditing ? "Guardar cambios" : "Crear proveedor"}
          loading={crearMutation.isPending || editarMutation.isPending}
        />
      </form>
    </Modal>
  );
};
