-- Solo PostgreSQL 16 vacío y desechable, como superusuario. Requiere dblink.
\set ON_ERROR_STOP on
DO $$ BEGIN
 IF to_regnamespace('auth') IS NOT NULL OR to_regclass('public.dispositivos') IS NOT NULL THEN
 RAISE EXCEPTION 'Use una base vacía'; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='anon') THEN CREATE ROLE anon; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='authenticated') THEN CREATE ROLE authenticated; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='service_role') THEN CREATE ROLE service_role BYPASSRLS; END IF;
END $$;
CREATE EXTENSION IF NOT EXISTS dblink WITH SCHEMA public;
CREATE SCHEMA auth;
CREATE TABLE auth.users(id uuid PRIMARY KEY);
CREATE FUNCTION auth.uid() RETURNS uuid LANGUAGE sql STABLE AS
 $$ SELECT (nullif(current_setting('request.jwt.claims',true),'')::jsonb->>'sub')::uuid $$;
GRANT USAGE ON SCHEMA auth TO authenticated,anon;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO anon,authenticated;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO anon,authenticated;
\ir ../migrations/001_sync_inicial.sql
\ir ../migrations/002_hardening_seguridad.sql
\ir ../migrations/20261219191949_auth_route_memberships.sql
ALTER TABLE public.dispositivos ALTER COLUMN token_hash DROP NOT NULL;
INSERT INTO public.dispositivos(caja_id,id_instalacion,token_hash,activo) VALUES
 ('caja-1','legacy-valid',repeat('1',64),true),('caja-1','legacy-null',NULL,true),
 ('caja-1','legacy-revoked',repeat('2',64),false);
\ir ../migrations/20261219210000_emparejamiento_pendiente.sql
CREATE FUNCTION pg_temp.exigir(ok boolean, nombre text) RETURNS void LANGUAGE plpgsql AS $$ BEGIN
 IF ok IS DISTINCT FROM true THEN RAISE EXCEPTION 'Fallo: %',nombre; END IF;
 RAISE NOTICE 'OK: %',nombre;
END $$;
SELECT pg_temp.exigir((SELECT estado='REQUIERE_REENROLAR' FROM public.dispositivos WHERE id_instalacion='legacy-null'),'legacy sin hash requiere reenrolamiento');
SELECT pg_temp.exigir((SELECT estado='REQUIERE_REENROLAR' FROM public.dispositivos WHERE id_instalacion='legacy-valid'),'token histórico inferior a 256 bits requiere reenrolamiento');
SELECT pg_temp.exigir(public.dispositivo_para_sync(NULL,'caja-1') IS NULL,'token nulo no sincroniza');
INSERT INTO auth.users VALUES ('00000000-0000-0000-0000-000000000001'),('00000000-0000-0000-0000-000000000002'),('00000000-0000-0000-0000-000000000003');
INSERT INTO public.administradores_sistema VALUES ('00000000-0000-0000-0000-000000000001',true);
INSERT INTO public.membresias_auth(user_id,dni,caja,cargo) VALUES
 ('00000000-0000-0000-0000-000000000002','dni-1','caja-1','PRESIDENTE'),
 ('00000000-0000-0000-0000-000000000003','dni-2','caja-2','TESORERO');
SET ROLE authenticated;
SELECT set_config('request.jwt.claims','{"sub":"00000000-0000-0000-0000-000000000002","role":"authenticated"}',false);
DO $$ BEGIN
 IF (SELECT count(*) FROM public.membresias_auth)<>1 THEN RAISE EXCEPTION 'RLS'; END IF;
 RAISE NOTICE 'OK: RLS membresias_auth muestra solo la propia';
END $$;
SELECT set_config('request.jwt.claims','{"sub":"00000000-0000-0000-0000-000000000099","role":"authenticated"}',false);
DO $$ BEGIN
 IF EXISTS(SELECT 1 FROM public.membresias_auth) THEN RAISE EXCEPTION 'Sin membresía visible'; END IF;
 RAISE NOTICE 'OK: usuario sin membresía no ve filas';
END $$;
SELECT set_config('request.jwt.claims','{"sub":"00000000-0000-0000-0000-000000000002","role":"authenticated"}',false);
DO $$ BEGIN
 IF EXISTS(SELECT 1 FROM public.membresias_auth WHERE caja='caja-2') THEN RAISE EXCEPTION 'Otra caja visible'; END IF;
 RAISE NOTICE 'OK: usuario no ve membresías de otra caja';
END $$;
RESET ROLE;
SET ROLE anon;
DO $$ DECLARE t text; BEGIN
 FOREACH t IN ARRAY ARRAY['codigos_emparejamiento','dispositivos','intentos_emparejamiento','rate_limits','membresias_auth'] LOOP
 BEGIN EXECUTE format('SELECT * FROM public.%I LIMIT 1',t); RAISE EXCEPTION 'SELECT permitido'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 BEGIN EXECUTE format('INSERT INTO public.%I DEFAULT VALUES',t); RAISE EXCEPTION 'INSERT permitido'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 END LOOP;
 BEGIN PERFORM public.aprobar_dispositivo(NULL,NULL); RAISE EXCEPTION 'RPC permitida'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 RAISE NOTICE 'OK: anon sin SELECT, INSERT ni RPC privilegiadas';
END $$;
RESET ROLE;
-- Comprobar todos los permisos DML y RPC para ambos roles.
DO $$ DECLARE r text; t text; f text; op text; BEGIN
 FOREACH r IN ARRAY ARRAY['anon','authenticated'] LOOP
  FOREACH t IN ARRAY ARRAY['codigos_emparejamiento','dispositivos','intentos_emparejamiento','rate_limits'] LOOP
   FOREACH op IN ARRAY ARRAY['SELECT','INSERT','UPDATE','DELETE'] LOOP
    IF has_table_privilege(r,'public.'||t,op) THEN RAISE EXCEPTION '% tiene % en %',r,op,t; END IF;
   END LOOP;
  END LOOP;
  FOREACH f IN ARRAY ARRAY['public.consumir_codigo_emparejamiento(text,text,text,text)',
   'public.aprobar_dispositivo(uuid,uuid)','public.revocar_dispositivo(uuid,uuid)',
   'public.solicitar_vinculacion_sesion(uuid,text,text,text,text)'] LOOP
   IF has_function_privilege(r,f,'EXECUTE') THEN RAISE EXCEPTION '% ejecuta %',r,f; END IF;
  END LOOP;
 END LOOP;
 RAISE NOTICE 'OK: anon y authenticated sin DML ni EXECUTE en tablas/RPC internas';
END $$;
SET ROLE authenticated;
DO $$ BEGIN
 BEGIN PERFORM public.consumir_codigo_emparejamiento(NULL,NULL,NULL,NULL);
 RAISE EXCEPTION 'Canje permitido'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 BEGIN PERFORM public.revocar_dispositivo(NULL,NULL);
 RAISE EXCEPTION 'Revocación permitida'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 RAISE NOTICE 'OK: authenticated sin canje ni revocación directa';
END $$;
RESET ROLE;
SELECT pg_temp.exigir(NOT has_function_privilege('authenticated','public.aprobar_dispositivo(uuid,uuid)','EXECUTE'),'RPC authenticated');
SELECT public.emitir_codigo_emparejamiento('caja-1',repeat('a',64),'00000000-0000-0000-0000-000000000001');
CREATE TEMP TABLE nuevo AS SELECT * FROM public.consumir_codigo_emparejamiento(repeat('a',64),'caja-1','legacy-null',repeat('3',64));
SELECT pg_temp.exigir((SELECT n.estado='PENDIENTE' AND o.estado='REVOCADO' FROM public.dispositivos n
 JOIN public.dispositivos o ON o.id=n.reemplaza_a WHERE n.id=(SELECT dispositivo_id FROM nuevo)),'reenrolamiento');
SELECT pg_temp.exigir((SELECT count(*)=0 FROM public.consumir_codigo_emparejamiento(repeat('a',64),'caja-1','otro-id-1',repeat('4',64))),'reuso');
SELECT pg_temp.exigir(public.dispositivo_para_sync(repeat('3',64),'caja-1') IS NULL,'pendiente');
SELECT pg_temp.exigir(public.aprobar_dispositivo((SELECT dispositivo_id FROM nuevo),'00000000-0000-0000-0000-000000000001'),'aprobar');
SELECT pg_temp.exigir(public.revocar_dispositivo((SELECT dispositivo_id FROM nuevo),'00000000-0000-0000-0000-000000000001'),'revocar');
SELECT pg_temp.exigir(public.dispositivo_para_sync(repeat('3',64),'caja-1') IS NULL,'secreto revocado');
SELECT pg_temp.exigir(NOT public.aprobar_dispositivo((SELECT dispositivo_id FROM nuevo),'00000000-0000-0000-0000-000000000001'),'terminal');
SELECT public.emitir_codigo_emparejamiento('caja-exp',repeat('6',64),'00000000-0000-0000-0000-000000000001');
UPDATE public.codigos_emparejamiento SET vence_en=now()-interval '1 second' WHERE codigo_hash=repeat('6',64);
SELECT pg_temp.exigir((SELECT count(*)=0 FROM public.consumir_codigo_emparejamiento(repeat('6',64),'caja-exp','codigo-exp',repeat('7',64))),'código vencido rechazado');
SELECT pg_temp.exigir(EXISTS(SELECT 1 FROM public.intentos_emparejamiento WHERE caja_id='caja-exp' AND id_instalacion='codigo-exp' AND resultado='RECHAZADO'),'fallo por caja registrado');
UPDATE public.membresias_auth SET activo=false;
SELECT pg_temp.exigir(public.solicitar_vinculacion_sesion('00000000-0000-0000-0000-000000000002',
 'caja-1',repeat('1',64),'sesion-rev',repeat('5',64)) IS NULL,'membresía revocada');
UPDATE public.membresias_auth SET activo=true;
SELECT pg_temp.exigir(public.solicitar_vinculacion_sesion('00000000-0000-0000-0000-000000000002',
 'caja-2',repeat('1',64),'sesion-otra',repeat('5',64)) IS NULL,'otra caja');
DO $$ DECLARE i integer; ok boolean; BEGIN
 FOR i IN 1..12 LOOP PERFORM public.registrar_resultado_emparejamiento('exitos-01','SOLICITADO','caja-exitosa'); END LOOP;
 SELECT permitido INTO ok FROM public.controlar_intento_emparejamiento(repeat('c',64),'exitos-01','caja-exitosa','CANJE',repeat('d',64));
 PERFORM pg_temp.exigir(ok,'éxitos no consumen el límite por caja');
 FOR i IN 1..12 LOOP
  SELECT permitido INTO ok FROM public.controlar_intento_emparejamiento(repeat('c',64),'limite-01','caja-limit','CANJE',repeat('d',64));
  IF i<=10 THEN PERFORM pg_temp.exigir(ok,'diez consultas permitidas'); ELSE PERFORM pg_temp.exigir(NOT ok,'bloqueo por fallos'); END IF;
  IF i<=11 THEN PERFORM public.registrar_resultado_emparejamiento('limite-01','RECHAZADO','caja-limit'); END IF;
 END LOOP;
 PERFORM pg_temp.exigir((SELECT count(*)=1 FROM public.intentos_emparejamiento WHERE caja_id='caja-limit' AND resultado='LIMITADO'),'LIMITADO una vez por caja/ventana');
 SELECT permitido INTO ok FROM public.controlar_intento_emparejamiento(repeat('c',64),'otra-caja','caja-no-limit','CANJE',repeat('d',64));
 PERFORM pg_temp.exigir(ok,'fallos de una caja no bloquean otra caja');
END $$;
CREATE EXTENSION IF NOT EXISTS dblink WITH SCHEMA public;
\if :{?conexion}
\else
SELECT format('dbname=%L host=%L port=%L user=%L',current_database(),split_part(current_setting('unix_socket_directories'),',',1),current_setting('port'),current_user) AS conexion \gset
\endif
SELECT public.emitir_codigo_emparejamiento('caja-1',repeat('e',64),'00000000-0000-0000-0000-000000000001');
SELECT dblink_connect('a', :'conexion');
SELECT dblink_connect('b', :'conexion'||' application_name=sircac_canjes_b');
SELECT dblink_exec('a','BEGIN');
CREATE TEMP TABLE resultado_a AS SELECT * FROM dblink('a',
 $$ SELECT * FROM public.consumir_codigo_emparejamiento(repeat('e',64),'caja-1','concurrente-a',repeat('a',64)) $$) AS t(id uuid,estado text);
SELECT dblink_send_query('b',
 $$ SELECT * FROM public.consumir_codigo_emparejamiento(repeat('e',64),'caja-1','concurrente-b',repeat('b',64)) $$);
DO $$ DECLARE i integer; bloqueado boolean:=false; BEGIN FOR i IN 1..100 LOOP
 PERFORM pg_stat_clear_snapshot();
 SELECT EXISTS(SELECT 1 FROM pg_stat_activity WHERE application_name='sircac_canjes_b' AND wait_event_type='Lock') INTO bloqueado;
 EXIT WHEN bloqueado; PERFORM pg_sleep(0.05); END LOOP;
 PERFORM pg_temp.exigir(bloqueado,'B espera a A'); END $$;
SELECT dblink_exec('a','COMMIT');
CREATE TEMP TABLE resultado_b AS SELECT * FROM dblink_get_result('b') AS t(id uuid,estado text);
SELECT pg_temp.exigir((SELECT count(*)=1 FROM resultado_a) AND (SELECT count(*)=0 FROM resultado_b),'canje único');
SELECT dblink_disconnect('a'); SELECT dblink_disconnect('b');
-- UNIQUE: token_hash ya es UNIQUE en 001 (permite múltiples NULL); 003 agrega la unicidad de (caja_id,codigo_hash).
SELECT pg_temp.exigir(EXISTS(SELECT 1 FROM pg_constraint WHERE conrelid='public.dispositivos'::regclass AND contype='u' AND pg_get_constraintdef(oid) LIKE '%token_hash%'),'UNIQUE token_hash de 001');
SELECT pg_temp.exigir(EXISTS(SELECT 1 FROM pg_indexes WHERE schemaname='public' AND indexname='codigos_caja_codigo_hash_uq'),'UNIQUE caja_id,codigo_hash');
DO $$ DECLARE caja_rechazada boolean:=false; token_rechazado boolean:=false; BEGIN
 BEGIN INSERT INTO public.codigos_emparejamiento(caja_id,codigo_hash,vence_en) VALUES('caja-1',repeat('f',64),now()+interval '1 minute'),('caja-1',repeat('f',64),now()+interval '1 minute');
 EXCEPTION WHEN unique_violation THEN caja_rechazada:=true; END;
 BEGIN INSERT INTO public.dispositivos(caja_id,id_instalacion,token_hash) VALUES('caja-1','uniq-legacy-1',repeat('9',64)),('caja-1','uniq-legacy-2',repeat('9',64));
 EXCEPTION WHEN unique_violation THEN token_rechazado:=true; END;
 PERFORM pg_temp.exigir(caja_rechazada,'UNIQUE caja_id,codigo_hash rechaza duplicado');
 PERFORM pg_temp.exigir(token_rechazado,'UNIQUE token_hash no nulo rechaza duplicado');
END $$;

-- Transiciones, vencimiento, cargo y shape de permisos.
DO $$ DECLARE d uuid; rechazado boolean:=false; BEGIN
 SELECT dispositivo_id INTO d FROM nuevo;
 BEGIN UPDATE public.dispositivos SET estado='APROBADO',activo=true,aprobado_por='00000000-0000-0000-0000-000000000001',aprobado_en=now() WHERE id=d;
 EXCEPTION WHEN raise_exception THEN rechazado:=true;
 END;
 PERFORM pg_temp.exigir(rechazado,'trigger bloquea UPDATE directo REVOCADO -> APROBADO');
END $$;
INSERT INTO public.dispositivos(caja_id,id_instalacion,token_hash,estado,activo) VALUES ('caja-exp','expirado-01',repeat('8',64),'PENDIENTE',false);
DO $$ BEGIN
 ALTER TABLE public.dispositivos DISABLE TRIGGER trg_controlar_estado_dispositivo;
 BEGIN
  UPDATE public.dispositivos SET creado_en=now()-interval '8 days' WHERE id_instalacion='expirado-01';
 EXCEPTION WHEN OTHERS THEN
  ALTER TABLE public.dispositivos ENABLE TRIGGER trg_controlar_estado_dispositivo;
  RAISE;
 END;
 ALTER TABLE public.dispositivos ENABLE TRIGGER trg_controlar_estado_dispositivo;
 RAISE NOTICE 'OK: trigger desactivado solo durante UPDATE y reactivado';
END $$;
SELECT pg_temp.exigir((SELECT tgenabled='O' FROM pg_trigger WHERE tgrelid='public.dispositivos'::regclass AND tgname='trg_controlar_estado_dispositivo' AND NOT tgisinternal),'trigger reactivado tras envejecer PENDIENTE');
SELECT pg_temp.exigir(NOT public.aprobar_dispositivo((SELECT id FROM public.dispositivos WHERE id_instalacion='expirado-01'),'00000000-0000-0000-0000-000000000001'),'pendiente vencido no aprobable');
DO $$ DECLARE rechazado boolean:=false; BEGIN
 BEGIN INSERT INTO public.membresias_auth(user_id,dni,caja,cargo) VALUES('00000000-0000-0000-0000-000000000002','dni-bad','caja-1','CARGO_INVALIDO');
 EXCEPTION WHEN check_violation THEN rechazado:=true; END;
 PERFORM pg_temp.exigir(rechazado,'cargo inválido rechazado por CHECK');
END $$;
SELECT pg_temp.exigir((SELECT cargo='PRESIDENTE' FROM public.membresias_auth WHERE dni='dni-1'),'Cargo.java vinculado');
DO $$ DECLARE r text; BEGIN
 FOREACH r IN ARRAY ARRAY['anon','authenticated'] LOOP
  PERFORM pg_temp.exigir(NOT EXISTS (SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' AND has_function_privilege(r,p.oid,'EXECUTE')),r||' sin EXECUTE en todas las funciones public');
 END LOOP;
 PERFORM pg_temp.exigir(NOT EXISTS (SELECT 1 FROM pg_proc p JOIN pg_namespace n ON n.oid=p.pronamespace WHERE n.nspname='public' AND NOT has_function_privilege('service_role',p.oid,'EXECUTE')),'service_role ejecuta todas las funciones public');
 PERFORM pg_temp.exigir(NOT has_table_privilege('service_role','public.administradores_sistema','INSERT'),'service_role sin INSERT en administradores_sistema');
END $$;
SET ROLE service_role;
DO $$ BEGIN
 BEGIN INSERT INTO public.administradores_sistema(user_id) VALUES('00000000-0000-0000-0000-000000000003'); RAISE EXCEPTION 'service_role insertó administrador'; EXCEPTION WHEN insufficient_privilege THEN NULL; END;
 RAISE NOTICE 'OK: service_role bloqueado al insertar en administradores_sistema';
END $$;
RESET ROLE;
SELECT pg_temp.exigir(NOT EXISTS(SELECT 1 FROM public.administradores_sistema WHERE user_id='00000000-0000-0000-0000-000000000003'),'service_role no inserta en administradores_sistema');
SELECT pg_temp.exigir(to_regprocedure('public.consumir_codigo_emparejamiento(text,text,text)') IS NULL,'sobrecarga de 3 argumentos eliminada');
SELECT pg_temp.exigir(to_regprocedure('public.controlar_canje_por_codigo(text,text,text)') IS NULL,'controlar_canje_por_codigo eliminado');
SELECT pg_temp.exigir(to_regprocedure('public.canjear_codigo(text,text,text,text)') IS NOT NULL,'canjear_codigo disponible');
SELECT public.emitir_codigo_emparejamiento('caja-canje',repeat('1',63)||'a','00000000-0000-0000-0000-000000000001');
CREATE TEMP TABLE canje_ok AS SELECT * FROM public.canjear_codigo(repeat('c',64),'canje-ok-01',repeat('1',63)||'a',repeat('2',63)||'a');
SELECT pg_temp.exigir((SELECT count(*)=1 AND bool_and(ok AND estado='PENDIENTE') FROM canje_ok),'canjear_codigo válido devuelve ok=true y estado=PENDIENTE');
CREATE TEMP TABLE canje_reuso AS SELECT * FROM public.canjear_codigo(repeat('c',64),'canje-ok-02',repeat('1',63)||'a',repeat('2',63)||'b');
SELECT pg_temp.exigir((SELECT count(*)=1 AND bool_and(NOT ok AND estado IS NULL) FROM canje_reuso),'canjear_codigo reusado devuelve ok=false sin filtrar caja');
CREATE TEMP TABLE canje_inexistente AS SELECT * FROM public.canjear_codigo(repeat('c',64),'canje-miss-1',repeat('0',63)||'f',repeat('2',63)||'c');
SELECT pg_temp.exigir((SELECT count(*)=1 AND bool_and(NOT ok AND estado IS NULL) FROM canje_inexistente),'canjear_codigo inexistente devuelve la misma forma');
SELECT pg_temp.exigir(EXISTS(SELECT 1 FROM public.intentos_emparejamiento WHERE id_instalacion='canje-miss-1' AND caja_id IS NULL AND resultado='RECHAZADO'),'código inexistente registrado en intentos');
SELECT pg_temp.exigir(EXISTS(SELECT 1 FROM public.rate_limits WHERE clave='pair:CANJE:global:fallos' AND conteo>=1),'fallo de código inexistente registrado en bucket global');
DO $$ DECLARE i integer; ok_valid boolean; BEGIN
 FOR i IN 1..205 LOOP
  PERFORM public.registrar_resultado_emparejamiento('spray-global','RECHAZADO',NULL);
 END LOOP;
 PERFORM pg_temp.exigir(EXISTS(SELECT 1 FROM public.intentos_emparejamiento WHERE caja_id IS NULL AND resultado='LIMITADO'),'umbral suave global registra LIMITADO');
 PERFORM public.emitir_codigo_emparejamiento('caja-legit',repeat('4',63)||'a','00000000-0000-0000-0000-000000000001');
 SELECT ok INTO ok_valid FROM public.canjear_codigo(repeat('c',64),'legit-0001',repeat('4',63)||'a',repeat('5',63)||'a');
 PERFORM pg_temp.exigir(ok_valid,'umbral suave global no bloquea a usuario legítimo');
END $$;
SELECT pg_temp.exigir((SELECT tgenabled='O' FROM pg_trigger WHERE tgrelid='public.dispositivos'::regclass AND tgname='trg_controlar_estado_dispositivo' AND NOT tgisinternal),'trigger de dispositivo activo al final');
SELECT 'Pruebas 003 correctas' AS resultado;
