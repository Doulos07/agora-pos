import { Badge } from "@/shared/components/ui/badge";
import type { EstadoPedido } from "../types/pedidos.types";

const ESTADO_CONFIG: Record<
  EstadoPedido,
  { label: string; variant: "default" | "secondary" | "outline" | "destructive" }
> = {
  PENDIENTE: { label: "Pendiente", variant: "secondary" },
  LISTO: { label: "Listo", variant: "default" },
  ENTREGADO: { label: "Entregado", variant: "outline" },
  CANCELADO: { label: "Cancelado", variant: "destructive" },
};

export const PedidoEstadoBadge = ({ estado }: { estado: EstadoPedido }) => {
  const cfg = ESTADO_CONFIG[estado];
  return <Badge variant={cfg.variant}>{cfg.label}</Badge>;
};
