-- V10: Agrega soporte opcional para imagen de producto mediante URL o ruta relativa
ALTER TABLE public.productos
    ADD COLUMN imagen_url VARCHAR(500);
