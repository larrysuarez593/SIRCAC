-- Ejecutar como postgres en una base de pruebas aislada después de 001–003.
-- Usa auth.users simulada en PostgreSQL local; en Supabase usar una cuenta
-- de prueba existente o adaptar la creación del usuario de prueba.
BEGIN;
DO $test$
DECLARE
    a uuid := gen_random_uuid();
    d uuid := gen_random_uuid();
    pendiente uuid := gen_random_uuid();
    h public.hash_contrasena_v3 :=
        ('v3$pbkdf2-sha256$600000$' || repeat('a',32) || '$' || repeat('b',64))::public.hash_contrasena_v3;
    v bigint;
BEGIN
    IF has_table_privilege('anon','public.credenciales_socios','SELECT')
       OR has_table_privilege('authenticated','public.credenciales_socios','SELECT')
       OR has_table_privilege('service_role','public.credenciales_socios','UPDATE')
       OR has_function_privilege('anon','public.cambiar_credencial(uuid,text,text,public.hash_contrasena_v3)','EXECUTE')
       OR has_function_privilege('authenticated','public.emitir_codigo_activacion(uuid,uuid,text,text)','EXECUTE')
    THEN RAISE EXCEPTION 'Privilegios abiertos'; END IF;

    INSERT INTO auth.users(id) VALUES(a);
    INSERT INTO public.cajas(id) VALUES('test-caja');
    INSERT INTO public.socios(caja_id,id) VALUES('test-caja','s1'),('test-caja','s2');
    INSERT INTO public.administradores_caja(caja_id,usuario_id) VALUES('test-caja',a);
    INSERT INTO public.dispositivos(id,caja_id,id_instalacion,token_hash)
    VALUES(d,'test-caja','test-install-1',repeat('1',64)),
          (pendiente,'test-caja','test-install-2',repeat('2',64));
    PERFORM public.aprobar_dispositivo(a,d);
    PERFORM public.gestionar_dispositivo(a,d,'ASIGNAR','s1');
    PERFORM public.gestionar_dispositivo(a,d,'ASIGNAR','s2');
    PERFORM public.emitir_codigo_activacion(a,d,'s1',repeat('3',64));
    PERFORM public.emitir_codigo_activacion(a,d,'s1',repeat('4',64));
    IF public.codigo_activacion_valido(d,'s1',repeat('3',64))
       OR public.codigo_activacion_valido(d,'s2',repeat('4',64))
       OR public.codigo_activacion_valido(pendiente,'s1',repeat('4',64))
    THEN RAISE EXCEPTION 'Código incorrecto aceptado'; END IF;

    v := public.cambiar_credencial(d,'s1',repeat('4',64),h);
    IF v <> 1 THEN RAISE EXCEPTION 'Versión incorrecta'; END IF;
    BEGIN
        PERFORM public.cambiar_credencial(d,'s1',repeat('4',64),h);
        RAISE EXCEPTION 'Reutilización aceptada';
    EXCEPTION WHEN raise_exception THEN
        IF SQLERRM = 'Reutilización aceptada' THEN RAISE; END IF;
    END;
    IF (SELECT count(*) FROM public.obtener_credenciales_dispositivo(d)) <> 1
       OR (SELECT count(*) FROM public.obtener_credenciales_dispositivo(pendiente)) <> 0
    THEN RAISE EXCEPTION 'Descarga incorrecta'; END IF;

    PERFORM public.emitir_codigo_activacion(a,d,'s1',repeat('5',64));
    UPDATE public.administradores_caja SET activo=false WHERE usuario_id=a;
    IF public.codigo_activacion_valido(d,'s1',repeat('5',64))
    THEN RAISE EXCEPTION 'Administrador inactivo aceptado'; END IF;
    UPDATE public.administradores_caja SET activo=true WHERE usuario_id=a;

    PERFORM public.gestionar_dispositivo(a,d,'DESASIGNAR','s1');
    IF (SELECT count(*) FROM public.obtener_credenciales_dispositivo(d)) <> 0
    THEN RAISE EXCEPTION 'Desasignación incorrecta'; END IF;
    PERFORM public.dar_baja_socio(a,'test-caja','s2');
    PERFORM public.gestionar_dispositivo(a,d,'REVOCAR');
    IF (SELECT count(*) FROM public.obtener_credenciales_dispositivo(d)) <> 0
    THEN RAISE EXCEPTION 'Revocación incorrecta'; END IF;
END;
$test$;
ROLLBACK;
