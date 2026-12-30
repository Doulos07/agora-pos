import type { MotivoDevolucionCategoria } from "../types/ventas.types";

export const MOTIVO_DEVOLUCION_LABELS: Record<
  MotivoDevolucionCategoria,
  string
> = {
  DEFECTUOSO: "Defectuoso",
  VENCIDO: "Vencido",
  DANADO: "Envase dañado",
  ERROR_VENTA: "Error de venta",
  CAMBIO: "Cambio",
  ARREPENTIMIENTO: "Arrepentimiento",
  OTRO: "Otro",
};

export const MOTIVO_DEVOLUCION_OPTIONS: readonly {
  value: MotivoDevolucionCategoria;
  label: string;
}[] = (
  Object.entries(MOTIVO_DEVOLUCION_LABELS) as [
    MotivoDevolucionCategoria,
    string,
  ][]
).map(([value, label]) => ({ value, label }));
