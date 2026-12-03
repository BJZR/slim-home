# Changelog

Todos los cambios relevantes de Slim Home se documentan aquí.
El formato sigue loosely [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y el proyecto usa [Versionado Semántico](https://semver.org/lang/es/).

## [v1.0.1] - 2026-12-02

### Corregido
- El cajón ya no abre el teclado automáticamente; el teclado solo aparece al tocar el campo de búsqueda.
- El dock ahora muestra los iconos en una sola fila horizontal real, con ancho calculado por elemento.
- Los gestos se ignoran durante arrastre, sobre controles interactivos y dentro de áreas desplazables para evitar activaciones accidentales.
- Al primer arranque, la pantalla de inicio se rellena con apps comunes para que no quede vacía.

### Nota importante
- La v1.0.0 se firmó con una clave efímera de CI. Si instalaste v1.0.0, tendrás que desinstalarla antes de instalar v1.0.1 (la firma no coincide). Configura secretos `SLIM_KEYSTORE_BASE64`, `SLIM_STORE_PASSWORD`, `SLIM_KEY_ALIAS`, `SLIM_KEY_PASSWORD` para firmas estables en futuras releases.

## [v1.0.0] - 2026-12-01

Primera versión pública.

### Añadido

- Home de una sola página con cuadrícula de favoritos y dock configurables.
- Cajón alfabético con búsqueda difusa.
- Gestos: swipe arriba (cajón), abajo (panel de acciones), izquierda (app reciente), derecha (buscar), doble toque (bloquear/apagar pantalla según ajuste) y pulsación larga (menú).
- Carpetas creadas por arrastre y lista de aplicaciones ocultas.
- Temas claro, oscuro y AMOLED, color de acento, densidad, tamaño de cuadrícula/dock y animaciones.
- Panel de acciones rápidas, incluida linterna opcional (permiso `CAMERA` solo si se activa).
- Bloqueo de pantalla opcional mediante Device Admin/accesibilidad, activado por el usuario.
- Backup y restauración de preferencias en JSON, solo bajo petición del usuario.
- Publicación de APK universal (sin librerías nativas) y splits para `arm64-v8a`, `armeabi-v7a`, `x86` y `x86_64`.
- Web estática de GitHub Pages con descargas dinámicas desde la API de releases y enlaces de respaldo.
- Documentación del proyecto: README, privacidad, contribución y licencia MIT.

### Notas

- No se solicitan permisos obligatorios. No hay internet, analytics, publicidad ni recolección de datos.
- Los APK generados por CI se firman con clave efímera salvo que se configuren los secretos de firma del repositorio.

[v1.0.1]: https://github.com/BJZR/slim-home/releases/tag/v1.0.1
[v1.0.0]: https://github.com/BJZR/slim-home/releases/tag/v1.0.0
