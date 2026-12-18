-- V7__habilitar_herencia_promociones.sql
ALTER TABLE public.promociones
    DROP CONSTRAINT chk_promociones_tipo_campos;

ALTER TABLE public.promociones
    ALTER COLUMN tipo TYPE varchar(30) USING tipo::text;

ALTER TABLE public.promociones
    ADD CONSTRAINT chk_promociones_tipo_campos CHECK (
        (tipo = 'PORCENTAJE' AND porcentaje_descuento > 0 AND porcentaje_descuento <= 100 AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'LLEVA_PAGA' AND cantidad_requerida > 1 AND cantidad_paga > 0 AND cantidad_paga < cantidad_requerida AND porcentaje_descuento IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'PRECIO_CANTIDAD' AND cantidad_requerida > 1 AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_paga IS NULL)
        OR (tipo = 'COMBO' AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND categoria_id IS NULL AND rubro_id IS NULL)
    );

DROP TYPE public.tipo_promocion;