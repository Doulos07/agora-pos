-- V9: Tabla inmutable de auditoría de maestros críticos y permiso de consulta

CREATE TABLE public.auditoria_eventos (
    id               BIGSERIAL PRIMARY KEY,
    entidad          VARCHAR(50) NOT NULL,
    entidad_id       BIGINT NOT NULL,
    accion           VARCHAR(30) NOT NULL,
    usuario_id       BIGINT REFERENCES public.usuarios(id),
    usuario_email    VARCHAR(255),
    fecha            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    datos_anteriores JSONB,
    datos_nuevos     JSONB
);

CREATE INDEX idx_auditoria_entidad ON public.auditoria_eventos (entidad, entidad_id, fecha DESC);
CREATE INDEX idx_auditoria_fecha   ON public.auditoria_eventos (fecha DESC);
CREATE INDEX idx_auditoria_usuario ON public.auditoria_eventos (usuario_id, fecha DESC);

-- Impide modificar o eliminar registros de auditoría
CREATE OR REPLACE FUNCTION public.fn_auditoria_inmutable()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Los registros de auditoria_eventos son inmutables';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_auditoria_eventos_inmutable
BEFORE UPDATE OR DELETE ON public.auditoria_eventos
FOR EACH ROW EXECUTE FUNCTION public.fn_auditoria_inmutable();

-- Permiso de consulta asignado exclusivamente a SUPERADMIN
INSERT INTO public.permisos (codigo, modulo, descripcion)
VALUES ('auditoria:ver', 'AUDITORIA', 'Consultar historial de modificaciones sobre maestros críticos')
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO public.rol_permisos (rol_id, permiso_id)
SELECT r.id, p.id
FROM public.roles r
JOIN public.permisos p ON p.codigo = 'auditoria:ver'
WHERE r.nombre = 'SUPERADMIN'
ON CONFLICT DO NOTHING;