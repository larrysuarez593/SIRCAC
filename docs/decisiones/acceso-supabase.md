# Acceso con Supabase

La pantalla inicial autentica con correo y contraseña de Supabase Auth. Después se valida la membresía activa de caja y DNI mediante RLS y se conserva el PIN local y el cierre por inactividad. La sesión remota vive en memoria hasta su vencimiento. Al salir se descarta el token localmente.

## Aprovisionamiento

1. Aplicar la migración de membresías y crear usuarios desde Supabase Auth con confirmación de correo.
2. Un administrador de la base registra el UUID del usuario, el DNI y el nombre exacto de la caja en public.membresias_auth. Solo el administrador puede modificar estas filas.
3. Configurar SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY en local.properties. Nunca incluir claves secretas en el APK.
4. Iniciar sesión con el correo de Supabase y luego con DNI, caja y PIN. El alta inicial también requiere una membresía correspondiente.

La autorización se consulta al iniciar la sesión local. Una revocación se hace efectiva al volver a ingresar o al vencer la sesión remota. La sincronización mantiene su autenticación independiente mediante el token de dispositivo existente. El acceso requiere conexión para iniciar sesión y no se renueva automáticamente.
