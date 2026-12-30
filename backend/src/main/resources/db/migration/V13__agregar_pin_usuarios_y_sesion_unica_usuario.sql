-- V13: Agrega PIN opcional (hash BCrypt) para cambio rápido de cajero en PC compartida
-- e índice único parcial para impedir que un mismo usuario abra dos cajas simultáneas.
ALTER TABLE public.usuarios
    ADD COLUMN pin_hash VARCHAR(255);

CREATE UNIQUE INDEX uq_sesiones_caja_usuario_abierta
    ON public.sesiones_caja (usuario_apertura_id)
    WHERE estado = 'ABIERTA';
