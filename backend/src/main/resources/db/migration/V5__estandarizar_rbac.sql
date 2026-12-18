-- Renombra roles iniciales al estándar de las reglas de negocio
UPDATE public.roles SET nombre = 'SUPERADMIN' WHERE nombre = 'ADMIN';
UPDATE public.roles SET nombre = 'VENDEDOR' WHERE nombre = 'CAJERO';

INSERT INTO public.roles (nombre, descripcion) VALUES
    ('SUPERVISOR', 'Supervisor de cajas, anulaciones y reportes')
ON CONFLICT (nombre) DO NOTHING;

-- Migra los permisos creados en V2 al formato recurso:accion
UPDATE public.permisos SET codigo = 'ventas:crear' WHERE codigo = 'VENTA_CREAR';
UPDATE public.permisos SET codigo = 'ventas:ver' WHERE codigo = 'VENTA_VER';
UPDATE public.permisos SET codigo = 'cajas:operar' WHERE codigo = 'CAJA_OPERAR';
UPDATE public.permisos SET codigo = 'cajas:gestionar' WHERE codigo = 'CAJA_GESTIONAR';
UPDATE public.permisos SET codigo = 'productos:ver' WHERE codigo = 'PRODUCTO_VER';
UPDATE public.permisos SET codigo = 'productos:gestionar' WHERE codigo = 'PRODUCTO_GESTIONAR';
UPDATE public.permisos SET codigo = 'usuarios:gestionar' WHERE codigo = 'USUARIO_GESTIONAR';

-- Agrega permisos faltantes definidos en reglas de negocio y módulos activos
INSERT INTO public.permisos (codigo, modulo, descripcion) VALUES
    ('ventas:anular', 'VENTAS', 'Anular ventas confirmadas'),
    ('devoluciones:crear', 'VENTAS', 'Registrar devoluciones de clientes'),
    ('cajas:auditar', 'CAJA', 'Consultar arqueos y diferencias de sesiones de caja'),
    ('contabilidad:gestionar', 'CONTABILIDAD', 'Administrar plan de cuentas, fondos y asientos manuales'),
    ('configuracion:gestionar', 'CONFIGURACION', 'Modificar parámetros globales del local'),
    ('clientes:gestionar', 'CLIENTES', 'Administrar clientes, límites de crédito y cobros'),
    ('proveedores:gestionar', 'PROVEEDORES', 'Administrar proveedores'),
    ('compras:gestionar', 'COMPRAS', 'Registrar, pagar y anular compras a proveedores')
ON CONFLICT (codigo) DO NOTHING;

-- Asegura todos los permisos al rol SUPERADMIN
INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
CROSS JOIN public.permisos p
WHERE r.nombre = 'SUPERADMIN'
ON CONFLICT DO NOTHING;

-- Asigna permisos base al rol SUPERVISOR
INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
JOIN public.permisos p ON p.codigo IN (
    'ventas:crear', 'ventas:ver', 'ventas:anular', 'devoluciones:crear',
    'cajas:operar', 'cajas:auditar', 'productos:ver', 'productos:gestionar',
    'clientes:gestionar'
)
WHERE r.nombre = 'SUPERVISOR'
ON CONFLICT DO NOTHING;