# Contribuir a Slim Home

Gracias por interés en mejorar Slim Home. Se aceptan issues, ideas y pull requests. El proyecto es pequeño a propósito: mantenlo así.

## Antes de empezar

- Busca si tu issue o PR ya existe.
- Para cambios grandes, abre primero un issue para discutir el enfoque.
- Respeta la filosofía del proyecto: mínimo, rápido, privado y sin permisos innecesarios.
- No añadas dependencias, analytics, publicidad ni permisos nuevos sin una razón clara y consenso previo.

## Flujo fork / PR

1. Haz fork de https://github.com/BJZR/slim-home.
2. Crea una rama desde `main` con un nombre descriptivo, p. ej. `fix/drawer-search` o `feat/grid-size`.
3. Copia `local.properties.example` a `local.properties` y ajusta `sdk.dir` (ese archivo está ignorado por Git).
4. Haz commits pequeños con mensajes claros en español o inglés, en imperativo: `Añade búsqueda difusa al cajón`.
5. Ejecuta las comprobaciones (abajo) y abre el PR contra `main`.
6. Describe en el PR: qué cambia, por qué, cómo probarlo y qué dispositivos/API usaste.

## Estilo Kotlin

- Sigue las [convenciones oficiales de Kotlin](https://kotlinlang.org/docs/coding-conventions.html).
- Indentación de 4 espacios; sin tabuladores.
- Nombres `camelCase` para variables y funciones, `PascalCase` para tipos, `UPPER_SNAKE_CASE` para constantes.
- Prefiere funciones pequeñas, `val` sobre `var` y expresiones idiomáticas de Kotlin.
- Sin imports con comodín (`import foo.*`).
- Los XML siguen el estilo existente: ids `snake_case`, recursos agrupados por tipo y valores en `res/values/`.
- No incluyas secretos, keystores ni rutas absolutas en el repositorio.

## Cómo probar

```bash
./gradlew test                 # pruebas unitarias JVM
./gradlew lint                 # análisis estático y lint de Android
./gradlew assembleDebug        # compila el APK de depuración
./gradlew installDebug         # instala en el dispositivo/emulador conectado
```

Prueba manualmente al menos:

- instalación limpia y cambio a Slim Home como launcher predeterminado;
- apertura del cajón y búsqueda difusa con varias apps;
- los seis gestos, incluido doble toque con y sin acción de bloqueo;
- crear carpetas por arrastre y ocultar/restaurar apps;
- temas claro, oscuro y AMOLED, color de acento y cambios de densidad;
- exportar e importar el backup JSON;
- rotación de pantalla y un dispositivo con API baja (comprueba `minSdk`).

Indica en el PR si probaste en emulador, en dispositivo real o en ambos.

## Cambios en la web (`site/`)

La web de GitHub Pages es HTML, CSS y JavaScript puros, sin frameworks ni dependencias. Si modifies los enlaces de descarga, mantén el patrón de assets `slim-home-<abi>-v1.0.0.apk` y el fallback estático en `app.js`.

## Licencia

Al contribuir aceptas que tu código se distribuya bajo la licencia [MIT](LICENSE) del proyecto.
