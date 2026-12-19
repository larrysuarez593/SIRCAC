# Acceso con Supabase

La pantalla inicial autentica con correo y contraseña de Supabase Auth. Después se valida la membresía activa de caja y DNI mediante RLS y se conserva el PIN local y el cierre por inactividad. La sesión remota vive en memoria hasta su vencimiento. Al salir se descarta el token localmente.

## Aprovisionamiento

1. Aplicar la migración de membresías y crear usuarios desde Supabase Auth con confirmación de correo.
2. Un administrador de la base registra el UUID del usuario, el DNI y el nombre exacto de la caja en public.membresias_auth. Solo el administrador puede modificar estas filas.
3. Configurar SUPABASE_URL y SUPABASE_PUBLISHABLE_KEY en local.properties. Nunca incluir claves secretas en el APK.
4. Iniciar sesión con el correo de Supabase y luego con DNI, caja y PIN. El alta inicial también requiere una membresía correspondiente.

La autorización se consulta al iniciar la sesión local y se vuelve a consultar cada 60 segundos mientras la sesión está abierta. Una membresía desactivada cierra la sesión al recibir la respuesta. Si falla la conexión, se conserva la sesión hasta su vencimiento remoto o cierre por inactividad y se reintenta en la siguiente revisión. La sincronización mantiene su autenticación independiente mediante el token de dispositivo existente. El acceso requiere conexión para iniciar sesión y no se renueva automáticamente.


## Flujo previsto para instalaciones nuevas

1. El socio inicia sesión con correo y contraseña mediante Supabase Auth por HTTPS. Supabase valida la contraseña y devuelve una sesión con JWT.
2. La app consulta la membresía activa de la caja y el DNI. Una vez confirmada, genera un verificador local de la contraseña con sal aleatoria y una función de derivación resistente a intentos offline. Lo guarda protegido mediante el almacenamiento cifrado de Android. La contraseña se descarta después de usarla.
3. En una instalación ya autorizada, el verificador local permite comprobar la contraseña sin conexión. La sesión conserva los permisos de la última autorización conocida y queda sujeta al cierre por inactividad. La vigencia máxima offline requiere una decisión e implementación explícitas.
4. Al recuperar conexión, la app valida la sesión remota y la membresía antes de descargar datos. El servidor determina la caja, el socio y los permisos vigentes a partir de la identidad autenticada.
5. El servidor devuelve únicamente las filas autorizadas para ese usuario. La autorización debe aplicarse en cada descarga, incluso cuando el cliente solicite otro socio o caja. Una baja confirmada cierra la sesión local y debe retirar los datos que dejaron de estar autorizados según la política de almacenamiento local.

Supabase Auth recibe la contraseña por HTTPS y administra su propio hash. El verificador local es independiente y nunca se utiliza como contraseña de Supabase ni como token de acceso. El primer acceso requiere conexión.

## Estado de implementación

La app actual utiliza Supabase Auth, comprueba `membresias_auth` y conserva el PIN local. La revalidación de membresía durante la sesión ocurre cada 60 segundos. Ante un fallo de conexión se conserva la sesión hasta su vencimiento o cierre por inactividad.

La sustitución del PIN por el verificador local de contraseña, la vigencia máxima offline y la descarga por permisos individuales quedan pendientes. Las propuestas de `docs/propuestas/credenciales-revision/` son material de diseño y requieren adaptación al modelo de Supabase Auth vigente.
