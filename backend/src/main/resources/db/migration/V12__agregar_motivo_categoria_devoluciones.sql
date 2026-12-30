-- V12: Agrega categoría normalizada al motivo de devolución para habilitar
-- reportes y gráficos confiables sin depender del texto libre en `motivo`.
ALTER TABLE public.devoluciones
    ADD COLUMN motivo_categoria VARCHAR(40) NOT NULL DEFAULT 'OTRO';

ALTER TABLE public.devoluciones
    ADD CONSTRAINT chk_devoluciones_motivo_categoria CHECK (
        motivo_categoria IN (
            'DEFECTUOSO',
            'VENCIDO',
            'DANADO',
            'ERROR_VENTA',
            'CAMBIO',
            'ARREPENTIMIENTO',
            'OTRO'
        )
    );

CREATE INDEX idx_devoluciones_motivo_categoria ON public.devoluciones (motivo_categoria);
