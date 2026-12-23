# Music Flow

Reproductor de música **sin conexión**, **liviano** y **sin anuncios ni rastreadores**.
App Android nativa (Kotlin + Jetpack Compose + Media3). Proyecto original de Music Flow.

- Biblioteca local: canciones, álbumes, artistas, listas y listas inteligentes
- Reproducción en segundo plano, notificación y pantalla de bloqueo
- Barra de progreso en onda "Flow", cola, velocidad y temporizador para dormir
- Temas: sistema / claro / oscuro / AMOLED + 6 colores de acento
- Tu año con Music Flow, canciones repetidas, carpetas y géneros, fundido entre canciones
- Calidad de 0 a 100 por canción (guía) y audios muy cortos bajo tu control
- Copia de seguridad de listas, favoritas y escuchas (portable entre teléfonos) e importación M3U
- **Sin permiso de INTERNET**

## Guía paso a paso

Lee **[PASOS_GITHUB.md](PASOS_GITHUB.md)**: cómo subir el proyecto a GitHub desde cero, compilar con Actions e instalar el APK.
Ver también el **[CHANGELOG](CHANGELOG.md)**.

## Resumen rápido (sin Android Studio)

1. Sube esta carpeta completa a un repositorio nuevo de GitHub (rama `main`).
2. Ve a **Actions → Compilar APK**. Corre solo en cada push; también puedes darle **Run workflow**.
3. Al terminar, entra a la ejecución y descarga el artefacto **MusicFlow-APK**.
4. Instala el `.apk` en tu teléfono (permite "instalar apps desconocidas").

El workflow descarga Gradle, JDK 17 y el SDK de Android por su cuenta; no necesitas nada local.

### Versión publicada (Releases)

```bash
git tag v1.0.0
git push origin v1.0.0
```
Con un tag `v*` el APK se adjunta automáticamente en **Releases**.

### Firma propia (recomendada)

Sin configurar nada, el APK se firma con la llave *debug* (se instala bien, pero cada
compilación nueva podría no actualizarse sobre la anterior si cambia la llave del runner).
Para tener siempre la misma firma:

1. **Actions → Crear llave de firma → Run workflow**. Descarga el artefacto `music-flow-keystore`.
2. En **Settings → Secrets and variables → Actions** crea 4 secrets:
   `KEYSTORE_BASE64` (contenido de `keystore.b64`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
   (los tres últimos están en `datos-secrets.txt`).
3. Guarda `musicflow.jks` en un lugar seguro y borra el artefacto. **Si pierdes la llave no podrás actualizar la app.**

## Estructura

```
app/src/main/java/com/musicflow/app/
  MainActivity.kt        permisos + tema
  MusicFlowApp.kt        Application
  data/                  Song/Album/Artist, MediaStore, Store (JSON), Backup
  playback/              PlaybackService (Media3 MediaSessionService)
  ui/                    ViewModel, tema, íconos, portadas, componentes
  ui/screens/            Inicio, Biblioteca, Buscar, Reproductor, Ajustes
app/src/main/res/        logo, ícono adaptativo, textos es/en
docs/ESTUDIO_OFFLINETUNE.md   estudio funcional y de peso
```

## Cambiar versión / nombre

`app/build.gradle.kts` → `versionCode`, `versionName`, `applicationId`.

## Hoja de ruta sugerida

Widget de inicio · ecualizador (`android.media.audiofx`) · letras `.lrc` junto al archivo ·
crossfade con solape real · Android Auto.
