import { WifiOff } from "lucide-react";
import { useOnlineStatus } from "@/shared/hooks/useOnlineStatus";

export const OfflineBanner = () => {
  const isOnline = useOnlineStatus();

  if (isOnline) return null;

  return (
    <div
      role="alert"
      className="flex items-center justify-center gap-2 bg-amber-600 px-4 py-2 text-center text-sm font-medium text-white print:hidden"
    >
      <WifiOff className="size-4 shrink-0" aria-hidden="true" />
      <span>
        Sin conexión con el servidor. Verificá la red local antes de confirmar
        operaciones.
      </span>
    </div>
  );
};
