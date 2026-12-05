# Revisión técnica de StudyPulse

## Cambios aplicados
- Sustitución del proveedor Microsoft por Facebook Login SDK; Google se conserva.
- Integración del token de Facebook con `FacebookAuthProvider` y Firebase Authentication.
- Cierre de sesión también limpia el estado del SDK de Facebook.
- Sensor `TYPE_LIGHT` centralizado en `StudyPulseApplication`, activo mientras la aplicación tiene pantallas visibles.
- Umbrales con histéresis: modo oscuro debajo de 25 lux y modo claro arriba de 45 lux.
- Tema `DayNight` y recursos nocturnos para las superficies principales.
- Gráfica circular de avance en Inicio: tareas completadas frente a pendientes, calculada desde las asignaciones.
- Canal de notificaciones único compartido por favoritos y recordatorios.
- Actualización del reporte editable y de la lista de evidencias.

## Configuración externa pendiente
1. Colocar el archivo `google-services.json` correspondiente a `com.example.basededatos` en `app/`.
2. Habilitar Google y Facebook en Firebase Authentication.
3. Configurar una app Android en Meta for Developers; registrar package name, hash SHA, App ID y Client Token.
4. Agregar a `local.properties` los valores `facebookAppId` y `facebookClientToken`. No compartir ni subir ese archivo.
5. Verificar el URI OAuth de redirección en Firebase/Meta.
6. Configurar Google Books API si la clave del proyecto lo requiere.

Se incluye `local.properties.example` como plantilla sin credenciales.

## Verificaciones realizadas en esta revisión
- XML de recursos y layouts: parseo correcto.
- Referencias antiguas al proveedor Microsoft: eliminadas de código fuente y documentación principal.
- Referencias de sensor local en `BookDetailActivity`: retiradas; el sensor se administra globalmente.
- La gráfica está conectada al estado real de asignaciones.

## Pendiente de validar en Android Studio/dispositivo
No fue posible ejecutar Gradle en este entorno porque el wrapper necesita descargar Gradle y no había conexión de red. Por ello no se afirma que la compilación ni los flujos de Google/Facebook hayan sido probados. Ejecutar `./gradlew :app:assembleDebug` con conexión, corregir cualquier incompatibilidad de SDK y probar ambos proveedores, sensor, notificaciones y CRUD en un dispositivo.

La rúbrica requiere capturas reales, video, datos de portada y conclusiones individuales. Esos elementos deben completarse con los integrantes y pruebas observadas; no se inventaron.
