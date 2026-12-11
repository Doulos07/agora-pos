-- Permisos base para arrancar el sistema
INSERT INTO permisos (codigo, modulo, descripcion) VALUES
    ('VENTA_CREAR', 'VENTAS', 'Registrar ventas en el punto de venta'),
    ('VENTA_VER', 'VENTAS', 'Consultar tickets y ventas realizadas'),
    ('CAJA_OPERAR', 'CAJA', 'Abrir, cerrar turnos y registrar movimientos de caja'),
    ('CAJA_GESTIONAR', 'CAJA', 'Crear, editar y desactivar cajas físicas y medios de pago'),
    ('PRODUCTO_VER', 'PRODUCTOS', 'Consultar catálogo y precios'),
    ('PRODUCTO_GESTIONAR', 'PRODUCTOS', 'Crear y modificar productos, precios y stock'),
    ('USUARIO_GESTIONAR', 'USUARIOS', 'Crear y administrar usuarios y roles')
ON CONFLICT (codigo) DO NOTHING;

-- Roles iniciales
INSERT INTO roles (nombre, descripcion) VALUES
    ('ADMIN', 'Administrador con acceso completo al sistema'),
    ('CAJERO', 'Operador de caja y punto de venta')
ON CONFLICT (nombre) DO NOTHING;

-- Asignar todos los permisos al rol ADMIN
INSERT INTO rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permisos p
WHERE r.nombre = 'ADMIN'
ON CONFLICT DO NOTHING;

-- Asignar permisos operativos básicos al rol CAJERO
INSERT INTO rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM roles r
JOIN permisos p ON p.codigo IN ('VENTA_CREAR', 'VENTA_VER', 'CAJA_OPERAR', 'PRODUCTO_VER')
WHERE r.nombre = 'CAJERO'
ON CONFLICT DO NOTHING;

-- Usuario administrador inicial (contraseña en texto plano: password)
INSERT INTO usuarios (nombre_completo, email, password_hash, activo)
VALUES (
    'Administrador Ágora',
    'admin@agora.local',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    true
)
ON CONFLICT (email) DO NOTHING;

-- Asignar rol ADMIN al usuario inicial
INSERT INTO usuario_roles (usuario_id, rol_id)
SELECT u.id, r.id
FROM usuarios u
JOIN roles r ON r.nombre = 'ADMIN'
WHERE u.email = 'admin@agora.local'
ON CONFLICT DO NOTHING;

-- Configuración inicial del comercio (fila única con id = 1)
INSERT INTO configuracion_local (
    id,
    nombre_fantasia,
    razon_social,
    cuit,
    direccion,
    telefono,
    limite_credito_default,
    permite_stock_negativo
)
VALUES (
    1,
    'Ágora Autoservicio',
    NULL,
    NULL,
    NULL,
    NULL,
    20000.00,
    true
)
ON CONFLICT (id) DO NOTHING;