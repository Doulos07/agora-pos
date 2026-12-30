-- V11: Guarda snapshot del nombre de la promoción en venta_items para permitir
-- editar promociones (ej. agregar productos) sin alterar tickets históricos.
ALTER TABLE public.venta_items
    ADD COLUMN promocion_nombre VARCHAR(255);

UPDATE public.venta_items vi
SET promocion_nombre = p.nombre
FROM public.promociones p
WHERE vi.promocion_id = p.id
  AND vi.promocion_nombre IS NULL;
