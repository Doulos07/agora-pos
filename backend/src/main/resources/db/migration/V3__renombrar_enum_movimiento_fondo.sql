-- ============================================================================
-- Proyecto: Ágora POS (Supermarket)
-- Migración: V3__renombrar_enum_movimiento_fondo.sql
-- Motor: PostgreSQL 15+
-- ============================================================================

-- 1. Renombrar los valores del ENUM tipo_movimiento_fondo
ALTER TYPE public.tipo_movimiento_fondo RENAME VALUE 'TRANSFERENCIA_INTERNA' TO 'TRANSFERENCIA_ENTRE_CUENTAS';
ALTER TYPE public.tipo_movimiento_fondo RENAME VALUE 'APORTE_SOCIO' TO 'APORTE_CAPITAL';
ALTER TYPE public.tipo_movimiento_fondo RENAME VALUE 'RETIRO_SOCIO' TO 'RETIRO_DUENO';
ALTER TYPE public.tipo_movimiento_fondo RENAME VALUE 'GASTO_MENOR' TO 'GASTO_OPERATIVO';
ALTER TYPE public.tipo_movimiento_fondo RENAME VALUE 'INGRESO_EXTRA' TO 'OTRO_INGRESO';

-- 2. Reemplazar el CHECK constraint de movimientos_fondo con los nuevos valores
ALTER TABLE public.movimientos_fondo
    DROP CONSTRAINT chk_movimientos_fondo_tipo;

ALTER TABLE public.movimientos_fondo
    ADD CONSTRAINT chk_movimientos_fondo_tipo CHECK (
        (tipo = 'TRANSFERENCIA_ENTRE_CUENTAS' AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('APORTE_CAPITAL', 'OTRO_INGRESO') AND cuenta_origen_id IS NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('RETIRO_DUENO', 'GASTO_OPERATIVO') AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NULL)
    );