-- Migración inicial para sincronización de SIRCAC con Supabase
-- Las tablas internas de sincronización tienen RLS habilitado y sin políticas públicas,
-- por lo que solo son accesibles desde Edge Functions con service_role.

CREATE TABLE IF NOT EXISTS public.codigos_emparejamiento (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    caja_id text NOT NULL,
    codigo_hash text NOT NULL UNIQUE,
    expira_en timestamptz NOT NULL,
    usado_en timestamptz,
    creado_en timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.dispositivos (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    caja_id text NOT NULL,
    id_instalacion text NOT NULL,
    token_hash text NOT NULL UNIQUE,
    activo boolean NOT NULL DEFAULT true,
    creado_en timestamptz NOT NULL DEFAULT now(),
    revocado_en timestamptz,
    UNIQUE (caja_id, id_instalacion)
);

CREATE TABLE IF NOT EXISTS public.eventos_sync (
    cursor bigserial PRIMARY KEY,
    caja_id text NOT NULL,
    dispositivo_id uuid NOT NULL REFERENCES public.dispositivos(id),
    cambio_id uuid NOT NULL,
    entidad text NOT NULL,
    entidad_id text NOT NULL,
    version_local bigint NOT NULL,
    registrado_en bigint NOT NULL,
    eliminado boolean NOT NULL DEFAULT false,
    datos jsonb NOT NULL DEFAULT '{}'::jsonb,
    recibido_en timestamptz NOT NULL DEFAULT now(),
    UNIQUE (caja_id, dispositivo_id, cambio_id)
);

CREATE INDEX IF NOT EXISTS idx_eventos_sync_caja_cursor
    ON public.eventos_sync (caja_id, cursor);

ALTER TABLE public.codigos_emparejamiento ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.dispositivos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.eventos_sync ENABLE ROW LEVEL SECURITY;
