# Horivya — inventario de fase 1

## Fuentes

| Recurso | Fuente | Licencia/estado | Decisión |
|---|---|---|---|
| Taskfern | `https://github.com/riyadmondol2006/Taskfern` | MIT; Android 8+; Kotlin/Compose; commit `58430971243bc7df3a22838ef7904356c5e67464` | Base principal conservada en este árbol |
| Agendula | `https://codeberg.org/jlmakiola/agendula` / F-Droid `de.jeanlucmakiola.agendula` | MIT; Android 10+; Kotlin/Compose; commit `df725bb35fb5f9160e54aa64e52301bd55d10038` | Referencia CalDAV/VTODO/iCalendar; no se integra aún |

## Recursos evaluados

- Kizitonwose Calendar: Android/Compose; compatible conceptualmente, pendiente de resolver build.
- Timefold Solver: Java puro, Java 17+; no usar en Android hasta probar tamaño/runtime y desugaring.
- OR-Tools: bindings nativos/JNI; riesgo de ABI/tamaño en Android; no integrar junto a Timefold sin benchmark.
- ical4j: Java; guía Android indica API 26+ y Java 11 para la línea 3.1.0; pendiente de compatibilidad exacta.
- Lottie, Vico, Reorderable, Coil, Room, Glance, WorkManager y kotlinx.serialization: ya inventariados en el catálogo heredado cuando aplica; no duplicar.
- Gemini API SDK, Now in Android, Compose Samples, Material 3 Expressive, Timefold Quickstarts, Maestro, Roborazzi, Detekt, Gradle Profiler, LeakCanary, Macrobenchmark, Baseline Profiles y GitHub Actions: referencias pendientes de incorporar bajo demanda.

## Validación

- Toolchain Buddy instalado: `android.jar` API 36, `aapt2`, `d8`, `apksigner`.
- `./gradlew :app:testDebugUnitTest` no inicia: JVM falla con `Failed to mark memory page as executable` (PaX/grsecurity).
- No se generó APK ni se ejecutaron pruebas localmente; no existe `origin` configurado.
- CI preparado para `ubuntu-latest`, Temurin 21, Android SDK API 37/build-tools 37.0.0 y Gradle wrapper; la cuenta GitHub conectada es `KoalaSan`.

## Google Drive backup (1.0.2)

- `com.google.android.gms:play-services-auth:22.0.0` — the only official way to use
  AuthorizationClient for the optional direct Google Drive backup (scope
  `drive.appdata`, hidden `appDataFolder`). Proprietary Google library, added
  consciously at the user's request; no Firebase, no ads/analytics. Drive itself
  is plain REST v3 over `HttpURLConnection` + `org.json` (already in Android), so
  no Drive SDK and no other new dependency. Without Play services the feature
  degrades with a clear message and the rest of Horivya is unaffected. No access
  or refresh token is stored.
