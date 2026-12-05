# StudyPulse - entrega de Evidencia Integradora

## Contenido
- `Reporte_StudyPulse.docx`: reporte editable con portada, índice, explicación técnica, conclusiones modelo y guion de video.
- Código fuente Android Kotlin en `app/src/main`.
- `Evidencias_Pendientes.md`: lista de capturas y pruebas reales que deben anexarse.

## Configuración obligatoria antes de ejecutar
1. Abrir la carpeta raíz del proyecto en Android Studio.
2. En Firebase Console crear/seleccionar un proyecto Android con package `com.example.basededatos`.
3. Descargar `google-services.json` y colocarlo en `app/google-services.json`.
4. En Firebase Authentication habilitar Google y Email/Password. El acceso con correo y contraseña existente usa almacenamiento local SQLite; no debe presentarse como Firebase Authentication. Google y Facebook se autentican con Firebase.
5. Configurar el SHA-1/SHA-256 de la aplicación en Firebase y descargar nuevamente `google-services.json`.
6. Para Google Books, agregar `googleBooksApiKey=TU_API_KEY` a `local.properties` si el servicio requiere clave.
7. Sincronizar Gradle y ejecutar en un dispositivo Android físico o emulador con Google Play Services.

## Cambios incluidos
- Sensor de luz ambiental global en `StudyPulseApplication`. Menos de 25 lux activa el tema oscuro y más de 45 lux regresa al claro, en todas las pantallas.
- Canal único de notificaciones `StudyPulse · Notificaciones`; al agregar un libro desde detalle, catálogo, inicio o favoritos se intenta mostrar una notificación. Android 13+ requiere permiso de notificaciones.
- Se mantiene el CRUD SQLite de favoritos por correo y el acceso a los datos de Google Books.
- Reporte y lista de evidencias para completar la entrega.

## Limitaciones que requieren validación externa
- La integración de Facebook está implementada en el código, pero requiere App ID/Client Token de Meta y activación del proveedor en Firebase. El formulario actual de correo/contraseña registra y autentica localmente en SQLite, no con Firebase Authentication.
- No se adjuntan capturas falsas ni se afirma que se ejecutaron pruebas. Las pruebas reales deben grabarse en dispositivo después de configurar Firebase.
- No se pudo garantizar compilación en este entorno: validar con Android Studio/Gradle y corregir cualquier incompatibilidad específica del SDK instalado.


## Proveedor Facebook

Se agregó el botón `btnFacebook` en `activity_main.xml`. `MainActivity.kt` inicia Facebook Login SDK y `AuthViewModel.kt` intercambia el access token por `FacebookAuthProvider`; Firebase valida al usuario y `UserStore.kt` crea o recupera el perfil local. La sesión persistente reconoce proveedores federados distintos de contraseña y el cierre de sesión usa Firebase Authentication.

Antes de probarlo, habilita Facebook en Firebase Authentication y configura la aplicación/URI de redirección en Meta for Developers. El archivo `google-services.json` debe ser el de tu proyecto Firebase.


## Sensor global y gráfica

El sensor ambiental se centralizó en `StudyPulseApplication` para cambiar el tema de todas las pantallas. La pantalla de inicio incluye `StudyProgressChartView`, que calcula el porcentaje de tareas completadas usando las asignaciones guardadas.

**Pendiente de configuración externa:** agregar `google-services.json`, configurar los valores de Meta en `local.properties` y probar en un dispositivo real.
