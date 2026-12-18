-- V6__habilitar_herencia_movimientos_fondo.sql
ALTER TABLE public.movimientos_fondo
    DROP CONSTRAINT chk_movimientos_fondo_tipo;

ALTER TABLE public.movimientos_fondo
    ALTER COLUMN tipo TYPE varchar(30) USING tipo::text;

ALTER TABLE public.movimientos_fondo
    ADD CONSTRAINT chk_movimientos_fondo_tipo CHECK (
        (tipo = 'TRANSFERENCIA' AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('APORTE', 'INGRESO') AND cuenta_origen_id IS NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('RETIRO', 'GASTO') AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NULL)
    );

DROP TYPE public.tipo_movimiento_fondo;