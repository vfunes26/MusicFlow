# Estudio funcional y de ingeniería de producto: OfflineTune 4.5.6 → 4.5.10

> Objetivo: entender qué hace OfflineTune y por qué pesa lo que pesa, para diseñar **Music Flow**
> como producto propio. Fuentes: README, changelog, capturas y metadatos públicos del paquete
> (tamaño, permisos, componentes declarados). **No se copió ni reutilizó código ni recursos.**

## 1. Qué es
App Android (minSdk 26, targetSdk 34) de música con enfoque *offline-first*: biblioteca local,
descarga de música, radio, podcasts, video, widget, Cast/DLNA, Android Auto, Bluetooth y modo TV.
Interfaz Jetpack Compose + Material 3, reproducción con Media3.

## 2. Mapa de pantallas (según capturas)
- **Inicio**: cabecera con accesos (manual, redes, donar, ajustes), estado vacío, "Para ti hoy"
  (carrusel de portadas), tarjetas de Radio y Podcasts.
- **Barra inferior de 5 pestañas**: Inicio, Buscar, Favoritos, Listas, Biblioteca.
- **Reproductor**: portada grande, progreso, controles, cola, temporizador, velocidad.
- **Ajustes**: tema, color, íconos alternativos, copias, idioma.

## 3. Inventario de funciones
| Área | Funciones |
|---|---|
| Biblioteca | Canciones, álbumes, artistas, favoritas, listas, listas inteligentes |
| Reproducción | Segundo plano, notificación, widget, Bluetooth, auriculares, Android Auto |
| Extras | Radio, podcasts RSS, video, Cast, DLNA, emparejado con TV |
| Contenido en línea | Búsqueda y descarga de terceros, actualizador propio |
| Personalización | Temas, colores, 3 íconos alternativos |

## 4. Anatomía del APK (por qué pesa ~14 MB)
Archivos más grandes del paquete:
- `classes.dex` ≈ 11 MB (≈ 76 % del total): Compose, Media3, Room, WorkManager, OkHttp, Cast, Rhino (JavaScript) y más.
- `res/` y `resources.arsc` ≈ 0,7 MB; manuales HTML embebidos ≈ 0,5 MB; ~0,4 MB de un PNG grande.
- Binarios nativos de `jansi` (Windows/Mac) presentes en el paquete (probablemente arrastrados por una dependencia): peso muerto en Android.
- Permisos declarados: ~25, entre ellos INTERNET, ubicación, Wi-Fi, uso de apps, instalar paquetes,
  gestionar todo el almacenamiento, arranque del sistema.

**Lección:** casi todo el peso viene de funciones "en línea" y de librerías pesadas, no de reproducir música.

## 5. Decisiones para Music Flow
| Decisión | Motivo |
|---|---|
| Solo música local, **sin INTERNET** | Menos código, menos permisos, privacidad total, sin riesgos legales de descarga |
| Sin Room / WorkManager / OkHttp / Cast / Rhino | Son los mayores contribuyentes al DEX |
| Persistencia en un JSON (`state.json`) | Evita Room + kapt/ksp |
| Íconos propios vía path vectorial | Evita `material-icons-extended` |
| Portadas con `loadThumbnail` + `LruCache` | Evita Coil/Glide |
| R8 + shrinkResources + solo es/en | Menor DEX y recursos |
| Sin navigation-compose | Navegación por estado, 4 pestañas |
| Logo en WebP con alfa (≈110 KB total) | Sin PNG gigantes |

Meta de tamaño: **≈ 4–6 MB** de APK release.

## 6. Diferenciadores propios
- Identidad Music Flow: paleta violeta → azul → cian del logo, barra de progreso en **onda animada**.
- Mix del día determinista, listas inteligentes, copia de seguridad portable (título + artista).
- Temporizador para dormir, velocidad, cola editable.

## 7. Qué no se replica y por qué
- Descarga/búsqueda de música de terceros: depende de servicios cuyos términos lo prohíben.
- Código, textos, íconos y capturas de OfflineTune: son de su autor.

## 8. Novedades 4.5.6 → 4.5.10 y qué se llevó a Music Flow 1.1.0
| Novedad de OfflineTune | Decisión | En Music Flow |
|---|---|---|
| Audios muy cortos (<10 s): se preguntan una vez | ✅ Aplicado | Pregunta única; se recuerda; no borra archivos |
| Últimas filas tapadas por la barra inferior | ✅ Revisado | Todas las listas tienen espacio inferior propio |
| Reproducir siguiente / añadir a la cola | ✅ Ya estaba | Menú ⋮ de cada canción |
| Copia de seguridad más completa | ✅ Aplicado | Listas, favoritas, escuchas, recientes y ajustes; salta filas faltantes |
| Álbumes: fila «Sencillos» + buscador | ✅ Aplicado | Fila Sencillos y búsqueda de álbumes |
| «Tu año con OfflineTune» | ✅ Aplicado | «Tu año con Music Flow», tarjetas y compartir texto |
| Canciones repetidas (conservar la mejor) | ✅ Aplicado | Compara calidad; oculta, no borra; migra listas y favoritas |
| Varias carpetas | ✅ Aplicado | Pestaña Carpetas con interruptores |
| Fundido entre canciones en el servicio | ✅ Aplicado | Fade-out/fade-in 0–8 s en `PlaybackService` |
| Calidad 0–100 con insignia | ✅ Aplicado | Según formato y kbps; aclarado que es una guía |
| Inicio con mosaicos y botones grandes | ✅ Aplicado | Aleatorio, Mix del día y mosaicos de color |
| Interfaz configurable / minimalista | ✅ Aplicado | Interruptores de secciones y reproductor minimalista |
| Listas M3U | ✅ Aplicado | Importación enlazando por nombre de archivo |
| Géneros | ✅ Aplicado | Pestaña Géneros (Android 11+) |
| Etiquetas desde internet, descargas, YouTube, fuentes por enlace, radio, podcasts, video, TV/Cast/DLNA, Android Auto, actualizador propio | ⛔ No aplicado | Requieren INTERNET y servicios de terceros; Music Flow se mantiene offline y liviana |
| Onda con el sonido real | ⏳ Pendiente | Requiere el permiso de micrófono (`Visualizer`); Music Flow usa una onda animada decorativa |
| Ecualizador / normalización | ⏳ Hoja de ruta | `android.media.audiofx` |
