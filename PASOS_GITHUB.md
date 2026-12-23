# Pasos para subir Music Flow a GitHub y compilar el APK (desde cero)

No necesitas Android Studio ni instalar nada en tu computadora. Todo se hace en el navegador.

## 0. Antes de empezar
- Una cuenta de GitHub (gratis): https://github.com/signup
- El archivo `MusicFlow.zip` descomprimido en tu computadora. Dentro verás una carpeta `MusicFlow`
  con `app/`, `.github/`, `build.gradle.kts`, `README.md`, etc.

> ⚠️ La carpeta `.github` empieza con punto y algunos sistemas la **ocultan**. Si no la ves,
> activa "mostrar archivos ocultos" (Windows: Vista → Elementos ocultos · Mac: `Cmd + Shift + .`).

## 1. Crear el repositorio
1. En GitHub pulsa **+ → New repository**.
2. **Repository name:** `MusicFlow` (o el que quieras).
3. Elige **Public** (minutos de Actions ilimitados) o **Private** (2000 min/mes gratis, sobra).
4. **No** marques "Add a README", ni .gitignore, ni licencia (el proyecto ya los trae).
5. Pulsa **Create repository**.

## 2. Subir los archivos (opción A, recomendada: editor web de GitHub)
1. Dentro de tu repositorio vacío pulsa la tecla **`.`** (punto). Se abre VS Code en el navegador (github.dev).
2. Abre en tu computadora la carpeta `MusicFlow` y **selecciona TODO su contenido**
   (`app`, `.github`, `docs`, `.gitignore`, `build.gradle.kts`, `gradle.properties`, `settings.gradle.kts`,
   `README.md`, `CHANGELOG.md`, `PASOS_GITHUB.md`).
3. **Arrástralo** al panel Explorador de VS Code (a la zona vacía). Elige **Copy** si pregunta.
   Importante: deben quedar `app/` y `.github/` en la **raíz**, no dentro de otra carpeta `MusicFlow`.
4. Comprueba que en el Explorador aparece `.github/workflows/build.yml`.
   Si no aparece: clic derecho → **New File** → escribe `.github/workflows/build.yml` y pega el contenido
   del archivo (está también en la sección 9 de esta guía). Repite con `crear-keystore.yml`.
5. Ve al icono de **Source Control** (ramita, a la izquierda).
6. Escribe un mensaje, por ejemplo `Primera versión Music Flow` y pulsa **Commit & Push**
   (si pregunta, elige **Commit to main**).

### Opción B: subir por la web normal
1. En el repositorio vacío: **uploading an existing file**.
2. Arrastra el contenido de la carpeta (no la carpeta). Si `.github` no se sube, créala con
   **Add file → Create new file** escribiendo `.github/workflows/build.yml` en el nombre.
3. Escribe un mensaje y pulsa **Commit changes** (rama `main`).

## 3. Permitir que Actions publique archivos
1. Repositorio → **Settings → Actions → General**.
2. Baja a **Workflow permissions** → marca **Read and write permissions** → **Save**.

## 4. Compilar el APK
1. Pestaña **Actions**. Si pide habilitar workflows, pulsa **I understand… enable them**.
2. La primera ejecución arranca sola al hacer el push. Si no: **Compilar APK → Run workflow → Run workflow**.
3. Espera (la primera vez ~8–12 min; luego ~3–5 min). Verás un ✅ verde al terminar.
4. Entra a la ejecución → abajo en **Artifacts** descarga **MusicFlow-APK** (es un .zip; dentro está el `.apk`).

## 5. Instalar en tu teléfono
1. Pasa el `.apk` al teléfono (cable, Drive, WhatsApp a ti mismo…).
2. Ábrelo y permite **instalar apps de esta fuente** cuando Android lo pida.
3. Abre Music Flow, otorga el permiso de audio y de notificaciones.

## 6. Si sale una ❌ roja
1. Entra a la ejecución fallida → pulsa el paso rojo (normalmente **Compilar APK release**).
2. Copia las últimas ~60 líneas (donde dice `error:` o `FAILED`) y pásamelas: lo corrijo.
3. Corrige el archivo en github.dev y vuelve a hacer **Commit & Push**; Actions compila solo.

## 7. Firma propia (recomendado, una sola vez)
Sin esto el APK se firma con una llave temporal: se instala bien, pero no está pensado para
actualizar versiones. Con tu propia llave todas las versiones se actualizan unas sobre otras.
1. **Actions → Crear llave de firma (una sola vez) → Run workflow**.
2. Al terminar descarga el artefacto **music-flow-keystore** (contiene `musicflow.jks`, `keystore.b64`, `datos-secrets.txt`).
3. **Settings → Secrets and variables → Actions → New repository secret** y crea 4:

| Nombre | Valor |
|---|---|
| `KEYSTORE_BASE64` | todo el contenido de `keystore.b64` |
| `KEYSTORE_PASSWORD` | el valor de `KEYSTORE_PASSWORD` en `datos-secrets.txt` |
| `KEY_ALIAS` | `musicflow` |
| `KEY_PASSWORD` | el valor de `KEY_PASSWORD` en `datos-secrets.txt` |

4. **Guarda `musicflow.jks` y `datos-secrets.txt` en un lugar seguro** (no en el repositorio) y borra el artefacto.
   **Si pierdes la llave no podrás actualizar la app.**
5. Vuelve a ejecutar **Compilar APK**: ahora sale firmado con tu llave.

## 8. Publicar una versión (Releases)
1. En `app/build.gradle.kts` sube `versionCode` (+1) y cambia `versionName` (por ejemplo `1.1.1`). Commit & Push.
2. Repositorio → **Releases → Draft a new release → Choose a tag** → escribe `v1.1.1` → **Create new tag** → **Publish release**.
3. Actions compila y adjunta `MusicFlow-v1.1.1.apk` a la Release automáticamente.
4. Comparte el enlace de la Release para que otros descarguen el APK.

## 9. Contenido de los workflows (por si debes crearlos a mano)
Están en `.github/workflows/build.yml` y `.github/workflows/crear-keystore.yml` dentro del proyecto;
ábrelos desde el ZIP y copia su contenido tal cual.

## 10. Personalizar
| Qué | Dónde |
|---|---|
| Nombre visible | `app/src/main/res/values/strings.xml` → `app_name` |
| ID de la app | `app/build.gradle.kts` → `applicationId` (y `namespace` si lo cambias, mueve también las carpetas del código) |
| Logo en la app | `app/src/main/res/drawable-nodpi/` (`logo_full.webp`, `logo_full_dark.webp`, `logo_symbol.webp`) |
| Ícono | `app/src/main/res/mipmap-*/ic_launcher_foreground.webp` y `ic_launcher_monochrome.webp`; fondo en `values/colors.xml` |
| Colores | `app/src/main/java/com/musicflow/app/ui/theme/Theme.kt` |

## 11. Problemas frecuentes
- **"Resource not accessible by integration" al publicar Release** → repite el paso 3 (permisos de lectura y escritura).
- **No aparece el workflow en Actions** → `.github/workflows/build.yml` no quedó en la raíz del repositorio (paso 2.4).
- **La app no muestra canciones** → concede el permiso de audio; los audios de menos de 10 s se preguntan una vez al abrir.
- **No se instala sobre una versión anterior** → la firma cambió; configura tu llave (paso 7) y desinstala la anterior una vez.
