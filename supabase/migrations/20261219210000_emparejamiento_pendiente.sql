BEGIN;
ALTER TABLE public.dispositivos ALTER COLUMN token_hash DROP NOT NULL;
ALTER TABLE public.dispositivos ADD COLUMN IF NOT EXISTS estado text;
ALTER TABLE public.dispositivos ADD COLUMN IF NOT EXISTS reemplaza_a uuid REFERENCES public.dispositivos(id);
ALTER TABLE public.dispositivos ADD COLUMN IF NOT EXISTS aprobado_en timestamptz;
ALTER TABLE public.dispositivos ADD COLUMN IF NOT EXISTS aprobado_por uuid REFERENCES auth.users(id);
ALTER TABLE public.dispositivos ADD COLUMN IF NOT EXISTS revocado_por uuid REFERENCES auth.users(id);
-- El formato histórico eran dos UUID (244 bits aleatorios), no 256 bits.
-- No hay evidencia persistida para certificar un secreto de 256 bits: reenrolar todos los activos.
UPDATE public.dispositivos SET estado = CASE WHEN NOT activo OR revocado_en IS NOT NULL THEN 'REVOCADO'
 ELSE 'REQUIERE_REENROLAR' END WHERE estado IS NULL;
UPDATE public.dispositivos SET activo = false WHERE estado <> 'APROBADO' AND activo;
UPDATE public.dispositivos SET revocado_en = creado_en WHERE estado = 'REVOCADO' AND revocado_en IS NULL;
ALTER TABLE public.dispositivos ALTER COLUMN estado SET NOT NULL;
ALTER TABLE public.dispositivos ALTER COLUMN estado SET DEFAULT 'PENDIENTE';
ALTER TABLE public.dispositivos ALTER COLUMN activo SET DEFAULT false;
ALTER TABLE public.dispositivos DROP CONSTRAINT IF EXISTS dispositivos_caja_id_id_instalacion_key;
CREATE UNIQUE INDEX IF NOT EXISTS dispositivo_vigente ON public.dispositivos(caja_id,id_instalacion) WHERE estado <> 'REVOCADO';
CREATE UNIQUE INDEX IF NOT EXISTS dispositivo_reemplazo ON public.dispositivos(reemplaza_a) WHERE reemplaza_a IS NOT NULL;
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='public.dispositivos'::regclass AND conname='estado_dispositivo_valido') THEN
 ALTER TABLE public.dispositivos ADD CONSTRAINT estado_dispositivo_valido CHECK (
 estado IN ('REQUIERE_REENROLAR','PENDIENTE','APROBADO','REVOCADO') AND activo=(estado='APROBADO')
 AND (estado NOT IN ('PENDIENTE','APROBADO') OR token_hash IS NOT NULL)
 AND (estado <> 'REVOCADO' OR revocado_en IS NOT NULL)); END IF;
 IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='codigos_emparejamiento' AND column_name='expira_en') THEN
 ALTER TABLE public.codigos_emparejamiento RENAME COLUMN expira_en TO vence_en; END IF;
END $$;
ALTER TABLE public.codigos_emparejamiento ADD COLUMN IF NOT EXISTS usado boolean NOT NULL DEFAULT false;
ALTER TABLE public.codigos_emparejamiento ADD COLUMN IF NOT EXISTS formato smallint NOT NULL DEFAULT 1;
UPDATE public.codigos_emparejamiento SET usado=true WHERE formato=1 AND NOT usado;
ALTER TABLE public.codigos_emparejamiento ALTER COLUMN formato SET DEFAULT 2;
ALTER TABLE public.membresias_auth ADD COLUMN IF NOT EXISTS cargo text;
ALTER TABLE public.membresias_auth DROP CONSTRAINT IF EXISTS membresias_auth_cargo_valido;
ALTER TABLE public.membresias_auth ADD CONSTRAINT membresias_auth_cargo_valido CHECK (cargo IN ('PRESIDENTE','VICEPRESIDENTE','TESORERO','COMITE_CREDITO','COMITE_FISCALIZACION','SECRETARIO','SOCIO_COMUN'));
CREATE TABLE IF NOT EXISTS public.administradores_sistema(user_id uuid PRIMARY KEY REFERENCES auth.users(id), activo boolean NOT NULL DEFAULT true);
CREATE TABLE IF NOT EXISTS public.intentos_emparejamiento(
 id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 id_instalacion text NOT NULL CHECK (char_length(id_instalacion) BETWEEN 8 AND 128),
 caja_id text,
 hora timestamptz NOT NULL DEFAULT now(),
 resultado text NOT NULL CHECK (resultado IN ('LIMITADO','RECHAZADO','SOLICITADO')));
CREATE INDEX IF NOT EXISTS intentos_hora ON public.intentos_emparejamiento(hora);
CREATE UNIQUE INDEX IF NOT EXISTS dispositivos_token_hash_nn_uq ON public.dispositivos(token_hash) WHERE token_hash IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS codigos_caja_codigo_hash_uq ON public.codigos_emparejamiento(caja_id,codigo_hash);
ALTER TABLE public.codigos_emparejamiento ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.dispositivos ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.intentos_emparejamiento ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.membresias_auth ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.administradores_sistema ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.codigos_emparejamiento FORCE ROW LEVEL SECURITY;
ALTER TABLE public.dispositivos FORCE ROW LEVEL SECURITY;
ALTER TABLE public.intentos_emparejamiento FORCE ROW LEVEL SECURITY;
ALTER TABLE public.rate_limits ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.rate_limits FORCE ROW LEVEL SECURITY;
ALTER TABLE public.membresias_auth FORCE ROW LEVEL SECURITY;
ALTER TABLE public.administradores_sistema FORCE ROW LEVEL SECURITY;
REVOKE ALL ON public.rate_limits FROM PUBLIC,anon,authenticated;
REVOKE ALL ON public.codigos_emparejamiento,public.dispositivos,public.intentos_emparejamiento,
 public.membresias_auth,public.administradores_sistema FROM PUBLIC,anon,authenticated;
DROP POLICY IF EXISTS "Leer membresías propias activas" ON public.membresias_auth;
CREATE POLICY "Leer membresías propias activas" ON public.membresias_auth FOR SELECT TO authenticated
 USING ((SELECT auth.uid())=user_id AND activo);
GRANT SELECT ON public.membresias_auth TO authenticated;
REVOKE ALL ON public.administradores_sistema FROM service_role;
GRANT SELECT ON public.administradores_sistema TO service_role;

CREATE OR REPLACE FUNCTION public.controlar_estado_dispositivo() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ BEGIN
 IF TG_OP='INSERT' THEN
  IF NEW.estado <> 'PENDIENTE' OR NEW.token_hash IS NULL THEN RAISE EXCEPTION 'Estado inicial inválido'; END IF;
 ELSE
  IF OLD.estado='REVOCADO' THEN RAISE EXCEPTION 'Estado terminal'; END IF;
  IF (NEW.id,NEW.caja_id,NEW.id_instalacion,NEW.token_hash,NEW.reemplaza_a,NEW.creado_en)
   IS DISTINCT FROM (OLD.id,OLD.caja_id,OLD.id_instalacion,OLD.token_hash,OLD.reemplaza_a,OLD.creado_en)
   THEN RAISE EXCEPTION 'Identidad inmutable'; END IF;
  IF NEW.estado <> OLD.estado AND NOT (
   (OLD.estado='REQUIERE_REENROLAR' AND NEW.estado='REVOCADO') OR
   (OLD.estado='PENDIENTE' AND NEW.estado IN ('APROBADO','REVOCADO')) OR
   (OLD.estado='APROBADO' AND NEW.estado='REVOCADO')) THEN RAISE EXCEPTION 'Transición inválida'; END IF;
  IF NEW.estado='APROBADO' AND OLD.estado <> 'APROBADO' AND
   (NEW.aprobado_por IS NULL OR NEW.aprobado_en IS NULL OR OLD.creado_en <= now()-interval '7 days')
   THEN RAISE EXCEPTION 'Aprobación inválida'; END IF;
 END IF;
 NEW.activo := NEW.estado='APROBADO';
 IF NEW.estado='REVOCADO' THEN NEW.revocado_en := coalesce(NEW.revocado_en,now()); END IF;
 RETURN NEW;
END $$;
DROP TRIGGER IF EXISTS trg_controlar_estado_dispositivo ON public.dispositivos;
CREATE TRIGGER trg_controlar_estado_dispositivo BEFORE INSERT OR UPDATE ON public.dispositivos
 FOR EACH ROW EXECUTE FUNCTION public.controlar_estado_dispositivo();

CREATE OR REPLACE FUNCTION public.verificar_rate_limit(p_clave text,p_limite integer,p_ventana_segundos integer)
RETURNS TABLE(permitido boolean,reintentar_en_segundos integer)
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE v public.rate_limits%ROWTYPE; t timestamptz := now(); w interval;
BEGIN
 IF p_clave IS NULL OR char_length(p_clave) NOT BETWEEN 1 AND 160 OR p_limite IS NULL OR p_limite<1
 OR p_ventana_segundos IS NULL OR p_ventana_segundos<1 THEN RETURN QUERY SELECT false,1; RETURN; END IF;
 w := make_interval(secs=>p_ventana_segundos);
 INSERT INTO public.rate_limits AS r(clave,ventana_inicio,conteo) VALUES(p_clave,t,1)
 ON CONFLICT(clave) DO UPDATE SET ventana_inicio=CASE WHEN r.ventana_inicio+w<=t THEN t ELSE r.ventana_inicio END,
 conteo=CASE WHEN r.ventana_inicio+w<=t THEN 1 ELSE least(r.conteo::bigint+1,2147483647)::integer END
 RETURNING * INTO v;
 RETURN QUERY SELECT v.conteo<=p_limite,CASE WHEN v.conteo<=p_limite THEN 0 ELSE greatest(1,ceil(extract(epoch FROM v.ventana_inicio+w-t))::integer) END;
END $$;
CREATE OR REPLACE FUNCTION public.registrar_resultado_emparejamiento(p_id text,p_resultado text,p_caja text DEFAULT NULL)
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE v_lim record; v_glob record; BEGIN
 INSERT INTO public.intentos_emparejamiento(id_instalacion,caja_id,resultado) VALUES(p_id,p_caja,p_resultado);
 IF p_resultado='RECHAZADO' THEN
  -- Bucket global de fallos (incluye códigos inexistentes con caja_id NULL) con umbral suave de alerta.
  SELECT reintentar_en_segundos, permitido INTO v_glob FROM public.verificar_rate_limit('pair:CANJE:global:fallos',200,900);
  IF NOT v_glob.permitido AND NOT EXISTS (
   SELECT 1 FROM public.intentos_emparejamiento WHERE caja_id IS NULL AND resultado='LIMITADO' AND hora>now()-interval '15 minutes'
  ) THEN
   INSERT INTO public.intentos_emparejamiento(id_instalacion,caja_id,resultado) VALUES(p_id,NULL,'LIMITADO');
  END IF;
  IF p_caja IS NOT NULL THEN
   SELECT reintentar_en_segundos, permitido INTO v_lim FROM public.verificar_rate_limit('pair:CANJE:caja:'||encode(sha256(convert_to(p_caja,'UTF8')),'hex'),10,900);
   IF NOT v_lim.permitido AND NOT EXISTS (SELECT 1 FROM public.intentos_emparejamiento WHERE caja_id=p_caja AND resultado='LIMITADO' AND hora>now()-interval '15 minutes') THEN
    INSERT INTO public.intentos_emparejamiento(id_instalacion,caja_id,resultado) VALUES(p_id,p_caja,'LIMITADO');
   END IF;
  END IF;
 END IF;
END $$;
CREATE OR REPLACE FUNCTION public.controlar_intento_emparejamiento(
 p_ip_hash text,p_id text,p_caja text,p_operacion text,p_codigo_hash text DEFAULT NULL)
RETURNS TABLE(permitido boolean,reintentar_en_segundos integer)
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE a record; b record; c record; d record; e record; pref text;
BEGIN
 IF p_ip_hash IS NULL OR p_ip_hash !~ '^[0-9a-f]{64}$' OR p_id IS NULL OR char_length(p_id) NOT BETWEEN 8 AND 128
 OR p_caja IS NULL OR char_length(p_caja) NOT BETWEEN 1 AND 128 OR p_operacion IS NULL OR p_operacion NOT IN ('CANJE','SESION','ESTADO')
 OR (p_operacion='CANJE' AND (p_codigo_hash IS NULL OR p_codigo_hash !~ '^[0-9a-f]{64}$'))
 THEN RETURN QUERY SELECT false,1; RETURN; END IF;
 pref := 'pair:'||p_operacion||':';
 SELECT true AS permitido,0 AS reintentar_en_segundos INTO a;
 SELECT true AS permitido,0 AS reintentar_en_segundos INTO b;
 SELECT true AS permitido,0 AS reintentar_en_segundos INTO c;
 SELECT true AS permitido,0 AS reintentar_en_segundos INTO e;
 SELECT coalesce(r.conteo,0)<10 AS permitido,
   CASE WHEN coalesce(r.conteo,0)<10 THEN 0 ELSE greatest(1,ceil(extract(epoch FROM r.ventana_inicio+interval '15 minutes'-now()))::integer) END AS reintentar_en_segundos
 INTO d FROM (SELECT 1) x LEFT JOIN public.rate_limits r
 ON r.clave='pair:CANJE:caja:'||encode(sha256(convert_to(p_caja,'UTF8')),'hex');
 IF NOT d.permitido AND NOT EXISTS (SELECT 1 FROM public.intentos_emparejamiento WHERE caja_id=p_caja AND resultado='LIMITADO' AND hora>now()-interval '15 minutes') THEN
  INSERT INTO public.intentos_emparejamiento(id_instalacion,caja_id,resultado) VALUES(p_id,p_caja,'LIMITADO');
 END IF;
 IF random()<0.01 THEN
  DELETE FROM public.intentos_emparejamiento WHERE id IN (
   SELECT id FROM public.intentos_emparejamiento WHERE hora<now()-interval '90 days' ORDER BY hora LIMIT 25);
  DELETE FROM public.rate_limits WHERE clave IN (
   SELECT clave FROM public.rate_limits WHERE ventana_inicio<now()-interval '1 day' ORDER BY ventana_inicio LIMIT 25);
 END IF;
 RETURN QUERY SELECT d.permitido,d.reintentar_en_segundos;
END $$;
CREATE OR REPLACE FUNCTION public.controlar_canje_por_codigo(p_ip_hash text,p_id text,p_codigo_hash text)
RETURNS TABLE(permitido boolean,reintentar_en_segundos integer)
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE v_caja text;
BEGIN
 IF p_ip_hash IS NULL OR p_ip_hash !~ '^[0-9a-f]{64}$' OR p_id IS NULL OR char_length(p_id) NOT BETWEEN 8 AND 128
 OR p_codigo_hash IS NULL OR p_codigo_hash !~ '^[0-9a-f]{64}$' THEN RETURN QUERY SELECT false,1; RETURN; END IF;
 SELECT c.caja_id INTO v_caja FROM public.codigos_emparejamiento c WHERE c.codigo_hash=p_codigo_hash AND c.formato=2 LIMIT 1;
 IF NOT FOUND THEN RETURN QUERY SELECT true,0; RETURN; END IF;
 RETURN QUERY SELECT * FROM public.controlar_intento_emparejamiento(p_ip_hash,p_id,v_caja,'CANJE',p_codigo_hash);
END $$;
CREATE OR REPLACE FUNCTION public.purgar_intentos_emparejamiento() RETURNS void
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ BEGIN
 DELETE FROM public.intentos_emparejamiento WHERE hora<now()-interval '90 days';
 DELETE FROM public.rate_limits WHERE ventana_inicio<now()-interval '1 day';
END $$;
CREATE OR REPLACE FUNCTION public.emitir_codigo_emparejamiento(p_caja text,p_hash text,p_admin uuid)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ DECLARE v uuid; BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.administradores_sistema WHERE user_id=p_admin AND activo)
 OR p_hash IS NULL OR p_hash !~ '^[0-9a-f]{64}$' OR p_caja IS NULL OR char_length(p_caja) NOT BETWEEN 1 AND 128
 THEN RAISE EXCEPTION 'Operación no autorizada'; END IF;
 INSERT INTO public.codigos_emparejamiento(caja_id,codigo_hash,vence_en,usado,formato)
 VALUES(p_caja,p_hash,now()+interval '5 minutes',false,2) RETURNING id INTO v; RETURN v;
END $$;
CREATE OR REPLACE FUNCTION public.crear_solicitud_dispositivo(p_caja text,p_id text,p_hash text)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ DECLARE anterior public.dispositivos%ROWTYPE; v uuid; BEGIN
 IF p_hash IS NULL OR p_hash !~ '^[0-9a-f]{64}$' OR p_id IS NULL OR char_length(p_id) NOT BETWEEN 8 AND 128
 OR p_caja IS NULL OR char_length(p_caja) NOT BETWEEN 1 AND 128 THEN RAISE EXCEPTION 'Solicitud inválida'; END IF;
 SELECT * INTO anterior FROM public.dispositivos WHERE caja_id=p_caja AND id_instalacion=p_id AND estado<>'REVOCADO' FOR UPDATE;
 IF FOUND THEN
 IF anterior.estado<>'REQUIERE_REENROLAR' THEN RAISE EXCEPTION 'Solicitud no disponible'; END IF;
 UPDATE public.dispositivos SET estado='REVOCADO',revocado_en=now() WHERE id=anterior.id;
 END IF;
 INSERT INTO public.dispositivos(caja_id,id_instalacion,token_hash,estado,activo,reemplaza_a)
 VALUES(p_caja,p_id,p_hash,'PENDIENTE',false,anterior.id) RETURNING id INTO v; RETURN v;
END $$;
DROP FUNCTION IF EXISTS public.consumir_codigo_emparejamiento(text,text,text);
DROP FUNCTION IF EXISTS public.controlar_canje_por_codigo(text,text,text);
CREATE OR REPLACE FUNCTION public.consumir_codigo_emparejamiento(p_hash text,p_caja text,p_id text,p_token text)
RETURNS TABLE(dispositivo_id uuid,estado text) LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE v_caja text; v uuid; BEGIN
 UPDATE public.codigos_emparejamiento SET usado=true,usado_en=now()
 WHERE codigo_hash=p_hash AND caja_id=p_caja AND formato=2 AND usado=false AND vence_en>now() RETURNING caja_id INTO v_caja;
 IF NOT FOUND THEN PERFORM public.registrar_resultado_emparejamiento(p_id,'RECHAZADO',p_caja); RETURN; END IF;
 BEGIN v := public.crear_solicitud_dispositivo(v_caja,p_id,p_token);
 EXCEPTION WHEN OTHERS THEN PERFORM public.registrar_resultado_emparejamiento(p_id,'RECHAZADO',p_caja); RETURN; END;
 PERFORM public.registrar_resultado_emparejamiento(p_id,'SOLICITADO',p_caja); RETURN QUERY SELECT v,'PENDIENTE'::text;
END $$;
-- Única función RPC pública (solo service_role) para canjear un código de emparejamiento.
-- Resuelve la caja desde el código, aplica límites, registra TODO fallo (incluidos inexistentes)
-- en el bucket global suave y devuelve siempre la misma forma de respuesta (ok, estado).
CREATE OR REPLACE FUNCTION public.canjear_codigo(p_ip_hash text,p_id text,p_hash text,p_token text)
RETURNS TABLE(ok boolean,estado text) LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$
DECLARE v_caja text; v_lim record; v_res record;
BEGIN
 IF p_ip_hash IS NULL OR p_ip_hash !~ '^[0-9a-f]{64}$'
 OR p_id IS NULL OR char_length(p_id) NOT BETWEEN 8 AND 128
 OR p_hash IS NULL OR p_hash !~ '^[0-9a-f]{64}$'
 OR p_token IS NULL OR p_token !~ '^[0-9a-f]{64}$' THEN
  RETURN QUERY SELECT false,NULL::text;
  RETURN;
 END IF;
 SELECT c.caja_id INTO v_caja FROM public.codigos_emparejamiento c
 WHERE c.codigo_hash=p_hash AND c.formato=2 LIMIT 1;
 IF NOT FOUND THEN
  PERFORM public.registrar_resultado_emparejamiento(p_id,'RECHAZADO',NULL);
  RETURN QUERY SELECT false,NULL::text;
  RETURN;
 END IF;
 SELECT * INTO v_lim FROM public.controlar_intento_emparejamiento(p_ip_hash,p_id,v_caja,'CANJE',p_hash);
 IF NOT coalesce(v_lim.permitido,false) THEN
  PERFORM public.registrar_resultado_emparejamiento(p_id,'RECHAZADO',v_caja);
  RETURN QUERY SELECT false,NULL::text;
  RETURN;
 END IF;
 SELECT * INTO v_res FROM public.consumir_codigo_emparejamiento(p_hash,v_caja,p_id,p_token);
 IF NOT FOUND THEN
  RETURN QUERY SELECT false,NULL::text;
 ELSE
  RETURN QUERY SELECT true,v_res.estado;
 END IF;
END $$;
-- El backend aporta únicamente el uid obtenido del JWT verificado.
CREATE OR REPLACE FUNCTION public.solicitar_vinculacion_sesion(p_uid uuid,p_caja text,p_autorizante text,p_id text,p_token text)
RETURNS uuid LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ DECLARE v uuid; BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.membresias_auth WHERE user_id=p_uid AND caja=p_caja AND activo AND cargo IN ('PRESIDENTE','TESORERO'))
 OR NOT EXISTS(SELECT 1 FROM public.dispositivos WHERE caja_id=p_caja AND token_hash=p_autorizante AND estado='APROBADO')
 THEN PERFORM public.registrar_resultado_emparejamiento(p_id,'RECHAZADO',p_caja); RETURN NULL; END IF;
 v := public.crear_solicitud_dispositivo(p_caja,p_id,p_token);
 PERFORM public.registrar_resultado_emparejamiento(p_id,'SOLICITADO',p_caja); RETURN v;
END $$;
CREATE OR REPLACE FUNCTION public.aprobar_dispositivo(p_id uuid,p_admin uuid) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.administradores_sistema WHERE user_id=p_admin AND activo) THEN RETURN false; END IF;
 UPDATE public.dispositivos SET estado='APROBADO',aprobado_por=p_admin,aprobado_en=now(),activo=true
 WHERE id=p_id AND estado='PENDIENTE' AND creado_en>now()-interval '7 days'; RETURN FOUND;
END $$;
CREATE OR REPLACE FUNCTION public.revocar_dispositivo(p_id uuid,p_admin uuid) RETURNS boolean
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM public.administradores_sistema WHERE user_id=p_admin AND activo) THEN RETURN false; END IF;
 UPDATE public.dispositivos SET estado='REVOCADO',revocado_por=p_admin,revocado_en=now(),activo=false
 WHERE id=p_id AND estado<>'REVOCADO'; RETURN FOUND;
END $$;
CREATE OR REPLACE FUNCTION public.estado_dispositivo(p_hash text)
RETURNS TABLE(dispositivo_id uuid,estado text,caja_id text)
LANGUAGE plpgsql SECURITY DEFINER SET search_path='' AS $$ BEGIN
 IF p_hash IS NULL OR p_hash !~ '^[0-9a-f]{64}$' THEN RETURN; END IF;
 UPDATE public.dispositivos d SET estado='REVOCADO',activo=false,revocado_en=now()
 WHERE d.token_hash=p_hash AND d.estado='PENDIENTE' AND d.creado_en<=now()-interval '7 days';
 RETURN QUERY SELECT d.id,d.estado,d.caja_id FROM public.dispositivos d WHERE d.token_hash=p_hash;
END $$;
CREATE OR REPLACE FUNCTION public.dispositivo_para_sync(p_hash text,p_caja text) RETURNS uuid
LANGUAGE sql STABLE SECURITY DEFINER SET search_path='' AS $$
 SELECT id FROM public.dispositivos WHERE token_hash=p_hash AND caja_id=p_caja AND estado='APROBADO' AND token_hash IS NOT NULL
$$;
DO $$ DECLARE f regprocedure; BEGIN
 FOR f IN SELECT p.oid::regprocedure FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' LOOP
  EXECUTE format('REVOKE ALL ON FUNCTION %s FROM PUBLIC, anon, authenticated',f);
  EXECUTE format('GRANT EXECUTE ON FUNCTION %s TO service_role',f);
 END LOOP;
END $$;
DO $$ BEGIN
 IF EXISTS (SELECT 1 FROM pg_extension WHERE extname='pg_cron') THEN
  PERFORM cron.unschedule(jobid) FROM cron.job WHERE jobname='sircac-purgar-intentos-emparejamiento';
  PERFORM cron.schedule('sircac-purgar-intentos-emparejamiento','15 3 * * *','SELECT public.purgar_intentos_emparejamiento()');
 ELSE RAISE NOTICE 'pg_cron no está instalada; la purga queda sin programar'; END IF;
END $$;
COMMIT;
