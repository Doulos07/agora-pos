-- Qué resuelve V4

    -- sesiones_caja: agrega el chequeo faltante de efectivo_declarado >= 0 sin tocar el CHECK de coherencia de estado ya existente (RN-CAJ-04).

    -- producto_codigos y promociones: corrige los dos bordes donde V1 permitía precio_especial = 0 (RN-VEN-09) y cantidad_requerida = 1 en PRECIO_CANTIDAD (RN-PRO-04).

    -- compras: reemplaza el índice único completo por el índice único parcial WHERE estado = 'CONFIRMADA' (RN-COM-01).

    -- Inmutabilidad: reutiliza public.fn_bloquear_modificacion_inmutable() de V1 para bloquear UPDATE/DELETE en cobros_cliente, compra_pagos, movimientos_fondo (RN-FIA-07) y devoluciones/devolucion_items (Matriz de estados)


-- RN-CAJ-04: impide efectivo declarado negativo al cerrar caja
ALTER TABLE public.sesiones_caja
    ADD CONSTRAINT chk_sesiones_caja_efectivo_declarado
        CHECK (efectivo_declarado IS NULL OR efectivo_declarado >= 0);

-- RN-VEN-09: el precio especial por bulto debe ser mayor a cero si se informa
ALTER TABLE public.producto_codigos
    DROP CONSTRAINT chk_producto_codigos_precio,
    ADD CONSTRAINT chk_producto_codigos_precio
        CHECK (precio_especial IS NULL OR precio_especial > 0);

-- RN-PRO-04: PRECIO_CANTIDAD exige cantidad_requerida > 1
ALTER TABLE public.promociones
    DROP CONSTRAINT chk_promociones_tipo_campos,
    ADD CONSTRAINT chk_promociones_tipo_campos CHECK (
        (tipo = 'PORCENTAJE' AND porcentaje_descuento > 0 AND porcentaje_descuento <= 100 AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'LLEVA_PAGA' AND cantidad_requerida > 1 AND cantidad_paga > 0 AND cantidad_paga < cantidad_requerida AND porcentaje_descuento IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'PRECIO_CANTIDAD' AND cantidad_requerida > 1 AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_paga IS NULL)
        OR (tipo = 'COMBO' AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND categoria_id IS NULL AND rubro_id IS NULL)
    );

-- RN-COM-01: permite recargar un comprobante si la compra previa fue anulada
DROP INDEX public.uq_compras_proveedor_id_nro_comprobante;

CREATE UNIQUE INDEX uq_compras_proveedor_id_nro_comprobante
    ON public.compras (proveedor_id, nro_comprobante)
    WHERE estado = 'CONFIRMADA' AND nro_comprobante IS NOT NULL;

-- RN-FIA-07 y matriz de estados: inmutabilidad en operaciones financieras y devoluciones
CREATE TRIGGER trg_cobros_cliente_inmutable
    BEFORE UPDATE OR DELETE ON public.cobros_cliente
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_compra_pagos_inmutable
    BEFORE UPDATE OR DELETE ON public.compra_pagos
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_movimientos_fondo_inmutable
    BEFORE UPDATE OR DELETE ON public.movimientos_fondo
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_devoluciones_inmutable
    BEFORE UPDATE OR DELETE ON public.devoluciones
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_devolucion_items_inmutable
    BEFORE UPDATE OR DELETE ON public.devolucion_items
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();