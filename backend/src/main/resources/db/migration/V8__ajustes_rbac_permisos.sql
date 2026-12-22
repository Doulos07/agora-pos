-- V8: Permiso granular para cobros de clientes y gestión de compras/proveedores en SUPERVISOR

INSERT INTO public.permisos (codigo, modulo, descripcion)
VALUES ('clientes:cobrar', 'CLIENTES', 'Registrar cobros y consultar historial de cuenta corriente')
ON CONFLICT (codigo) DO NOTHING;

-- Asigna clientes:cobrar a SUPERADMIN, SUPERVISOR y VENDEDOR
INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
JOIN public.permisos p ON p.codigo = 'clientes:cobrar'
WHERE r.nombre IN ('SUPERADMIN', 'SUPERVISOR', 'VENDEDOR')
ON CONFLICT DO NOTHING;

-- Habilita gestión de compras y proveedores para SUPERVISOR
INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
JOIN public.permisos p ON p.codigo IN ('compras:gestionar', 'proveedores:gestionar')
WHERE r.nombre = 'SUPERVISOR'
ON CONFLICT DO NOTHING;