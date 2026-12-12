-- ============================================================================
-- Proyecto: Ágora POS (Supermarket)
-- Migración: V1__init_schema.sql
-- Motor: PostgreSQL 15+
-- ============================================================================

CREATE SCHEMA IF NOT EXISTS public;

-- Extensión para búsquedas rápidas con ILIKE '%texto%' en el mostrador
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ============================================================================
-- 1. TIPOS ENUMERADOS (ENUMS)
-- ============================================================================

CREATE TYPE public.concepto_contable AS ENUM (
    'VENTAS',
    'MERCADERIAS',
    'DEUDORES',
    'PROVEEDORES',
    'AJUSTES_STOCK',
    'CMV',
    'DIFERENCIA_CAJA',
    'DESCUENTOS_OTORGADOS',
    'RECARGOS_FINANCIEROS'
);

CREATE TYPE public.direccion_movimiento_stock AS ENUM (
    'ENTRADA',
    'SALIDA'
);

CREATE TYPE public.estado_caja AS ENUM (
    'ABIERTA',
    'CERRADA'
);

CREATE TYPE public.estado_operacion AS ENUM (
    'CONFIRMADA',
    'ANULADA'
);

CREATE TYPE public.estado_pago AS ENUM (
    'PENDIENTE',
    'PARCIAL',
    'PAGADO'
);

CREATE TYPE public.forma_pago AS ENUM (
    'EFECTIVO',
    'TRANSFERENCIA',
    'DEBITO',
    'CREDITO',
    'QR',
    'CHEQUE'
);

CREATE TYPE public.tipo_cuenta_contable AS ENUM (
    'ACTIVO',
    'PASIVO',
    'PATRIMONIO_NETO',
    'INGRESO',
    'EGRESO'
);

CREATE TYPE public.tipo_cuenta_fondo AS ENUM (
    'EFECTIVO',
    'BANCO',
    'BILLETERA_VIRTUAL'
);

CREATE TYPE public.tipo_movimiento_fondo AS ENUM (
    'TRANSFERENCIA_INTERNA',
    'APORTE_SOCIO',
    'RETIRO_SOCIO',
    'GASTO_MENOR',
    'INGRESO_EXTRA'
);

CREATE TYPE public.tipo_movimiento_stock AS ENUM (
    'VENTA',
    'COMPRA',
    'MERMA',
    'AJUSTE',
    'DEVOLUCION_CLIENTE',
    'ANULACION_VENTA',
    'ANULACION_COMPRA'
);

CREATE TYPE public.tipo_promocion AS ENUM (
    'PORCENTAJE',
    'LLEVA_PAGA',
    'PRECIO_CANTIDAD',
    'COMBO'
);

CREATE TYPE public.unidad_medida AS ENUM (
    'UNIDAD',
    'KG',
    'LITRO'
);

-- ============================================================================
-- 2. CONFIGURACIÓN, SEGURIDAD Y RBAC
-- ============================================================================

CREATE TABLE public.configuracion_local (
    id smallint NOT NULL DEFAULT 1,
    nombre_fantasia text NOT NULL,
    razon_social text,
    cuit varchar(20),
    direccion text,
    telefono varchar(50),
    zona_horaria varchar(50) NOT NULL DEFAULT 'America/Argentina/Buenos_Aires',
    limite_credito_default numeric(14, 2) NOT NULL DEFAULT 20000,
    permite_stock_negativo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_configuracion_local_singleton CHECK (id = 1),
    CONSTRAINT chk_configuracion_local_limite_credito CHECK (limite_credito_default >= 0)
);

COMMENT ON COLUMN public.configuracion_local.zona_horaria IS 'Corte diario para reportes en servidor UTC';
COMMENT ON COLUMN public.configuracion_local.limite_credito_default IS 'Valor inicial para nuevos clientes';
COMMENT ON COLUMN public.configuracion_local.permite_stock_negativo IS 'Permite vender con stock en cero o negativo';

CREATE TABLE public.usuarios (
    id bigserial NOT NULL,
    nombre_completo text NOT NULL,
    email varchar(255) NOT NULL UNIQUE,
    password_hash text NOT NULL,
    activo boolean NOT NULL DEFAULT true,
    creado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE UNIQUE INDEX uq_usuarios_email_lower ON public.usuarios (lower(email));

CREATE TABLE public.sesiones_usuario (
    id bigserial NOT NULL,
    usuario_id bigint NOT NULL,
    token_hash text NOT NULL UNIQUE,
    user_agent text,
    ip varchar(45),
    expira_en timestamptz NOT NULL,
    revocado_en timestamptz,
    creado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_sesiones_usuario_expira CHECK (expira_en > creado_en)
);

COMMENT ON COLUMN public.sesiones_usuario.token_hash IS 'Hash SHA-256 del refresh token activo';

CREATE INDEX idx_sesiones_usuario_expira_en ON public.sesiones_usuario (expira_en);
CREATE INDEX idx_sesiones_usuario_usuario_id_revocado_en ON public.sesiones_usuario (usuario_id, revocado_en);

CREATE TABLE public.roles (
    id bigserial NOT NULL,
    nombre varchar(100) NOT NULL UNIQUE,
    descripcion text,
    creado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.roles.nombre IS 'Ej: SUPERADMIN, VENDEDOR, SUPERVISOR';

CREATE TABLE public.permisos (
    id bigserial NOT NULL,
    codigo varchar(100) NOT NULL UNIQUE,
    modulo varchar(100) NOT NULL,
    descripcion text,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.permisos.codigo IS 'Formato recurso:accion, ej: ventas:crear';
COMMENT ON COLUMN public.permisos.modulo IS 'Ej: VENTAS, STOCK, USUARIOS, COMPRAS';

CREATE TABLE public.usuario_roles (
    usuario_id bigint NOT NULL,
    rol_id bigint NOT NULL,
    PRIMARY KEY (usuario_id, rol_id)
);

CREATE TABLE public.rol_permisos (
    rol_id bigint NOT NULL,
    permiso_id bigint NOT NULL,
    PRIMARY KEY (rol_id, permiso_id)
);

-- ============================================================================
-- 3. CONTABILIDAD, TESORERÍA Y CAJAS
-- ============================================================================

CREATE TABLE public.cuentas_contables (
    id bigserial NOT NULL,
    padre_id bigint,
    codigo varchar(50) NOT NULL UNIQUE,
    nombre varchar(255) NOT NULL UNIQUE,
    tipo public.tipo_cuenta_contable NOT NULL,
    imputable boolean NOT NULL DEFAULT true,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.cuentas_contables.padre_id IS 'Cuenta agrupadora; null si es raiz';
COMMENT ON COLUMN public.cuentas_contables.codigo IS 'Ej: 1.1.01, 4.1.01';
COMMENT ON COLUMN public.cuentas_contables.imputable IS 'Solo cuentas imputables reciben lineas_asiento';

CREATE TABLE public.cuentas_automaticas (
    concepto public.concepto_contable NOT NULL,
    cuenta_contable_id bigint NOT NULL,
    PRIMARY KEY (concepto)
);

CREATE TABLE public.cuentas_fondo (
    id bigserial NOT NULL,
    cuenta_contable_id bigint NOT NULL UNIQUE,
    nombre varchar(255) NOT NULL UNIQUE,
    tipo public.tipo_cuenta_fondo NOT NULL,
    saldo_actual numeric(14, 2) NOT NULL DEFAULT 0,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.cuentas_fondo.cuenta_contable_id IS 'Relacion 1 a 1 con su cuenta contable de ACTIVO';
COMMENT ON COLUMN public.cuentas_fondo.nombre IS 'Ej: Efectivo Caja 1, Caja Fuerte, Banco Galicia';
COMMENT ON COLUMN public.cuentas_fondo.saldo_actual IS 'Cache reconciliable contra lineas_asiento';

CREATE TABLE public.cajas (
    id bigserial NOT NULL,
    cuenta_fondo_id bigint NOT NULL UNIQUE,
    nombre varchar(100) NOT NULL UNIQUE,
    ubicacion varchar(255),
    activo boolean NOT NULL DEFAULT true,
    creado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.cajas.cuenta_fondo_id IS 'Fondo de efectivo propio de esta caja';
COMMENT ON COLUMN public.cajas.nombre IS 'Ej: Caja 1, Caja Principal';

CREATE TABLE public.sesiones_caja (
    id bigserial NOT NULL,
    caja_id bigint NOT NULL,
    usuario_apertura_id bigint NOT NULL,
    usuario_cierre_id bigint,
    monto_inicial numeric(14, 2) NOT NULL,
    efectivo_declarado numeric(14, 2),
    efectivo_esperado numeric(14, 2),
    estado public.estado_caja NOT NULL DEFAULT 'ABIERTA',
    fecha_apertura timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre timestamptz,
    PRIMARY KEY (id),
    CONSTRAINT chk_sesiones_caja_monto_inicial CHECK (monto_inicial >= 0),
    CONSTRAINT chk_sesiones_caja_estado_coherencia CHECK (
        (estado = 'ABIERTA' AND fecha_cierre IS NULL AND usuario_cierre_id IS NULL AND efectivo_declarado IS NULL AND efectivo_esperado IS NULL)
        OR
        (estado = 'CERRADA' AND fecha_cierre IS NOT NULL AND usuario_cierre_id IS NOT NULL AND efectivo_declarado IS NOT NULL AND efectivo_esperado IS NOT NULL)
    )
);

CREATE INDEX idx_sesiones_caja_caja_id_fecha_apertura ON public.sesiones_caja (caja_id, fecha_apertura);
CREATE UNIQUE INDEX uq_sesiones_caja_abierta_por_caja ON public.sesiones_caja (caja_id) WHERE estado = 'ABIERTA';

CREATE TABLE public.medios_pago (
    id bigserial NOT NULL,
    nombre varchar(255) NOT NULL UNIQUE,
    forma_pago public.forma_pago,
    cuenta_fondo_id bigint,
    es_cuenta_corriente boolean NOT NULL DEFAULT false,
    usa_fondo_caja boolean NOT NULL DEFAULT false,
    recargo_porcentaje numeric(5, 2) NOT NULL DEFAULT 0,
    descuento_porcentaje numeric(5, 2) NOT NULL DEFAULT 0,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_medios_pago_porcentajes CHECK (recargo_porcentaje >= 0 AND descuento_porcentaje >= 0 AND descuento_porcentaje <= 100),
    CONSTRAINT chk_medios_pago_excluyentes CHECK (NOT (recargo_porcentaje > 0 AND descuento_porcentaje > 0)),
    CONSTRAINT chk_medios_pago_configuracion CHECK (
        (es_cuenta_corriente AND NOT usa_fondo_caja AND cuenta_fondo_id IS NULL AND forma_pago IS NULL)
        OR (usa_fondo_caja AND NOT es_cuenta_corriente AND cuenta_fondo_id IS NULL AND forma_pago = 'EFECTIVO')
        OR (NOT es_cuenta_corriente AND NOT usa_fondo_caja AND cuenta_fondo_id IS NOT NULL AND forma_pago IS NOT NULL)
    )
);

COMMENT ON COLUMN public.medios_pago.nombre IS 'Ej: Efectivo, Debito Galicia, Credito Galicia, Cuenta Corriente';
COMMENT ON COLUMN public.medios_pago.forma_pago IS 'Null solo si es Cuenta Corriente';
COMMENT ON COLUMN public.medios_pago.cuenta_fondo_id IS 'Null si es fiado o usa fondo de caja';
COMMENT ON COLUMN public.medios_pago.usa_fondo_caja IS 'True para Efectivo: toma cajas.cuenta_fondo_id';

CREATE TABLE public.movimientos_fondo (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    tipo public.tipo_movimiento_fondo NOT NULL,
    cuenta_origen_id bigint,
    cuenta_destino_id bigint,
    cuenta_contable_contrapartida_id bigint,
    sesion_caja_id bigint,
    usuario_id bigint NOT NULL,
    monto numeric(14, 2) NOT NULL,
    motivo text NOT NULL,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_movimientos_fondo_monto CHECK (monto > 0),
    CONSTRAINT chk_movimientos_fondo_distintas CHECK (cuenta_origen_id IS NULL OR cuenta_destino_id IS NULL OR cuenta_origen_id <> cuenta_destino_id),
    CONSTRAINT chk_movimientos_fondo_contrapartida CHECK ((cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NOT NULL) = (cuenta_contable_contrapartida_id IS NULL)),
    CONSTRAINT chk_movimientos_fondo_tipo CHECK (
        (tipo = 'TRANSFERENCIA_INTERNA' AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('APORTE_SOCIO', 'INGRESO_EXTRA') AND cuenta_origen_id IS NULL AND cuenta_destino_id IS NOT NULL)
        OR (tipo IN ('RETIRO_SOCIO', 'GASTO_MENOR') AND cuenta_origen_id IS NOT NULL AND cuenta_destino_id IS NULL)
    )
);

COMMENT ON COLUMN public.movimientos_fondo.idempotency_key IS 'Evita duplicar movimientos ante reintentos de red';
COMMENT ON COLUMN public.movimientos_fondo.cuenta_origen_id IS 'Null si es ingreso externo';
COMMENT ON COLUMN public.movimientos_fondo.cuenta_destino_id IS 'Null si es salida externa';
COMMENT ON COLUMN public.movimientos_fondo.cuenta_contable_contrapartida_id IS 'Obligatoria solo si origen o destino es null';
COMMENT ON COLUMN public.movimientos_fondo.sesion_caja_id IS 'Se llena si mueve efectivo fisico de una caja abierta';

CREATE INDEX idx_movimientos_fondo_fecha ON public.movimientos_fondo (fecha);
CREATE INDEX idx_movimientos_fondo_sesion_caja_id ON public.movimientos_fondo (sesion_caja_id);

-- ============================================================================
-- 4. CATÁLOGO, PROMOCIONES, CLIENTES Y PROVEEDORES
-- ============================================================================

CREATE TABLE public.categorias (
    id bigserial NOT NULL,
    nombre varchar(255) NOT NULL UNIQUE,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.categorias.nombre IS 'Ej: Lacteos, Gaseosas, Limpieza';

CREATE TABLE public.rubros (
    id bigserial NOT NULL,
    nombre varchar(100) NOT NULL UNIQUE,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.rubros.nombre IS 'Sector para reportes: almacen, verduleria, fiambreria';

CREATE TABLE public.productos (
    id bigserial NOT NULL,
    sku varchar(100) UNIQUE,
    nombre text NOT NULL,
    categoria_id bigint NOT NULL,
    rubro_id bigint NOT NULL,
    plu int UNIQUE,
    unidad_medida public.unidad_medida NOT NULL DEFAULT 'UNIDAD',
    precio_venta numeric(14, 2) NOT NULL,
    precio_compra numeric(14, 2) NOT NULL,
    controla_stock boolean NOT NULL DEFAULT true,
    stock_actual numeric(14, 3) NOT NULL DEFAULT 0,
    stock_minimo numeric(14, 3) NOT NULL DEFAULT 0,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_productos_precios CHECK (precio_venta >= 0 AND precio_compra >= 0),
    CONSTRAINT chk_productos_stock_minimo CHECK (stock_minimo >= 0)
);

COMMENT ON COLUMN public.productos.rubro_id IS 'Rubro por defecto del producto';
COMMENT ON COLUMN public.productos.plu IS 'Codigo de balanza';
COMMENT ON COLUMN public.productos.stock_actual IS 'Cache de movimientos_stock';

CREATE INDEX idx_productos_categoria_id ON public.productos (categoria_id);
CREATE INDEX idx_productos_rubro_id ON public.productos (rubro_id);
CREATE INDEX idx_productos_nombre_trgm ON public.productos USING gin (nombre gin_trgm_ops);

CREATE TABLE public.producto_codigos (
    id bigserial NOT NULL,
    producto_id bigint NOT NULL,
    codigo varchar(50) NOT NULL UNIQUE,
    unidades_por_bulto int NOT NULL DEFAULT 1,
    precio_especial numeric(14, 2),
    PRIMARY KEY (id),
    CONSTRAINT chk_producto_codigos_bulto CHECK (unidades_por_bulto > 0),
    CONSTRAINT chk_producto_codigos_precio CHECK (precio_especial IS NULL OR precio_especial >= 0)
);

COMMENT ON COLUMN public.producto_codigos.codigo IS 'EAN-13 como texto para preservar ceros';
COMMENT ON COLUMN public.producto_codigos.unidades_por_bulto IS '1 = unidad, 6 = pack, etc.';

CREATE INDEX idx_producto_codigos_producto_id ON public.producto_codigos (producto_id);
CREATE UNIQUE INDEX uq_producto_codigos_id_producto_id ON public.producto_codigos (id, producto_id);

CREATE TABLE public.historial_precios (
    id bigserial NOT NULL,
    producto_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    precio_compra_anterior numeric(14, 2) NOT NULL,
    precio_compra_nuevo numeric(14, 2) NOT NULL,
    precio_venta_anterior numeric(14, 2) NOT NULL,
    precio_venta_nuevo numeric(14, 2) NOT NULL,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

CREATE INDEX idx_historial_precios_producto_id_fecha ON public.historial_precios (producto_id, fecha);

CREATE TABLE public.promociones (
    id bigserial NOT NULL,
    nombre varchar(255) NOT NULL,
    tipo public.tipo_promocion NOT NULL,
    porcentaje_descuento numeric(5, 2),
    cantidad_requerida int,
    cantidad_paga int,
    precio_promocional numeric(14, 2),
    categoria_id bigint,
    rubro_id bigint,
    fecha_inicio timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_fin timestamptz,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_promociones_fechas CHECK (fecha_fin IS NULL OR fecha_fin > fecha_inicio),
    CONSTRAINT chk_promociones_alcance CHECK (categoria_id IS NULL OR rubro_id IS NULL),
    CONSTRAINT chk_promociones_tipo_campos CHECK (
        (tipo = 'PORCENTAJE' AND porcentaje_descuento > 0 AND porcentaje_descuento <= 100 AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'LLEVA_PAGA' AND cantidad_requerida > 1 AND cantidad_paga > 0 AND cantidad_paga < cantidad_requerida AND porcentaje_descuento IS NULL AND precio_promocional IS NULL)
        OR (tipo = 'PRECIO_CANTIDAD' AND cantidad_requerida >= 1 AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_paga IS NULL)
        OR (tipo = 'COMBO' AND precio_promocional > 0 AND porcentaje_descuento IS NULL AND cantidad_requerida IS NULL AND cantidad_paga IS NULL AND categoria_id IS NULL AND rubro_id IS NULL)
    )
);

COMMENT ON COLUMN public.promociones.nombre IS 'Ej: 3x2 Galletitas, 2x $3000 Coca, Combo Fernet';

CREATE INDEX idx_promociones_vigencia ON public.promociones (activo, fecha_inicio, fecha_fin);

CREATE TABLE public.promocion_productos (
    promocion_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad_requerida numeric(14, 3) NOT NULL DEFAULT 1,
    PRIMARY KEY (promocion_id, producto_id),
    CONSTRAINT chk_promocion_productos_cantidad CHECK (cantidad_requerida > 0)
);

CREATE INDEX idx_promocion_productos_producto_id ON public.promocion_productos (producto_id);

CREATE TABLE public.clientes (
    id bigserial NOT NULL,
    dni varchar(20) NOT NULL UNIQUE,
    nombre_completo text NOT NULL,
    telefono varchar(50),
    telefono_opcional varchar(50),
    limite_credito numeric(14, 2) NOT NULL,
    saldo numeric(14, 2) NOT NULL DEFAULT 0,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_clientes_limite_credito CHECK (limite_credito >= 0)
);

COMMENT ON COLUMN public.clientes.limite_credito IS 'Inicializado desde configuracion_local.limite_credito_default';
COMMENT ON COLUMN public.clientes.saldo IS 'Positivo = deuda; negativo = saldo a favor';

CREATE TABLE public.proveedores (
    id bigserial NOT NULL,
    razon_social text NOT NULL,
    nombre_fantasia text,
    cuit varchar(20) UNIQUE,
    telefono varchar(50) NOT NULL,
    telefono_opcional varchar(50),
    saldo numeric(14, 2) NOT NULL DEFAULT 0,
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id)
);

COMMENT ON COLUMN public.proveedores.saldo IS 'Positivo = deuda con proveedor; cache contable';

-- ============================================================================
-- 5. OPERACIONES: VENTAS, COMPRAS, COBROS Y DEVOLUCIONES
-- ============================================================================

CREATE TABLE public.ventas (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    sesion_caja_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    cliente_id bigint,
    subtotal numeric(14, 2) NOT NULL,
    descuento_total numeric(14, 2) NOT NULL DEFAULT 0,
    recargo_total numeric(14, 2) NOT NULL DEFAULT 0,
    total numeric(14, 2) NOT NULL,
    estado public.estado_operacion NOT NULL DEFAULT 'CONFIRMADA',
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    anulada_en timestamptz,
    anulada_por_usuario_id bigint,
    motivo_anulacion text,
    PRIMARY KEY (id),
    CONSTRAINT chk_ventas_importes CHECK (subtotal > 0 AND descuento_total >= 0 AND recargo_total >= 0 AND total > 0),
    CONSTRAINT chk_ventas_total CHECK (total = subtotal - descuento_total + recargo_total),
    CONSTRAINT chk_ventas_estado_anulacion CHECK (
        (estado = 'CONFIRMADA' AND anulada_en IS NULL AND anulada_por_usuario_id IS NULL AND motivo_anulacion IS NULL)
        OR
        (estado = 'ANULADA' AND anulada_en IS NOT NULL AND anulada_por_usuario_id IS NOT NULL AND motivo_anulacion IS NOT NULL)
    )
);

COMMENT ON COLUMN public.ventas.idempotency_key IS 'Evita duplicar ventas ante reintentos de red';

CREATE INDEX idx_ventas_cliente_id ON public.ventas (cliente_id);
CREATE INDEX idx_ventas_fecha ON public.ventas (fecha);
CREATE INDEX idx_ventas_sesion_caja_id ON public.ventas (sesion_caja_id);

CREATE TABLE public.venta_items (
    id bigserial NOT NULL,
    venta_id bigint NOT NULL,
    producto_id bigint,
    producto_codigo_id bigint,
    promocion_id bigint,
    descripcion text,
    rubro_id bigint NOT NULL,
    cantidad numeric(14, 3) NOT NULL,
    unidades_por_bulto int NOT NULL DEFAULT 1,
    cantidad_unidades numeric(14, 3) NOT NULL,
    precio_unitario numeric(14, 2) NOT NULL,
    descuento_monto numeric(14, 2) NOT NULL DEFAULT 0,
    costo_unitario numeric(14, 4) NOT NULL DEFAULT 0,
    subtotal numeric(14, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_venta_items_producto_o_desc CHECK (producto_id IS NOT NULL OR descripcion IS NOT NULL),
    CONSTRAINT chk_venta_items_codigo_requiere_prod CHECK (producto_codigo_id IS NULL OR producto_id IS NOT NULL),
    CONSTRAINT chk_venta_items_cantidades CHECK (cantidad > 0 AND unidades_por_bulto > 0),
    CONSTRAINT chk_venta_items_unidades CHECK (cantidad_unidades = cantidad * unidades_por_bulto),
    CONSTRAINT chk_venta_items_importes CHECK (precio_unitario >= 0 AND descuento_monto >= 0 AND subtotal >= 0 AND costo_unitario >= 0),
    CONSTRAINT chk_venta_items_subtotal CHECK (subtotal = round(cantidad * precio_unitario, 2) - descuento_monto)
);

CREATE INDEX idx_venta_items_producto_id ON public.venta_items (producto_id);
CREATE INDEX idx_venta_items_venta_id_rubro_id ON public.venta_items (venta_id, rubro_id);

CREATE TABLE public.venta_pagos (
    id bigserial NOT NULL,
    venta_id bigint NOT NULL,
    medio_pago_id bigint NOT NULL,
    monto_base numeric(14, 2) NOT NULL,
    recargo numeric(14, 2) NOT NULL DEFAULT 0,
    descuento numeric(14, 2) NOT NULL DEFAULT 0,
    monto numeric(14, 2) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_venta_pagos_importes CHECK (monto_base > 0 AND monto > 0 AND recargo >= 0 AND descuento >= 0),
    CONSTRAINT chk_venta_pagos_excluyentes CHECK (NOT (recargo > 0 AND descuento > 0)),
    CONSTRAINT chk_venta_pagos_total CHECK (monto = monto_base + recargo - descuento)
);

CREATE INDEX idx_venta_pagos_venta_id ON public.venta_pagos (venta_id);

CREATE TABLE public.cobros_cliente (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    cliente_id bigint NOT NULL,
    cuenta_fondo_id bigint NOT NULL,
    forma_pago public.forma_pago NOT NULL,
    usuario_id bigint NOT NULL,
    sesion_caja_id bigint,
    monto numeric(14, 2) NOT NULL,
    comprobante_pago varchar(200),
    observacion text,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_cobros_cliente_monto CHECK (monto > 0)
);

CREATE INDEX idx_cobros_cliente_cliente_id_fecha ON public.cobros_cliente (cliente_id, fecha);

CREATE TABLE public.compras (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    proveedor_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    nro_comprobante varchar(100),
    estado public.estado_operacion NOT NULL DEFAULT 'CONFIRMADA',
    estado_pago public.estado_pago NOT NULL DEFAULT 'PENDIENTE',
    total numeric(14, 2) NOT NULL,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    anulada_en timestamptz,
    anulada_por_usuario_id bigint,
    motivo_anulacion text,
    PRIMARY KEY (id),
    CONSTRAINT chk_compras_total CHECK (total > 0),
    CONSTRAINT chk_compras_estado_anulacion CHECK (
        (estado = 'CONFIRMADA' AND anulada_en IS NULL AND anulada_por_usuario_id IS NULL AND motivo_anulacion IS NULL)
        OR
        (estado = 'ANULADA' AND anulada_en IS NOT NULL AND anulada_por_usuario_id IS NOT NULL AND motivo_anulacion IS NOT NULL)
    )
);

CREATE INDEX idx_compras_fecha ON public.compras (fecha);
CREATE UNIQUE INDEX uq_compras_proveedor_id_nro_comprobante ON public.compras (proveedor_id, nro_comprobante);

CREATE TABLE public.compra_items (
    id bigserial NOT NULL,
    compra_id bigint NOT NULL,
    producto_id bigint NOT NULL,
    cantidad_bultos numeric(14, 3) NOT NULL DEFAULT 1,
    unidades_por_bulto int NOT NULL,
    cantidad_unidades numeric(14, 3) NOT NULL,
    costo_unitario numeric(14, 4) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT chk_compra_items_bultos CHECK (cantidad_bultos > 0 AND unidades_por_bulto > 0),
    CONSTRAINT chk_compra_items_unidades CHECK (cantidad_unidades = cantidad_bultos * unidades_por_bulto),
    CONSTRAINT chk_compra_items_costo CHECK (costo_unitario >= 0)
);

CREATE INDEX idx_compra_items_compra_id ON public.compra_items (compra_id);
CREATE INDEX idx_compra_items_producto_id ON public.compra_items (producto_id);

CREATE TABLE public.compra_pagos (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    compra_id bigint NOT NULL,
    cuenta_fondo_id bigint NOT NULL,
    forma_pago public.forma_pago NOT NULL,
    usuario_id bigint NOT NULL,
    sesion_caja_id bigint,
    monto numeric(14, 2) NOT NULL,
    comprobante_pago varchar(200),
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_compra_pagos_monto CHECK (monto > 0)
);

CREATE INDEX idx_compra_pagos_compra_id ON public.compra_pagos (compra_id);

CREATE TABLE public.devoluciones (
    id bigserial NOT NULL,
    idempotency_key uuid NOT NULL UNIQUE,
    venta_id bigint NOT NULL,
    sesion_caja_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    medio_pago_id bigint NOT NULL,
    total numeric(14, 2) NOT NULL,
    motivo text NOT NULL,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_devoluciones_total CHECK (total > 0)
);

CREATE INDEX idx_devoluciones_fecha ON public.devoluciones (fecha);
CREATE INDEX idx_devoluciones_venta_id ON public.devoluciones (venta_id);

CREATE TABLE public.devolucion_items (
    id bigserial NOT NULL,
    devolucion_id bigint NOT NULL,
    venta_item_id bigint NOT NULL,
    cantidad numeric(14, 3) NOT NULL,
    cantidad_unidades numeric(14, 3) NOT NULL,
    monto numeric(14, 2) NOT NULL,
    reingresa_stock boolean NOT NULL DEFAULT true,
    PRIMARY KEY (id),
    CONSTRAINT chk_devolucion_items_valores CHECK (cantidad > 0 AND cantidad_unidades > 0 AND monto > 0)
);

CREATE INDEX idx_devolucion_items_venta_item_id ON public.devolucion_items (venta_item_id);
CREATE UNIQUE INDEX uq_devolucion_items_devolucion_id_venta_item_id ON public.devolucion_items (devolucion_id, venta_item_id);

-- ============================================================================
-- 6. MOVIMIENTOS DE STOCK Y ASIENTOS CONTABLES (INMUTABLES)
-- ============================================================================

CREATE TABLE public.movimientos_stock (
    id bigserial NOT NULL,
    producto_id bigint NOT NULL,
    usuario_id bigint NOT NULL,
    tipo public.tipo_movimiento_stock NOT NULL,
    direccion public.direccion_movimiento_stock NOT NULL,
    cantidad numeric(14, 3) NOT NULL,
    motivo text,
    venta_item_id bigint,
    compra_item_id bigint,
    devolucion_item_id bigint,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_movimientos_stock_cantidad CHECK (cantidad > 0),
    CONSTRAINT chk_movimientos_stock_motivo CHECK ((tipo NOT IN ('AJUSTE', 'MERMA')) OR (motivo IS NOT NULL)),
    CONSTRAINT chk_movimientos_stock_direccion CHECK (
        (tipo IN ('VENTA', 'MERMA', 'ANULACION_COMPRA') AND direccion = 'SALIDA')
        OR (tipo IN ('COMPRA', 'ANULACION_VENTA', 'DEVOLUCION_CLIENTE') AND direccion = 'ENTRADA')
        OR tipo = 'AJUSTE'
    ),
    CONSTRAINT chk_movimientos_stock_ref_venta CHECK ((tipo IN ('VENTA', 'ANULACION_VENTA')) = (venta_item_id IS NOT NULL)),
    CONSTRAINT chk_movimientos_stock_ref_compra CHECK ((tipo IN ('COMPRA', 'ANULACION_COMPRA')) = (compra_item_id IS NOT NULL)),
    CONSTRAINT chk_movimientos_stock_ref_devolucion CHECK ((tipo = 'DEVOLUCION_CLIENTE') = (devolucion_item_id IS NOT NULL))
);

CREATE INDEX idx_movimientos_stock_producto_id_fecha ON public.movimientos_stock (producto_id, fecha);
CREATE UNIQUE INDEX uq_movimientos_stock_venta_item_id_tipo ON public.movimientos_stock (venta_item_id, tipo);
CREATE UNIQUE INDEX uq_movimientos_stock_compra_item_id_tipo ON public.movimientos_stock (compra_item_id, tipo);
CREATE UNIQUE INDEX uq_movimientos_stock_devolucion_item_id_tipo ON public.movimientos_stock (devolucion_item_id, tipo);

CREATE TABLE public.asientos_contables (
    id bigserial NOT NULL,
    usuario_id bigint NOT NULL,
    descripcion text NOT NULL,
    venta_id bigint,
    cobro_cliente_id bigint,
    compra_id bigint,
    compra_pago_id bigint,
    movimiento_fondo_id bigint,
    movimiento_stock_id bigint,
    devolucion_id bigint,
    sesion_caja_id bigint,
    reversa_asiento_id bigint UNIQUE,
    fecha timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT chk_asientos_contables_origen_unico CHECK (
        num_nonnulls(venta_id, cobro_cliente_id, compra_id, compra_pago_id, movimiento_fondo_id, movimiento_stock_id, devolucion_id, sesion_caja_id) <= 1
    )
);

CREATE INDEX idx_asientos_contables_fecha ON public.asientos_contables (fecha);
CREATE INDEX idx_asientos_venta_id ON public.asientos_contables (venta_id) WHERE venta_id IS NOT NULL;
CREATE INDEX idx_asientos_compra_id ON public.asientos_contables (compra_id) WHERE compra_id IS NOT NULL;
CREATE INDEX idx_asientos_cobro_id ON public.asientos_contables (cobro_cliente_id) WHERE cobro_cliente_id IS NOT NULL;
CREATE INDEX idx_asientos_compra_pago_id ON public.asientos_contables (compra_pago_id) WHERE compra_pago_id IS NOT NULL;
CREATE INDEX idx_asientos_mov_fondo_id ON public.asientos_contables (movimiento_fondo_id) WHERE movimiento_fondo_id IS NOT NULL;
CREATE INDEX idx_asientos_mov_stock_id ON public.asientos_contables (movimiento_stock_id) WHERE movimiento_stock_id IS NOT NULL;
CREATE INDEX idx_asientos_devolucion_id ON public.asientos_contables (devolucion_id) WHERE devolucion_id IS NOT NULL;
CREATE INDEX idx_asientos_sesion_caja_id ON public.asientos_contables (sesion_caja_id) WHERE sesion_caja_id IS NOT NULL;

CREATE TABLE public.lineas_asiento (
    id bigserial NOT NULL,
    asiento_id bigint NOT NULL,
    cuenta_contable_id bigint NOT NULL,
    debe numeric(14, 2) NOT NULL DEFAULT 0,
    haber numeric(14, 2) NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT chk_lineas_asiento_debe_o_haber CHECK ((debe > 0 AND haber = 0) OR (haber > 0 AND debe = 0))
);

CREATE INDEX idx_lineas_asiento_asiento_id ON public.lineas_asiento (asiento_id);
CREATE INDEX idx_lineas_asiento_cuenta_contable_id ON public.lineas_asiento (cuenta_contable_id);

-- ============================================================================
-- 7. CLAVES FORÁNEAS (FOREIGN KEYS)
-- ============================================================================

-- Pivotes RBAC (CASCADE permitido)
ALTER TABLE public.usuario_roles
    ADD CONSTRAINT fk_usuario_roles_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_usuario_roles_rol_id FOREIGN KEY (rol_id) REFERENCES public.roles (id) ON DELETE CASCADE;

ALTER TABLE public.rol_permisos
    ADD CONSTRAINT fk_rol_permisos_rol_id FOREIGN KEY (rol_id) REFERENCES public.roles (id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_rol_permisos_permiso_id FOREIGN KEY (permiso_id) REFERENCES public.permisos (id) ON DELETE CASCADE;

-- Sesiones de usuario
ALTER TABLE public.sesiones_usuario
    ADD CONSTRAINT fk_sesiones_usuario_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

-- Contabilidad, fondos y cajas
ALTER TABLE public.cuentas_contables
    ADD CONSTRAINT fk_cuentas_contables_padre_id FOREIGN KEY (padre_id) REFERENCES public.cuentas_contables (id) ON DELETE RESTRICT;

ALTER TABLE public.cuentas_automaticas
    ADD CONSTRAINT fk_cuentas_automaticas_cuenta_contable_id FOREIGN KEY (cuenta_contable_id) REFERENCES public.cuentas_contables (id) ON DELETE RESTRICT;

ALTER TABLE public.cuentas_fondo
    ADD CONSTRAINT fk_cuentas_fondo_cuenta_contable_id FOREIGN KEY (cuenta_contable_id) REFERENCES public.cuentas_contables (id) ON DELETE RESTRICT;

ALTER TABLE public.cajas
    ADD CONSTRAINT fk_cajas_cuenta_fondo_id FOREIGN KEY (cuenta_fondo_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT;

ALTER TABLE public.sesiones_caja
    ADD CONSTRAINT fk_sesiones_caja_caja_id FOREIGN KEY (caja_id) REFERENCES public.cajas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_sesiones_caja_usuario_apertura_id FOREIGN KEY (usuario_apertura_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_sesiones_caja_usuario_cierre_id FOREIGN KEY (usuario_cierre_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

ALTER TABLE public.medios_pago
    ADD CONSTRAINT fk_medios_pago_cuenta_fondo_id FOREIGN KEY (cuenta_fondo_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT;

ALTER TABLE public.movimientos_fondo
    ADD CONSTRAINT fk_movimientos_fondo_cuenta_origen_id FOREIGN KEY (cuenta_origen_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_fondo_cuenta_destino_id FOREIGN KEY (cuenta_destino_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_fondo_contrapartida_id FOREIGN KEY (cuenta_contable_contrapartida_id) REFERENCES public.cuentas_contables (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_fondo_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_fondo_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

-- Catálogo y promociones
ALTER TABLE public.productos
    ADD CONSTRAINT fk_productos_categoria_id FOREIGN KEY (categoria_id) REFERENCES public.categorias (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_productos_rubro_id FOREIGN KEY (rubro_id) REFERENCES public.rubros (id) ON DELETE RESTRICT;

ALTER TABLE public.producto_codigos
    ADD CONSTRAINT fk_producto_codigos_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT;

ALTER TABLE public.historial_precios
    ADD CONSTRAINT fk_historial_precios_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_historial_precios_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

ALTER TABLE public.promociones
    ADD CONSTRAINT fk_promociones_categoria_id FOREIGN KEY (categoria_id) REFERENCES public.categorias (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_promociones_rubro_id FOREIGN KEY (rubro_id) REFERENCES public.rubros (id) ON DELETE RESTRICT;

ALTER TABLE public.promocion_productos
    ADD CONSTRAINT fk_promocion_productos_promocion_id FOREIGN KEY (promocion_id) REFERENCES public.promociones (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_promocion_productos_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT;

-- Ventas y cobros
ALTER TABLE public.ventas
    ADD CONSTRAINT fk_ventas_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_ventas_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_ventas_cliente_id FOREIGN KEY (cliente_id) REFERENCES public.clientes (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_ventas_anulada_por_usuario_id FOREIGN KEY (anulada_por_usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

ALTER TABLE public.venta_items
    ADD CONSTRAINT fk_venta_items_venta_id FOREIGN KEY (venta_id) REFERENCES public.ventas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_venta_items_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_venta_items_producto_codigo_compuesta FOREIGN KEY (producto_codigo_id, producto_id) REFERENCES public.producto_codigos (id, producto_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_venta_items_promocion_id FOREIGN KEY (promocion_id) REFERENCES public.promociones (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_venta_items_rubro_id FOREIGN KEY (rubro_id) REFERENCES public.rubros (id) ON DELETE RESTRICT;

ALTER TABLE public.venta_pagos
    ADD CONSTRAINT fk_venta_pagos_venta_id FOREIGN KEY (venta_id) REFERENCES public.ventas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_venta_pagos_medio_pago_id FOREIGN KEY (medio_pago_id) REFERENCES public.medios_pago (id) ON DELETE RESTRICT;

ALTER TABLE public.cobros_cliente
    ADD CONSTRAINT fk_cobros_cliente_cliente_id FOREIGN KEY (cliente_id) REFERENCES public.clientes (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_cobros_cliente_cuenta_fondo_id FOREIGN KEY (cuenta_fondo_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_cobros_cliente_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_cobros_cliente_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT;

-- Compras y pagos a proveedores
ALTER TABLE public.compras
    ADD CONSTRAINT fk_compras_proveedor_id FOREIGN KEY (proveedor_id) REFERENCES public.proveedores (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compras_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compras_anulada_por_usuario_id FOREIGN KEY (anulada_por_usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT;

ALTER TABLE public.compra_items
    ADD CONSTRAINT fk_compra_items_compra_id FOREIGN KEY (compra_id) REFERENCES public.compras (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compra_items_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT;

ALTER TABLE public.compra_pagos
    ADD CONSTRAINT fk_compra_pagos_compra_id FOREIGN KEY (compra_id) REFERENCES public.compras (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compra_pagos_cuenta_fondo_id FOREIGN KEY (cuenta_fondo_id) REFERENCES public.cuentas_fondo (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compra_pagos_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_compra_pagos_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT;

-- Devoluciones
ALTER TABLE public.devoluciones
    ADD CONSTRAINT fk_devoluciones_venta_id FOREIGN KEY (venta_id) REFERENCES public.ventas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_devoluciones_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_devoluciones_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_devoluciones_medio_pago_id FOREIGN KEY (medio_pago_id) REFERENCES public.medios_pago (id) ON DELETE RESTRICT;

ALTER TABLE public.devolucion_items
    ADD CONSTRAINT fk_devolucion_items_devolucion_id FOREIGN KEY (devolucion_id) REFERENCES public.devoluciones (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_devolucion_items_venta_item_id FOREIGN KEY (venta_item_id) REFERENCES public.venta_items (id) ON DELETE RESTRICT;

-- Stock y asientos contables
ALTER TABLE public.movimientos_stock
    ADD CONSTRAINT fk_movimientos_stock_producto_id FOREIGN KEY (producto_id) REFERENCES public.productos (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_stock_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_stock_venta_item_id FOREIGN KEY (venta_item_id) REFERENCES public.venta_items (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_stock_compra_item_id FOREIGN KEY (compra_item_id) REFERENCES public.compra_items (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_movimientos_stock_devolucion_item_id FOREIGN KEY (devolucion_item_id) REFERENCES public.devolucion_items (id) ON DELETE RESTRICT;

ALTER TABLE public.asientos_contables
    ADD CONSTRAINT fk_asientos_contables_usuario_id FOREIGN KEY (usuario_id) REFERENCES public.usuarios (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_venta_id FOREIGN KEY (venta_id) REFERENCES public.ventas (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_cobro_cliente_id FOREIGN KEY (cobro_cliente_id) REFERENCES public.cobros_cliente (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_compra_id FOREIGN KEY (compra_id) REFERENCES public.compras (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_compra_pago_id FOREIGN KEY (compra_pago_id) REFERENCES public.compra_pagos (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_movimiento_fondo_id FOREIGN KEY (movimiento_fondo_id) REFERENCES public.movimientos_fondo (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_movimiento_stock_id FOREIGN KEY (movimiento_stock_id) REFERENCES public.movimientos_stock (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_devolucion_id FOREIGN KEY (devolucion_id) REFERENCES public.devoluciones (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_sesion_caja_id FOREIGN KEY (sesion_caja_id) REFERENCES public.sesiones_caja (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_asientos_contables_reversa_asiento_id FOREIGN KEY (reversa_asiento_id) REFERENCES public.asientos_contables (id) ON DELETE RESTRICT;

ALTER TABLE public.lineas_asiento
    ADD CONSTRAINT fk_lineas_asiento_asiento_id FOREIGN KEY (asiento_id) REFERENCES public.asientos_contables (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_lineas_asiento_cuenta_contable_id FOREIGN KEY (cuenta_contable_id) REFERENCES public.cuentas_contables (id) ON DELETE RESTRICT;

-- ============================================================================
-- 8. FUNCIONES Y TRIGGERS DE INTEGRIDAD Y AUDITORÍA
-- ============================================================================

-- 8.1 Timestamps automáticos (actualizado_en)
CREATE OR REPLACE FUNCTION public.fn_actualizar_timestamp()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.actualizado_en := CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_usuarios_actualizado_en
    BEFORE UPDATE ON public.usuarios
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_actualizar_timestamp();

CREATE TRIGGER trg_cajas_actualizado_en
    BEFORE UPDATE ON public.cajas
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_actualizar_timestamp();

-- 8.2 Inmutabilidad (append-only) en asientos_contables, lineas_asiento y movimientos_stock
CREATE OR REPLACE FUNCTION public.fn_bloquear_modificacion_inmutable()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'La tabla % es inmutable: no se permite %', TG_TABLE_NAME, TG_OP;
END;
$$;

CREATE TRIGGER trg_asientos_contables_inmutable
    BEFORE UPDATE OR DELETE ON public.asientos_contables
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_lineas_asiento_inmutable
    BEFORE UPDATE OR DELETE ON public.lineas_asiento
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

CREATE TRIGGER trg_movimientos_stock_inmutable
    BEFORE UPDATE OR DELETE ON public.movimientos_stock
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_bloquear_modificacion_inmutable();

-- 8.3 Validar cuentas contables imputables y activas (RN-CON-03)
CREATE OR REPLACE FUNCTION public.fn_validar_cuenta_imputable()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_cuenta_id bigint;
    v_imputable boolean;
    v_activo boolean;
BEGIN
    IF TG_TABLE_NAME = 'movimientos_fondo' THEN
        v_cuenta_id := NEW.cuenta_contable_contrapartida_id;
    ELSE
        v_cuenta_id := NEW.cuenta_contable_id;
    END IF;

    IF v_cuenta_id IS NULL THEN
        RETURN NEW;
    END IF;

    SELECT imputable, activo
      INTO v_imputable, v_activo
      FROM public.cuentas_contables
     WHERE id = v_cuenta_id;

    IF NOT FOUND OR NOT v_imputable OR NOT v_activo THEN
        RAISE EXCEPTION 'La cuenta contable % debe existir, estar activa y ser imputable (tabla %)', v_cuenta_id, TG_TABLE_NAME;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_lineas_asiento_cuenta_imputable
    BEFORE INSERT OR UPDATE ON public.lineas_asiento
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_cuenta_imputable();

CREATE TRIGGER trg_cuentas_automaticas_cuenta_imputable
    BEFORE INSERT OR UPDATE ON public.cuentas_automaticas
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_cuenta_imputable();

CREATE TRIGGER trg_movimientos_fondo_contrapartida_imputable
    BEFORE INSERT OR UPDATE ON public.movimientos_fondo
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_cuenta_imputable();

-- 8.4 Validar cuenta de fondo: cuenta contable imputable, activa y de tipo ACTIVO (RN-CON-08)
CREATE OR REPLACE FUNCTION public.fn_validar_cuenta_fondo()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_tipo public.tipo_cuenta_contable;
    v_imputable boolean;
    v_activo boolean;
BEGIN
    SELECT tipo, imputable, activo
      INTO v_tipo, v_imputable, v_activo
      FROM public.cuentas_contables
     WHERE id = NEW.cuenta_contable_id;

    IF NOT FOUND OR NOT v_imputable OR NOT v_activo OR v_tipo <> 'ACTIVO' THEN
        RAISE EXCEPTION 'La cuenta contable % asociada a una cuenta de fondo debe ser de tipo ACTIVO, imputable y activa', NEW.cuenta_contable_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_cuentas_fondo_validar_contable
    BEFORE INSERT OR UPDATE ON public.cuentas_fondo
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_cuenta_fondo();

-- 8.5 Validar que cada caja física apunte a una cuenta de fondo de tipo EFECTIVO
CREATE OR REPLACE FUNCTION public.fn_validar_caja_fondo_efectivo()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_tipo public.tipo_cuenta_fondo;
BEGIN
    SELECT tipo
      INTO v_tipo
      FROM public.cuentas_fondo
     WHERE id = NEW.cuenta_fondo_id;

    IF NOT FOUND OR v_tipo <> 'EFECTIVO' THEN
        RAISE EXCEPTION 'La cuenta de fondo % asignada a una caja debe ser de tipo EFECTIVO', NEW.cuenta_fondo_id;
    END IF;

    RETURN NEW;
END;
$$;

CREATE TRIGGER trg_cajas_validar_fondo_efectivo
    BEFORE INSERT OR UPDATE ON public.cajas
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_caja_fondo_efectivo();

-- 8.6 Validar partida doble al COMMIT (RN-CON-01: >= 2 líneas y SUM(debe) = SUM(haber))
CREATE OR REPLACE FUNCTION public.fn_validar_partida_doble_asiento()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    v_asiento_id bigint;
    v_count int;
    v_debe numeric(14, 2);
    v_haber numeric(14, 2);
BEGIN
    IF TG_TABLE_NAME = 'asientos_contables' THEN
        v_asiento_id := NEW.id;
    ELSE
        v_asiento_id := NEW.asiento_id;
    END IF;

    SELECT COUNT(*), COALESCE(SUM(debe), 0), COALESCE(SUM(haber), 0)
      INTO v_count, v_debe, v_haber
      FROM public.lineas_asiento
     WHERE asiento_id = v_asiento_id;

    IF v_count < 2 THEN
        RAISE EXCEPTION 'El asiento contable % debe tener al menos 2 lineas (actual: %)', v_asiento_id, v_count;
    END IF;

    IF v_debe <> v_haber THEN
        RAISE EXCEPTION 'El asiento contable % no balancea: SUM(debe)=% <> SUM(haber)=%', v_asiento_id, v_debe, v_haber;
    END IF;

    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER trg_asientos_contables_partida_doble
    AFTER INSERT ON public.asientos_contables
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_partida_doble_asiento();

CREATE CONSTRAINT TRIGGER trg_lineas_asiento_partida_doble
    AFTER INSERT ON public.lineas_asiento
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION public.fn_validar_partida_doble_asiento();
