-- V14: Agrega valores al enum tipo_movimiento_stock para reservas y liberaciones de pedidos.
-- Separado de V15 para que PostgreSQL permita referenciarlos en CHECK constraints en la siguiente transacción.

ALTER TYPE public.tipo_movimiento_stock ADD VALUE IF NOT EXISTS 'RESERVA_PEDIDO';
ALTER TYPE public.tipo_movimiento_stock ADD VALUE IF NOT EXISTS 'LIBERACION_PEDIDO';
