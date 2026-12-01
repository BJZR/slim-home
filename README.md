# Slim Home

> El launcher que se quita de en medio.

**Slim Home** es un launcher de Android mínimo, rápido y open source, escrito en **Kotlin + XML**. Una sola página de favoritos, un cajón alfabético con búsqueda difusa y gestos para llegar a todo sin pensar. Sin permisos innecesarios, sin analytics, sin publicidad y sin servicios en segundo plano.

- Web: https://bjzr.github.io/slim-home/
- Repositorio: https://github.com/BJZR/slim-home
- Releases: https://github.com/BJZR/slim-home/releases
- Licencia: [MIT](LICENSE) © 2026 BJZR

---

## Qué es

Slim Home sustituye la pantalla de inicio por una única página con:

- una cuadrícula de favoritos configurable;
- un dock fijo;
- un cajón alfabético con búsqueda difusa;
- carpetas por arrastre y apps ocultas;
- temas claro, oscuro y AMOLED, color de acento, tamaño de cuadrícula y dock, y animaciones;
- backup/restore local en JSON.

No hay páginas laterales, widgets obligatorios ni recomendaciones. El objetivo es que el launcher haga lo justo y desaparezca.

## Instalación

1. Descarga el **APK universal** desde la [última release](https://github.com/BJZR/slim-home/releases/latest) o desde la [web del proyecto](https://bjzr.github.io/slim-home/#descargas).
2. Instálalo en el móvil (también puedes usar `adb install -r slim-home-universal-v1.0.0.apk`).
3. En **Ajustes → Inicio / Pantalla de inicio**, selecciona Slim Home como launcher predeterminado.

> El **APK universal funciona en todas las arquitecturas** porque el proyecto no incluye librerías nativas (`*.so`). Además de ese APK universal se publican **splits por ABI** (`arm64-v8a`, `armeabi-v7a`, `x86` y `x86_64`) para quien prefiera un archivo más pequeño.

Los nombres de los artefactos siguen el patrón:

```
slim-home-universal-v1.0.0.apk
slim-home-arm64-v8a-v1.0.0.apk
slim-home-armeabi-v7a-v1.0.0.apk
slim-home-x86-v1.0.0.apk
slim-home-x86_64-v1.0.0.apk
```

Los APK generados por CI están firmados con una **clave efímera** salvo que se configuren los secretos de firma del repositorio. Para actualizar sin desinstalar, instala una **release publicada** con la clave definitiva.

## Gestos

| Gesto | Acción por defecto |
| --- | --- |
| Swipe arriba | Abrir el cajón de aplicaciones |
| Swipe abajo | Abrir el panel de acciones rápidas |
| Swipe izquierda | Abrir la app reciente |
| Swipe derecha | Abrir la búsqueda |
| Doble toque | Bloquear la pantalla (si activas el permiso de Device Admin) |
| Pulsación larga | Menú contextual de la app |

Los gestos se pueden activar o desactivar desde la configuración de Slim Home; el doble toque requiere activar el permiso de bloqueo.

## Personalización

- Tamaño de la cuadrícula y del dock.
- Densidad de iconos y etiquetas.
- Color de acento.
- Temas claro, oscuro y AMOLED (negro puro).
- Animaciones (activables/desactivables).
- Carpetas por arrastre y lista de apps ocultas.
- Asignación de gestos y acciones rápidas.
- Exportación/importación de preferencias en JSON.

Toda la configuración se guarda localmente en el dispositivo. El archivo de backup solo se crea cuando pulsas **Exportar**.

## Permisos

**No hay permisos obligatorios.** Slim Home funciona sin pedir nada al instalarlo.

Uso opcional, siempre bajo activación explícita del usuario:

- **`CAMERA`** únicamente si activas la acción de linterna en el panel de acciones.
- **Device Admin** únicamente si activas la acción de bloqueo de pantalla desde los ajustes del launcher. No se usa accesibilidad.

El launcher **no solicita** acceso a internet, ubicación, contactos, almacenamiento, micrófono ni SMS. Consulta [PRIVACY.md](PRIVACY.md) para el detalle.

## Compilación

Requisitos:

- **JDK 17**
- **Android SDK** con **API 35** instalada (compileSdk y targetSdk 35)
- Android Gradle Plugin y Gradle wrapper incluidos en el repositorio

```bash
git clone https://github.com/BJZR/slim-home.git
cd slim-home

# Apunta ANDROID_HOME o escribe sdk.dir en local.properties
cp local.properties.example local.properties

./gradlew assembleDebug          # depuración
./gradlew assembleRelease        # universal + splits (según configuración)
./gradlew test                   # pruebas unitarias
```

Los APKs se generan bajo `app/build/outputs/apk/`. Para una instalación rápida durante el desarrollo:

```bash
./gradlew installDebug
```

Para publicar una release firmada, configura el keystore y los secretos de firma; **nunca** incluyas `*.jks` ni contraseñas en el repositorio (`local.properties` está ignorado por Git).

## CI y releases

El flujo de GitHub Actions en `.github/workflows/` compila y publica:

- un APK universal;
- un split por cada ABI soportada;
- los assets adjuntos a la release de GitHub, con el tag `vX.Y.Z`.

Sin secretos de firma, los artefactos de CI usan una clave efímera: sirven para probar, pero **no son actualizables** sobre una instalación firmada con otra clave. La firma estable se activa con las variables de entorno/secretos `SLIM_KEYSTORE`, `SLIM_STORE_PASSWORD`, `SLIM_KEY_ALIAS` y `SLIM_KEY_PASSWORD`; con ellas configuradas, las releases quedan firmadas de forma estable.

El historial de cambios está en [CHANGELOG.md](CHANGELOG.md).

## Estructura del repositorio

```
slim-home/
├── .github/workflows/          # CI: build, test y publicación de releases
├── app/src/main/
│   ├── java/com/slimhome/launcher/   # código Kotlin del launcher
│   └── res/                    # layouts, drawables, valores y XML
├── gradle/                     # wrapper y configuración de Gradle
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── site/                       # web estática de GitHub Pages
│   ├── index.html
│   ├── styles.css
│   ├── app.js
│   ├── icon.svg
│   └── .nojekyll
├── README.md
├── CHANGELOG.md
├── PRIVACY.md
├── CONTRIBUTING.md
├── LICENSE
├── local.properties.example
└── .gitignore
```

## Contribuir

¿Quieres ayudar? Lee [CONTRIBUTING.md](CONTRIBUTING.md). Se aceptan issues y pull requests; mantén los cambios pequeños y documentados.

## Licencia

Distribuido bajo licencia [MIT](LICENSE). Copyright © 2026 BJZR.
