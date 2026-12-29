import { Button } from "@/shared/components/ui/button";

interface FormActionsProps {
  onCancel?: () => void;
  cancelLabel?: string;
  submitLabel: string;
  loadingLabel?: string;
  loading?: boolean;
  submitDisabled?: boolean;
  destructive?: boolean;
}

export const FormActions = ({
  onCancel,
  cancelLabel = "Cancelar",
  submitLabel,
  loadingLabel = "Guardando...",
  loading = false,
  submitDisabled = false,
  destructive = false,
}: FormActionsProps) => (
  <div className="flex items-center justify-end gap-2 border-t border-border pt-4">
    {onCancel && (
      <Button type="button" variant="outline" onClick={onCancel}>
        {cancelLabel}
      </Button>
    )}
    <Button
      type="submit"
      variant={destructive ? "destructive" : "default"}
      disabled={loading || submitDisabled}
    >
      {loading ? loadingLabel : submitLabel}
    </Button>
  </div>
);
