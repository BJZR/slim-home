# Política de privacidad de Slim Home

**Última actualización: 2026-12-01**

Slim Home es un launcher de Android de código abierto (licencia MIT). Esta política explica, en corto, qué hace y qué **no** hace con tus datos.

## Resumen

- **No tiene acceso a internet.** No declara el permiso `INTERNET` y no se conecta a ningún servidor.
- **No contiene analytics ni rastreadores.** No hay SDK de terceros para medición, Crashlytics, publicidad ni funcionalidad remota.
- **No muestra publicidad** ni comparte datos con redes publicitarias.
- **No recopila datos personales.** No lee contactos, SMS, ubicación, fotos, historial de llamadas ni el contenido de otras apps.
- **No envía información a los desarrolladores.** No hay telemetría, encuestas ni informes automáticos.

## Datos que guarda

El launcher guarda únicamente tus preferencias de forma **local en el dispositivo**, por ejemplo:

- distribución de favoritos y dock;
- apps ocultas y carpetas;
- tema, color de acento, tamaño de cuadrícula y animaciones;
- gestos y acciones rápidas configuradas.

Estos datos se almacenan en el almacenamiento privado de la app y se borran al desinstalar Slim Home.

## Backup y restauración

Slim Home puede exportar e importar un archivo **JSON** con tus preferencias.

- El archivo **solo se crea cuando pulsas «Exportar»**.
- La importación **solo ocurre cuando tú seleccionas un archivo**.
- La app no sube, comparte ni sincroniza ese archivo: depende de ti dónde lo guardes.

## Permisos

**Ningún permiso es obligatorio** para usar el launcher.

Permisos opcionales, activados explícitamente por ti:

| Permiso / capacidad | Para qué sirve | Cuándo se pide |
| --- | --- | --- |
| `CAMERA` | Encender la linterna desde el panel de acciones | Solo si activas la linterna en ajustes |
| Device Admin | Bloquear la pantalla con un doble toque | Solo si activas esa acción en ajustes |

Si no activas esas funciones, Slim Home no solicita esos permisos y sigue funcionando con normalidad.

## Actualizaciones y releases

Los APK se publican en GitHub Releases. Los artefactos generados por CI pueden estar firmados con una clave efímera salvo que se configuren los secretos de firma; en ese caso, usa siempre una release publicada para poder actualizar conservando tus preferencias.

## Cambios en esta política

Cualquier cambio se reflejará en este archivo y en el [CHANGELOG](CHANGELOG.md). Como el código es abierto, puedes verificar el comportamiento directamente en el repositorio: https://github.com/BJZR/slim-home

## Contacto

Abre un issue en https://github.com/BJZR/slim-home/issues para preguntas sobre privacidad o seguridad.
