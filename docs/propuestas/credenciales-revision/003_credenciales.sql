-- Propuesta para aplicar después de 001 y 002.
-- El backend autentica al administrador y valida el token del dispositivo.
BEGIN;

CREATE TABLE public.cajas (
    id text PRIMARY KEY CHECK (char_length(btrim(id)) BETWEEN 1 AND 128)
);
CREATE TABLE public.socios (
    caja_id text NOT NULL REFERENCES public.cajas(id),
    id text NOT NULL CHECK (char_length(btrim(id)) BETWEEN 1 AND 128),
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (caja_id, id)
);

-- Usuarios de Supabase Auth autorizados para administrar una caja.
-- Su alta inicial se realiza desde una conexión administrativa de confianza.
CREATE TABLE public.administradores_caja (
    caja_id text NOT NULL REFERENCES public.cajas(id),
    usuario_id uuid NOT NULL REFERENCES auth.users(id),
    activo boolean NOT NULL DEFAULT true,
    PRIMARY KEY (caja_id, usuario_id)
);

ALTER TABLE public.dispositivos
    ADD COLUMN aprobado_en timestamptz,
    ADD COLUMN aprobado_por uuid REFERENCES auth.users(id),
    ADD CONSTRAINT uq_dispositivo_caja_id UNIQUE (caja_id, id),
    ADD CONSTRAINT fk_dispositivo_caja
        FOREIGN KEY (caja_id) REFERENCES public.cajas(id) NOT VALID;
-- NOT VALID permite inventariar las cajas existentes antes de validar
-- la restricción. Las filas nuevas sí deben tener una caja registrada.

CREATE TABLE public.dispositivo_socios (
    caja_id text NOT NULL,
    dispositivo_id uuid NOT NULL,
    socio_id text NOT NULL,
    asignado_por uuid NOT NULL REFERENCES auth.users(id),
    asignado_en timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (caja_id, dispositivo_id, socio_id),
    FOREIGN KEY (caja_id, dispositivo_id)
        REFERENCES public.dispositivos(caja_id, id),
    FOREIGN KEY (caja_id, socio_id)
        REFERENCES public.socios(caja_id, id)
);

CREATE DOMAIN public.hash_contrasena_v3 AS text
CHECK (
    CASE WHEN VALUE ~ '^v3[$]pbkdf2-sha256[$][0-9]{6,7}[$][0-9a-f]{32}[$][0-9a-f]{64}$'
    THEN split_part(VALUE, '$', 3)::integer BETWEEN 600000 AND 1000000
    ELSE false END
);

CREATE TABLE public.credenciales_socios (
    caja_id text NOT NULL,
    socio_id text NOT NULL,
    hash_contrasena public.hash_contrasena_v3 NOT NULL,
    version_credencial bigint NOT NULL CHECK (version_credencial > 0),
    revision_hash bigint NOT NULL DEFAULT 1 CHECK (revision_hash > 0),
    actualizado_en timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (caja_id, socio_id),
    FOREIGN KEY (caja_id, socio_id) REFERENCES public.socios(caja_id, id)
);

CREATE TABLE public.codigos_activacion (
    codigo_hash text PRIMARY KEY CHECK (codigo_hash ~ '^[0-9a-f]{64}$'),
    caja_id text NOT NULL,
    socio_id text NOT NULL,
    dispositivo_id uuid NOT NULL,
    emitido_por uuid NOT NULL REFERENCES auth.users(id),
    version_esperada bigint NOT NULL CHECK (version_esperada >= 0),
    expira_en timestamptz NOT NULL,
    usado_en timestamptz,
    anulado_en timestamptz,
    FOREIGN KEY (caja_id, dispositivo_id) REFERENCES public.dispositivos(caja_id, id),
    FOREIGN KEY (caja_id, socio_id) REFERENCES public.socios(caja_id, id)
);

CREATE TABLE public.auditoria_credenciales (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    caja_id text NOT NULL,
    socio_id text NOT NULL,
    dispositivo_id uuid NOT NULL,
    administrador_id uuid REFERENCES auth.users(id),
    accion text NOT NULL CHECK (accion IN ('ALTA', 'CAMBIO')),
    version_credencial bigint NOT NULL CHECK (version_credencial > 0),
    registrado_en timestamptz NOT NULL DEFAULT now(),
    FOREIGN KEY (caja_id, socio_id) REFERENCES public.socios(caja_id, id),
    FOREIGN KEY (caja_id, dispositivo_id)
        REFERENCES public.dispositivos(caja_id, id)
);

CREATE TABLE public.auditoria_administracion (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    caja_id text NOT NULL REFERENCES public.cajas(id),
    administrador_id uuid REFERENCES auth.users(id),
    dispositivo_id uuid,
    socio_id text,
    accion text NOT NULL CHECK (accion IN
        ('APROBAR', 'REVOCAR', 'ASIGNAR', 'DESASIGNAR', 'EMITIR', 'BAJA_SOCIO', 'EMPAREJAR')),
    CHECK ((accion = 'EMPAREJAR' AND administrador_id IS NULL) OR
           (accion <> 'EMPAREJAR' AND administrador_id IS NOT NULL)),
    registrado_en timestamptz NOT NULL DEFAULT now(),
    FOREIGN KEY (caja_id, dispositivo_id) REFERENCES public.dispositivos(caja_id, id),
    FOREIGN KEY (caja_id, socio_id) REFERENCES public.socios(caja_id, id)
);

CREATE INDEX idx_codigos_activacion_socio
    ON public.codigos_activacion(caja_id, socio_id);
CREATE INDEX idx_dispositivo_socios_socio
    ON public.dispositivo_socios(caja_id, socio_id);

-- Todas las tablas nuevas quedan cerradas para clientes y service_role.
-- Las funciones de abajo son propiedad del rol que ejecute la migración.
ALTER TABLE public.cajas ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.socios ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.administradores_caja ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.dispositivo_socios ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.credenciales_socios ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.codigos_activacion ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.auditoria_credenciales ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.auditoria_administracion ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE public.cajas, public.socios, public.administradores_caja,
    public.dispositivo_socios, public.credenciales_socios,
    public.codigos_activacion, public.auditoria_credenciales, public.auditoria_administracion
    FROM PUBLIC, anon, authenticated, service_role;

-- Solo el backend llama estas funciones. El ID del administrador debe
-- provenir de un JWT verificado en el backend.
CREATE FUNCTION public.aprobar_dispositivo(p_admin uuid, p_dispositivo uuid)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
BEGIN
    UPDATE public.dispositivos d
       SET aprobado_en = now(), aprobado_por = p_admin
     WHERE d.id = p_dispositivo AND d.activo AND d.revocado_en IS NULL
       AND EXISTS (
           SELECT 1 FROM public.administradores_caja a
            WHERE a.caja_id = d.caja_id AND a.usuario_id = p_admin AND a.activo
       );
    IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
    INSERT INTO public.auditoria_administracion(caja_id, administrador_id, dispositivo_id, accion)
    SELECT caja_id, p_admin, id, 'APROBAR' FROM public.dispositivos WHERE id = p_dispositivo;
END;
$$;

-- El backend genera 32 bytes aleatorios, entrega el código al socio y
-- envía aquí solo SHA-256(código). La vigencia máxima propuesta es 15 min.
CREATE FUNCTION public.emitir_codigo_activacion(
    p_admin uuid, p_dispositivo uuid, p_socio text, p_codigo_hash text
) RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
    v_caja text;
    v_version bigint;
BEGIN
    SELECT d.caja_id INTO v_caja FROM public.dispositivos d
     WHERE d.id = p_dispositivo AND d.activo AND d.revocado_en IS NULL
       AND d.aprobado_en IS NOT NULL
     FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Dispositivo no autorizado'; END IF;

    PERFORM 1 FROM public.administradores_caja a
     WHERE a.caja_id = v_caja AND a.usuario_id = p_admin AND a.activo
     FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Administrador no autorizado'; END IF;

    PERFORM 1 FROM public.socios s
     WHERE s.caja_id = v_caja AND s.id = p_socio AND s.activo
     FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Socio no autorizado'; END IF;

    PERFORM 1 FROM public.dispositivo_socios ds
     WHERE ds.caja_id = v_caja AND ds.dispositivo_id = p_dispositivo
       AND ds.socio_id = p_socio FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Asignación inexistente'; END IF;

    SELECT c.version_credencial INTO v_version
      FROM public.credenciales_socios c
     WHERE c.caja_id = v_caja AND c.socio_id = p_socio;

    UPDATE public.codigos_activacion SET anulado_en = now()
     WHERE caja_id = v_caja AND socio_id = p_socio
       AND usado_en IS NULL AND anulado_en IS NULL;

    INSERT INTO public.codigos_activacion
        (codigo_hash, caja_id, socio_id, dispositivo_id, emitido_por,
         version_esperada, expira_en)
    VALUES (p_codigo_hash, v_caja, p_socio, p_dispositivo, p_admin,
            coalesce(v_version, 0), now() + interval '15 minutes');
    INSERT INTO public.auditoria_administracion(caja_id, administrador_id, dispositivo_id, socio_id, accion)
    VALUES (v_caja, p_admin, p_dispositivo, p_socio, 'EMITIR');
END;
$$;

-- Alta o cambio con código. La versión esperada se conserva en el código.
CREATE FUNCTION public.cambiar_credencial(
    p_dispositivo uuid, p_socio text, p_codigo_hash text,
    p_hash public.hash_contrasena_v3
) RETURNS bigint LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
    v_caja text;
    v_version bigint;
    v_codigo public.codigos_activacion%ROWTYPE;
BEGIN
    SELECT d.caja_id INTO v_caja FROM public.dispositivos d
     WHERE d.id = p_dispositivo AND d.activo AND d.revocado_en IS NULL
       AND d.aprobado_en IS NOT NULL FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Activación no autorizada'; END IF;

    PERFORM 1 FROM public.socios s
     WHERE s.caja_id = v_caja AND s.id = p_socio AND s.activo FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Activación no autorizada'; END IF;

    PERFORM 1 FROM public.dispositivo_socios ds
     WHERE ds.caja_id = v_caja AND ds.dispositivo_id = p_dispositivo
       AND ds.socio_id = p_socio FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Activación no autorizada'; END IF;

    SELECT * INTO v_codigo FROM public.codigos_activacion c
     WHERE c.codigo_hash = p_codigo_hash AND c.caja_id = v_caja
       AND c.socio_id = p_socio AND c.dispositivo_id = p_dispositivo
     FOR UPDATE;
    IF NOT FOUND OR v_codigo.usado_en IS NOT NULL
       OR v_codigo.anulado_en IS NOT NULL
       OR v_codigo.expira_en <= clock_timestamp() THEN
        RAISE EXCEPTION 'Activación no autorizada';
    END IF;

    PERFORM 1 FROM public.administradores_caja a
     WHERE a.caja_id = v_caja AND a.usuario_id = v_codigo.emitido_por
       AND a.activo FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Activación no autorizada'; END IF;

    SELECT c.version_credencial INTO v_version FROM public.credenciales_socios c
     WHERE c.caja_id = v_caja AND c.socio_id = p_socio;
    IF coalesce(v_version, 0) <> v_codigo.version_esperada THEN
        RAISE EXCEPTION 'La credencial cambió';
    END IF;
    v_version := coalesce(v_version, 0) + 1;

    INSERT INTO public.credenciales_socios
        (caja_id, socio_id, hash_contrasena, version_credencial)
    VALUES (v_caja, p_socio, p_hash, v_version)
    ON CONFLICT (caja_id, socio_id) DO UPDATE
       SET hash_contrasena = excluded.hash_contrasena,
           version_credencial = excluded.version_credencial,
           revision_hash = public.credenciales_socios.revision_hash + 1,
           actualizado_en = now();

    UPDATE public.codigos_activacion SET usado_en = now()
     WHERE codigo_hash = p_codigo_hash;

    INSERT INTO public.auditoria_credenciales
        (caja_id, socio_id, dispositivo_id, administrador_id, accion, version_credencial)
    VALUES (v_caja, p_socio, p_dispositivo, v_codigo.emitido_por,
            CASE WHEN v_version = 1 THEN 'ALTA' ELSE 'CAMBIO' END, v_version);
    RETURN v_version;
END;
$$;

-- Comprobación barata previa a PBKDF2. La operación final vuelve a validar
-- todo bajo bloqueo; esta consulta no reserva ni consume el código.
CREATE FUNCTION public.codigo_activacion_valido(
    p_dispositivo uuid, p_socio text, p_codigo_hash text
) RETURNS boolean LANGUAGE sql SECURITY DEFINER SET search_path = ''
AS $$
    SELECT EXISTS (
        SELECT 1 FROM public.codigos_activacion c
        JOIN public.dispositivos d ON d.caja_id = c.caja_id AND d.id = c.dispositivo_id
        JOIN public.socios s ON s.caja_id = c.caja_id AND s.id = c.socio_id
        JOIN public.dispositivo_socios ds ON ds.caja_id = c.caja_id
            AND ds.dispositivo_id = c.dispositivo_id AND ds.socio_id = c.socio_id
        JOIN public.administradores_caja a ON a.caja_id = c.caja_id
            AND a.usuario_id = c.emitido_por
        WHERE c.codigo_hash = p_codigo_hash AND c.dispositivo_id = p_dispositivo
          AND c.socio_id = p_socio AND c.usado_en IS NULL AND c.anulado_en IS NULL
          AND c.expira_en > clock_timestamp() AND d.activo AND d.revocado_en IS NULL
          AND d.aprobado_en IS NOT NULL AND s.activo AND a.activo
          AND c.version_esperada = coalesce((
              SELECT cr.version_credencial FROM public.credenciales_socios cr
              WHERE cr.caja_id = c.caja_id AND cr.socio_id = c.socio_id
          ), 0)
    );
$$;

-- El backend obtiene p_admin de un JWT verificado con AAL2.
CREATE FUNCTION public.gestionar_dispositivo(
    p_admin uuid, p_dispositivo uuid, p_accion text, p_socio text DEFAULT NULL
) RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE v_caja text;
BEGIN
    SELECT d.caja_id INTO v_caja FROM public.dispositivos d
     WHERE d.id = p_dispositivo FOR UPDATE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
    PERFORM 1 FROM public.administradores_caja a
     WHERE a.caja_id = v_caja AND a.usuario_id = p_admin AND a.activo FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;

    IF p_accion = 'REVOCAR' AND p_socio IS NULL THEN
        UPDATE public.dispositivos SET activo = false, revocado_en = now()
         WHERE id = p_dispositivo AND activo;
        IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
        UPDATE public.codigos_activacion SET anulado_en = now()
         WHERE caja_id = v_caja AND dispositivo_id = p_dispositivo
           AND usado_en IS NULL AND anulado_en IS NULL;
    ELSIF p_accion IN ('ASIGNAR', 'DESASIGNAR') AND p_socio IS NOT NULL THEN
        PERFORM 1 FROM public.socios s
         WHERE s.caja_id = v_caja AND s.id = p_socio AND s.activo FOR UPDATE;
        IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
        IF p_accion = 'ASIGNAR' THEN
            PERFORM 1 FROM public.dispositivos d WHERE d.id = p_dispositivo
             AND d.activo AND d.revocado_en IS NULL AND d.aprobado_en IS NOT NULL;
            IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
            INSERT INTO public.dispositivo_socios(caja_id, dispositivo_id, socio_id, asignado_por)
            VALUES (v_caja, p_dispositivo, p_socio, p_admin);
        ELSE
            DELETE FROM public.dispositivo_socios WHERE caja_id = v_caja
             AND dispositivo_id = p_dispositivo AND socio_id = p_socio;
            IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
            UPDATE public.codigos_activacion SET anulado_en = now()
             WHERE caja_id = v_caja AND dispositivo_id = p_dispositivo AND socio_id = p_socio
               AND usado_en IS NULL AND anulado_en IS NULL;
        END IF;
    ELSE
        RAISE EXCEPTION 'Operación no autorizada';
    END IF;
    INSERT INTO public.auditoria_administracion(caja_id, administrador_id, dispositivo_id, socio_id, accion)
    VALUES (v_caja, p_admin, p_dispositivo, p_socio, p_accion);
END;
$$;

CREATE FUNCTION public.dar_baja_socio(p_admin uuid, p_caja text, p_socio text)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
BEGIN
    PERFORM 1 FROM public.administradores_caja a
     WHERE a.caja_id = p_caja AND a.usuario_id = p_admin AND a.activo FOR SHARE;
    IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
    UPDATE public.socios SET activo = false
     WHERE caja_id = p_caja AND id = p_socio AND activo;
    IF NOT FOUND THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
    UPDATE public.codigos_activacion SET anulado_en = now()
     WHERE caja_id = p_caja AND socio_id = p_socio AND usado_en IS NULL AND anulado_en IS NULL;
    INSERT INTO public.auditoria_administracion(caja_id, administrador_id, socio_id, accion)
    VALUES (p_caja, p_admin, p_socio, 'BAJA_SOCIO');
END;
$$;

-- Descarga limitada a socios asignados al dispositivo aprobado.
CREATE FUNCTION public.obtener_credenciales_dispositivo(p_dispositivo uuid)
RETURNS TABLE (socio_id text, hash_contrasena text, version_credencial bigint, revision_hash bigint)
LANGUAGE sql SECURITY DEFINER SET search_path = ''
AS $$
    SELECT c.socio_id, c.hash_contrasena::text, c.version_credencial, c.revision_hash
      FROM public.dispositivos d
      JOIN public.dispositivo_socios ds
        ON ds.caja_id = d.caja_id AND ds.dispositivo_id = d.id
      JOIN public.socios s ON s.caja_id = ds.caja_id AND s.id = ds.socio_id
      JOIN public.credenciales_socios c
        ON c.caja_id = s.caja_id AND c.socio_id = s.id
     WHERE d.id = p_dispositivo AND d.activo AND d.revocado_en IS NULL
       AND d.aprobado_en IS NOT NULL AND s.activo;
$$;

-- Una nueva vinculación invalida la aprobación y las asignaciones previas.
-- El token anterior deja de funcionar en la misma transacción.
CREATE OR REPLACE FUNCTION public.consumir_codigo_emparejamiento(
    p_codigo_hash text, p_id_instalacion text, p_token_hash text
) RETURNS TABLE (ok boolean, caja_id text)
LANGUAGE plpgsql SECURITY DEFINER SET search_path = ''
AS $$
DECLARE
    v_caja text;
    v_dispositivo uuid;
BEGIN
    UPDATE public.codigos_emparejamiento c
       SET usado_en = clock_timestamp()
     WHERE c.codigo_hash = p_codigo_hash AND c.usado_en IS NULL
       AND c.expira_en > clock_timestamp()
    RETURNING c.caja_id INTO v_caja;
    IF NOT FOUND THEN
        RETURN QUERY SELECT false, NULL::text;
        RETURN;
    END IF;

    INSERT INTO public.dispositivos AS d
        (caja_id, id_instalacion, token_hash, activo, revocado_en)
    VALUES (v_caja, p_id_instalacion, p_token_hash, true, NULL)
    ON CONFLICT ON CONSTRAINT dispositivos_caja_id_id_instalacion_key DO UPDATE
       SET token_hash = excluded.token_hash, activo = true, revocado_en = NULL,
           aprobado_en = NULL, aprobado_por = NULL
    RETURNING d.id INTO v_dispositivo;

    UPDATE public.codigos_activacion AS c SET anulado_en = clock_timestamp()
     WHERE c.caja_id = v_caja AND c.dispositivo_id = v_dispositivo
       AND c.usado_en IS NULL AND c.anulado_en IS NULL;
    DELETE FROM public.dispositivo_socios AS ds
     WHERE ds.caja_id = v_caja AND ds.dispositivo_id = v_dispositivo;

    INSERT INTO public.auditoria_administracion
        (caja_id, dispositivo_id, accion)
    VALUES (v_caja, v_dispositivo, 'EMPAREJAR');

    RETURN QUERY SELECT true, v_caja;
END;
$$;

REVOKE ALL ON FUNCTION public.consumir_codigo_emparejamiento(text, text, text)
    FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.consumir_codigo_emparejamiento(text, text, text)
    TO service_role;

REVOKE ALL ON FUNCTION public.aprobar_dispositivo(uuid, uuid)
    FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.emitir_codigo_activacion(uuid, uuid, text, text)
    FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.cambiar_credencial(uuid, text, text, public.hash_contrasena_v3)
    FROM PUBLIC, anon, authenticated;
REVOKE ALL ON FUNCTION public.obtener_credenciales_dispositivo(uuid)
    FROM PUBLIC, anon, authenticated;

REVOKE ALL ON FUNCTION public.codigo_activacion_valido(uuid, text, text),
    public.gestionar_dispositivo(uuid, uuid, text, text),
    public.dar_baja_socio(uuid, text, text) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.codigo_activacion_valido(uuid, text, text),
    public.gestionar_dispositivo(uuid, uuid, text, text),
    public.dar_baja_socio(uuid, text, text) TO service_role;

GRANT EXECUTE ON FUNCTION public.aprobar_dispositivo(uuid, uuid),
    public.emitir_codigo_activacion(uuid, uuid, text, text),
    public.cambiar_credencial(uuid, text, text, public.hash_contrasena_v3),
    public.obtener_credenciales_dispositivo(uuid)
    TO service_role;
COMMIT;
