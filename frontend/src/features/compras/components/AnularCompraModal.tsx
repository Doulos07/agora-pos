import { zodResolver } from "@hookform/resolvers/zod";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { handleFormApiError } from "@/shared/api/apiError";
import { FormActions } from "@/shared/components/FormActions";
import { FormField } from "@/shared/components/FormField";
import { Textarea } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useAnularCompraMutation } from "../hooks/useCompras";
import {
  anularCompraSchema,
  type AnularCompraFormValues,
} from "../schemas/compras.schema";
import type { CompraResponse } from "../types/compras.types";

interface AnularCompraModalProps {
  compra: CompraResponse | null;
  onClose: () => void;
}

export const AnularCompraModal = ({
  compra,
  onClose,
}: AnularCompraModalProps) => {
  const anularMutation = useAnularCompraMutation();
  const form = useForm<AnularCompraFormValues>({
    resolver: zodResolver(anularCompraSchema),
    defaultValues: { motivo: "" },
  });

  const onSubmit = (values: AnularCompraFormValues) => {
    if (!compra) return;
    anularMutation.mutate(
      { id: compra.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Compra anulada correctamente");
          form.reset();
          onClose();
        },
        onError: (error) => handleFormApiError(error, form),
      },
    );
  };

  return (
    <Modal
      open={Boolean(compra)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={compra ? `Anular compra #${compra.id}` : "Anular compra"}
      description="Solo se pueden anular compras sin pagos (estado PENDIENTE, RN-COM-04)."
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        className="flex flex-col gap-4"
      >
        <FormField
          htmlFor="anular-compra-motivo"
          label="Motivo de anulación"
          error={form.formState.errors.motivo?.message}
        >
          <Textarea id="anular-compra-motivo" {...form.register("motivo")} />
        </FormField>
        <FormActions
          onCancel={onClose}
          submitLabel="Anular compra"
          loadingLabel="Anulando..."
          loading={anularMutation.isPending}
          destructive
        />
      </form>
    </Modal>
  );
};
