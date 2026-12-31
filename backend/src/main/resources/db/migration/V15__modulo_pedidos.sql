-- V15: Módulo de pedidos de clientes con reserva de stock (sin cobro ni asiento hasta entregar en POS).

CREATE TYPE public.estado_pedido AS ENUM (
    'PENDIENTE',
    'LISTO',
    'ENTREGADO',
    'CANCELADO'
);

CREATE TABLE public.pedidos (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    cliente_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    estado public.estado_pedido NOT NULL DEFAULT 'PENDIENTE',
    nota varchar(1000),
    venta_id bigint,
    fecha_creacion timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_entrega timestamptz,
    fecha_cancelacion timestamptz,
    motivo_cancelacion varchar(500),
    PRIMARY KEY (id),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_id) REFERENCES public.clientes(id),
    CONSTRAINT fk_pedidos_usuario FOREIGN KEY (usuario_id) REFERENCES public.usuarios(id),
    CONSTRAINT fk_pedidos_venta FOREIGN KEY (venta_id) REFERENCES public.ventas(id),
    CONSTRAINT chk_pedidos_entrega CHECK ((estado = 'ENTREGADO') = (fecha_entrega IS NOT NULL)),
    CONSTRAINT chk_pedidos_venta_entrega CHECK ((estado = 'ENTREGADO') = (venta_id IS NOT NULL)),
    CONSTRAINT chk_pedidos_cancelacion CHECK ((estado = 'CANCELADO') = (fecha_cancelacion IS NOT NULL))
);

CREATE INDEX idx_pedidos_estado_fecha ON public.pedidos (estado, fecha_creacion DESC);
CREATE INDEX idx_pedidos_cliente_id ON public.pedidos (cliente_id);
CREATE UNIQUE INDEX uq_pedidos_venta_id ON public.pedidos (venta_id) WHERE venta_id IS NOT NULL;

CREATE TABLE public.pedido_items (
    id bigserial NOT NULL,
    pedido_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad numeric(14, 3) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pedido_items_pedido FOREIGN KEY (pedido_id) REFERENCES public.pedidos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pedido_items_producto FOREIGN KEY (producto_id) REFERENCES public.productos(id),
    CONSTRAINT chk_pedido_items_cantidad CHECK (cantidad > 0),
    CONSTRAINT uq_pedido_items_pedido_producto UNIQUE (pedido_id, producto_id)
);

CREATE INDEX idx_pedido_items_pedido_id ON public.pedido_items (pedido_id);
CREATE INDEX idx_pedido_items_producto_id ON public.pedido_items (producto_id);

-- Vincula movimientos de stock a ítems de pedido (RESERVA_PEDIDO / LIBERACION_PEDIDO)
ALTER TABLE public.movimientos_stock
    ADD COLUMN pedido_item_id bigint,
    ADD CONSTRAINT fk_movimientos_stock_pedido_item
        FOREIGN KEY (pedido_item_id) REFERENCES public.pedido_items(id);

CREATE UNIQUE INDEX uq_movimientos_stock_pedido_item_id_tipo
    ON public.movimientos_stock (pedido_item_id, tipo);

ALTER TABLE public.movimientos_stock
    DROP CONSTRAINT chk_movimientos_stock_direccion,
    ADD CONSTRAINT chk_movimientos_stock_direccion CHECK (
        (tipo IN ('VENTA', 'MERMA', 'ANULACION_COMPRA', 'RESERVA_PEDIDO') AND direccion = 'SALIDA')
        OR (tipo IN ('COMPRA', 'ANULACION_VENTA', 'DEVOLUCION_CLIENTE', 'LIBERACION_PEDIDO') AND direccion = 'ENTRADA')
        OR tipo = 'AJUSTE'
    ),
    ADD CONSTRAINT chk_movimientos_stock_ref_pedido CHECK (
        (tipo IN ('RESERVA_PEDIDO', 'LIBERACION_PEDIDO')) = (pedido_item_id IS NOT NULL)
    );

-- Permiso RBAC granular para gestión de pedidos
INSERT INTO public.permisos (codigo, modulo, descripcion)
VALUES ('pedidos:gestionar', 'VENTAS', 'Crear, preparar, cancelar y cargar pedidos de clientes en POS')
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
JOIN public.permisos p ON p.codigo = 'pedidos:gestionar'
WHERE r.nombre IN ('SUPERADMIN', 'SUPERVISOR', 'VENDEDOR')
ON CONFLICT DO NOTHING;
