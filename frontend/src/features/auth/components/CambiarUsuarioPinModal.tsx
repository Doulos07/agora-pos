import { Delete, KeyRound, Users } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import {
  useActualizarMiPinMutation,
  useLoginPinMutation,
  useOperadoresPinQuery,
} from "../hooks/useAuth";

interface CambiarUsuarioPinModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

const KEYPAD = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0"] as const;

export const CambiarUsuarioPinModal = ({
  open,
  onOpenChange,
}: CambiarUsuarioPinModalProps) => {
  const [modo, setModo] = useState<"cambiar" | "mi-pin">("cambiar");
  const [usuarioId, setUsuarioId] = useState<number | null>(null);
  const [pin, setPin] = useState("");

  const { data: operadores = [], isLoading } = useOperadoresPinQuery(open);
  const loginPinMutation = useLoginPinMutation();
  const miPinMutation = useActualizarMiPinMutation();

  const reset = () => {
    setPin("");
    setUsuarioId(null);
    setModo("cambiar");
  };

  const handleClose = (nextOpen: boolean) => {
    if (!nextOpen) reset();
    onOpenChange(nextOpen);
  };

  const appendDigit = (digit: string) => {
    setPin((prev) => (prev.length < 6 ? `${prev}${digit}` : prev));
  };

  const handleConfirmSwitch = () => {
    if (!usuarioId || pin.length < 4) {
      toast.error("Elegí un operador e ingresá un PIN de 4 a 6 dígitos.");
      return;
    }
    loginPinMutation.mutate(
      { usuarioId, pin },
      {
        onSuccess: (data) => {
          toast.success(`Sesión cambiada a ${data.nombreCompleto}`);
          handleClose(false);
        },
        onError: (error) => {
          setPin("");
          toastApiError(error, "No se pudo cambiar de usuario.");
        },
      },
    );
  };

  const handleSaveMiPin = (limpiar = false) => {
    if (!limpiar && !/^\d{4,6}$/.test(pin)) {
      toast.error("El PIN debe tener entre 4 y 6 dígitos.");
      return;
    }
    miPinMutation.mutate(
      { pin: limpiar ? "" : pin },
      {
        onSuccess: () => {
          toast.success(limpiar ? "PIN eliminado" : "Tu PIN quedó guardado");
          reset();
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={handleClose}
      title={
        modo === "cambiar" ? "Cambiar operador (PIN)" : "Configurar mi PIN"
      }
      description={
        modo === "cambiar"
          ? "Relevo rápido en la misma computadora sin cerrar la caja."
          : "Usá un PIN de 4 a 6 dígitos para entrar rápido en el mostrador."
      }
      size="sm"
    >
      <div className="flex flex-col gap-4">
        <div className="flex gap-1 rounded-lg bg-muted p-1">
          <Button
            type="button"
            variant={modo === "cambiar" ? "default" : "ghost"}
            size="xs"
            className="flex-1"
            onClick={() => {
              setModo("cambiar");
              setPin("");
            }}
          >
            <Users />
            Cambiar
          </Button>
          <Button
            type="button"
            variant={modo === "mi-pin" ? "default" : "ghost"}
            size="xs"
            className="flex-1"
            onClick={() => {
              setModo("mi-pin");
              setPin("");
            }}
          >
            <KeyRound />
            Mi PIN
          </Button>
        </div>

        {modo === "cambiar" && (
          <div className="flex flex-col gap-2">
            {isLoading ? (
              <p className="text-xs text-muted-foreground">
                Cargando operadores...
              </p>
            ) : operadores.length === 0 ? (
              <p className="rounded-lg border border-border bg-muted/40 p-3 text-xs text-muted-foreground">
                Todavía no hay usuarios con PIN configurado. Podés crear el tuyo
                en la pestaña &quot;Mi PIN&quot;.
              </p>
            ) : (
              <div className="grid grid-cols-2 gap-2">
                {operadores.map((op) => (
                  <Button
                    key={op.id}
                    type="button"
                    variant={usuarioId === op.id ? "default" : "outline"}
                    size="sm"
                    className="justify-start truncate"
                    onClick={() => {
                      setUsuarioId(op.id);
                      setPin("");
                    }}
                  >
                    {op.nombreCompleto}
                  </Button>
                ))}
              </div>
            )}
          </div>
        )}

        <Input
          type="password"
          inputMode="numeric"
          maxLength={6}
          aria-label="PIN numérico"
          placeholder="4 a 6 dígitos"
          value={pin}
          onChange={(event) => {
            const cleaned = event.target.value.replace(/\D/g, "").slice(0, 6);
            setPin(cleaned);
          }}
          className="text-center font-mono text-xl tracking-[0.4em]"
        />

        <div className="grid grid-cols-3 gap-2">
          {KEYPAD.map((key, idx) =>
            key === "" ? (
              <div key={`empty-${idx}`} />
            ) : (
              <Button
                key={key}
                type="button"
                variant="outline"
                size="lg"
                className="font-mono text-lg"
                onClick={() => appendDigit(key)}
              >
                {key}
              </Button>
            ),
          )}
          <Button
            type="button"
            variant="ghost"
            size="lg"
            aria-label="Borrar dígito"
            onClick={() => setPin((prev) => prev.slice(0, -1))}
          >
            <Delete />
          </Button>
        </div>

        {modo === "cambiar" ? (
          <Button
            type="button"
            disabled={!usuarioId || pin.length < 4 || loginPinMutation.isPending}
            onClick={handleConfirmSwitch}
          >
            {loginPinMutation.isPending ? "Cambiando..." : "Ingresar con PIN"}
          </Button>
        ) : (
          <div className="flex gap-2">
            <Button
              type="button"
              variant="outline"
              className="flex-1"
              disabled={miPinMutation.isPending}
              onClick={() => handleSaveMiPin(true)}
            >
              Quitar PIN
            </Button>
            <Button
              type="button"
              className="flex-1"
              disabled={pin.length < 4 || miPinMutation.isPending}
              onClick={() => handleSaveMiPin(false)}
            >
              {miPinMutation.isPending ? "Guardando..." : "Guardar PIN"}
            </Button>
          </div>
        )}
      </div>
    </Modal>
  );
};
