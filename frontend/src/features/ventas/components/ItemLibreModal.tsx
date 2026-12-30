import { useState } from "react";
import { toast } from "sonner";
import type { RubroResponse } from "@/features/catalogo";
import { DecimalInput } from "@/shared/components/DecimalInput";
import { FormField } from "@/shared/components/FormField";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";

interface ItemLibreModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  rubros: readonly RubroResponse[];
  onAdd: (
    descripcion: string,
    rubroId: number,
    cantidad: number,
    precio: number,
  ) => void;
}

export const ItemLibreModal = ({
  open,
  onOpenChange,
  rubros,
  onAdd,
}: ItemLibreModalProps) => {
  const [descripcion, setDescripcion] = useState("");
  const [rubroId, setRubroId] = useState("");
  const [precio, setPrecio] = useState("");
  const [cantidad, setCantidad] = useState("1");

  const handleAdd = () => {
    const precioNum = Number(precio);
    const cantidadNum = Number(cantidad);
    if (
      !descripcion.trim() ||
      !rubroId ||
      !Number.isFinite(precioNum) ||
      precioNum < 0 ||
      !Number.isFinite(cantidadNum) ||
      cantidadNum <= 0
    ) {
      toast.error("Completá descripción, rubro, cantidad y precio válidos.");
      return;
    }

    onAdd(descripcion.trim(), Number(rubroId), cantidadNum, precioNum);
    setDescripcion("");
    setPrecio("");
    setCantidad("1");
    onOpenChange(false);
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Agregar ítem libre"
      description="No descuenta stock ni aplica promociones por producto."
      size="sm"
    >
      <div className="flex flex-col gap-3">
        <FormField htmlFor="libre-desc" label="Descripción">
          <Input
            id="libre-desc"
            value={descripcion}
            onChange={(event) => setDescripcion(event.target.value)}
          />
        </FormField>
        <FormField htmlFor="libre-rubro" label="Rubro">
          <Select
            id="libre-rubro"
            value={rubroId}
            onChange={(event) => setRubroId(event.target.value)}
          >
            <option value="">Seleccionar rubro...</option>
            {rubros.map((r) => (
              <option key={r.id} value={r.id}>
                {r.nombre}
              </option>
            ))}
          </Select>
        </FormField>
        <div className="grid grid-cols-2 gap-3">
          <FormField htmlFor="libre-cant" label="Cantidad">
            <DecimalInput
              id="libre-cant"
              maxDecimals={3}
              value={cantidad}
              onValueChange={(_num, normalized) => setCantidad(normalized)}
            />
          </FormField>
          <FormField htmlFor="libre-precio" label="Precio unitario">
            <DecimalInput
              id="libre-precio"
              maxDecimals={2}
              value={precio}
              onValueChange={(_num, normalized) => setPrecio(normalized)}
            />
          </FormField>
        </div>
        <div className="flex justify-end gap-2 pt-2">
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button onClick={handleAdd}>Agregar al carrito</Button>
        </div>
      </div>
    </Modal>
  );
};
