-- Migración 002: Endurecimiento de seguridad para sincronización SIRCAC
-- Idempotente: segura de ejecutar sobre una base que ya corrió 001_sync_inicial.sql.

-- 1. Asegurar RLS habilitado y revocar todo acceso directo a roles públicos/cliente
ALTER TABLE public.codigos_emparejamiento ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.dispositivos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.eventos_sync ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE public.codigos_emparejamiento FROM PUBLIC, anon, authenticated;
REVOKE ALL ON TABLE public.dispositivos FROM PUBLIC, anon, authenticated;
REVOKE ALL ON TABLE public.eventos_sync FROM PUBLIC, anon, authenticated;

GRANT SELECT, INSERT, UPDATE ON TABLE public.codigos_emparejamiento TO service_role;
GRANT SELECT, INSERT, UPDATE ON TABLE public.dispositivos TO service_role;
GRANT SELECT, INSERT ON TABLE public.eventos_sync TO service_role;

-- 2. Restricciones de integridad para bloquear manipulación de campos y payloads excesivos
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_codigos_hash_hex64'
    ) THEN
        ALTER TABLE public.codigos_emparejamiento
            ADD CONSTRAINT chk_codigos_hash_hex64 CHECK (codigo_hash ~ '^[0-9a-f]{64}$');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_codigos_caja_id_len'
    ) THEN
        ALTER TABLE public.codigos_emparejamiento
            ADD CONSTRAINT chk_codigos_caja_id_len CHECK (char_length(btrim(caja_id)) BETWEEN 1 AND 128);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_dispositivos_token_hash_hex64'
    ) THEN
        ALTER TABLE public.dispositivos
            ADD CONSTRAINT chk_dispositivos_token_hash_hex64 CHECK (token_hash ~ '^[0-9a-f]{64}$');
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_dispositivos_id_inst_len'
    ) THEN
        ALTER TABLE public.dispositivos
            ADD CONSTRAINT chk_dispositivos_id_inst_len CHECK (char_length(btrim(id_instalacion)) BETWEEN 8 AND 128);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_dispositivos_caja_id_len'
    ) THEN
        ALTER TABLE public.dispositivos
            ADD CONSTRAINT chk_dispositivos_caja_id_len CHECK (char_length(btrim(caja_id)) BETWEEN 1 AND 128);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_eventos_entidad_valida'
    ) THEN
        ALTER TABLE public.eventos_sync
            ADD CONSTRAINT chk_eventos_entidad_valida
            CHECK (entidad IN ('socio', 'prestamo', 'aporte', 'movimiento_caja'));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_eventos_entidad_id_len'
    ) THEN
        ALTER TABLE public.eventos_sync
            ADD CONSTRAINT chk_eventos_entidad_id_len CHECK (char_length(btrim(entidad_id)) BETWEEN 1 AND 128);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_eventos_version_positiva'
    ) THEN
        ALTER TABLE public.eventos_sync
            ADD CONSTRAINT chk_eventos_version_positiva CHECK (version_local >= 1);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_eventos_registrado_no_negativo'
    ) THEN
        ALTER TABLE public.eventos_sync
            ADD CONSTRAINT chk_eventos_registrado_no_negativo CHECK (registrado_en >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_eventos_datos_objeto_y_tamano'
    ) THEN
        ALTER TABLE public.eventos_sync
            ADD CONSTRAINT chk_eventos_datos_objeto_y_tamano
            CHECK (jsonb_typeof(datos) = 'object' AND pg_column_size(datos) <= 16384);
    END IF;
END $$;

-- 3. Hacer eventos_sync inmutable (append-only): impide UPDATE o DELETE sobre historial
CREATE OR REPLACE FUNCTION public.bloquear_mutacion_eventos_sync()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
BEGIN
    RAISE EXCEPTION 'eventos_sync es un registro inmutable de solo inserción';
END;
$$;

DROP TRIGGER IF EXISTS trg_eventos_sync_inmutable ON public.eventos_sync;
CREATE TRIGGER trg_eventos_sync_inmutable
    BEFORE UPDATE OR DELETE ON public.eventos_sync
    FOR EACH ROW
    EXECUTE FUNCTION public.bloquear_mutacion_eventos_sync();

-- 4. Tabla persistente de límite de intentos (rate limiting) con RLS cerrado
CREATE TABLE IF NOT EXISTS public.rate_limits (
    clave text PRIMARY KEY CHECK (char_length(clave) BETWEEN 1 AND 160),
    ventana_inicio timestamptz NOT NULL DEFAULT now(),
    conteo integer NOT NULL DEFAULT 1 CHECK (conteo >= 0)
);

ALTER TABLE public.rate_limits ENABLE ROW LEVEL SECURITY;
REVOKE ALL ON TABLE public.rate_limits FROM PUBLIC, anon, authenticated;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.rate_limits TO service_role;

-- 5. RPC atómico de rate limiting (por ventana fija) solo ejecutable por service_role
CREATE OR REPLACE FUNCTION public.verificar_rate_limit(
    p_clave text,
    p_limite integer,
    p_ventana_segundos integer
)
RETURNS TABLE (permitido boolean, reintentar_en_segundos integer)
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_ahora timestamptz := now();
    v_ventana interval := make_interval(secs => GREATEST(p_ventana_segundos, 1));
    v_fila public.rate_limits%ROWTYPE;
    v_restante integer;
BEGIN
    IF p_clave IS NULL OR char_length(btrim(p_clave)) = 0 OR p_limite <= 0 THEN
        RETURN QUERY SELECT false, GREATEST(p_ventana_segundos, 1);
        RETURN;
    END IF;

    INSERT INTO public.rate_limits AS rl (clave, ventana_inicio, conteo)
    VALUES (p_clave, v_ahora, 1)
    ON CONFLICT (clave) DO UPDATE
    SET ventana_inicio = CASE
            WHEN rl.ventana_inicio + v_ventana <= v_ahora THEN v_ahora
            ELSE rl.ventana_inicio
        END,
        conteo = CASE
            WHEN rl.ventana_inicio + v_ventana <= v_ahora THEN 1
            ELSE rl.conteo + 1
        END
    RETURNING * INTO v_fila;

    -- Limpieza oportunista de ventanas antiguas (evita crecimiento sin límite)
    DELETE FROM public.rate_limits
    WHERE ventana_inicio < v_ahora - interval '1 day';

    IF v_fila.conteo > p_limite THEN
        v_restante := GREATEST(1, CEIL(EXTRACT(EPOCH FROM ((v_fila.ventana_inicio + v_ventana) - v_ahora)))::integer);
        RETURN QUERY SELECT false, v_restante;
    ELSE
        RETURN QUERY SELECT true, 0;
    END IF;
END;
$$;

-- 6. RPC atómico para consumir código de emparejamiento (elimina race condition TOCTOU)
CREATE OR REPLACE FUNCTION public.consumir_codigo_emparejamiento(
    p_codigo_hash text,
    p_id_instalacion text,
    p_token_hash text
)
RETURNS TABLE (ok boolean, caja_id text)
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = public, pg_temp
AS $$
DECLARE
    v_codigo public.codigos_emparejamiento%ROWTYPE;
BEGIN
    UPDATE public.codigos_emparejamiento AS c
    SET usado_en = now()
    WHERE c.codigo_hash = p_codigo_hash
      AND c.usado_en IS NULL
      AND c.expira_en > now()
    RETURNING * INTO v_codigo;

    IF NOT FOUND THEN
        RETURN QUERY SELECT false, NULL::text;
        RETURN;
    END IF;

    INSERT INTO public.dispositivos AS d (caja_id, id_instalacion, token_hash, activo, revocado_en)
    VALUES (v_codigo.caja_id, p_id_instalacion, p_token_hash, true, NULL)
    ON CONFLICT (caja_id, id_instalacion) DO UPDATE
    SET token_hash = EXCLUDED.token_hash,
        activo = true,
        revocado_en = NULL;

    RETURN QUERY SELECT true, v_codigo.caja_id;
END;
$$;

-- Revocar ejecución pública de todas las funciones nuevas y otorgar solo a service_role
REVOKE ALL ON FUNCTION public.bloquear_mutacion_eventos_sync() FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.verificar_rate_limit(text, integer, integer) FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.consumir_codigo_emparejamiento(text, text, text) FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.verificar_rate_limit(text, integer, integer) TO service_role;
GRANT EXECUTE ON FUNCTION public.consumir_codigo_emparejamiento(text, text, text) TO service_role;
