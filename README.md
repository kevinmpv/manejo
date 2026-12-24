# Manejo

App Android (**Kotlin + Jetpack Compose + Material 3 + Room**) para análisis de datos personales de **gym, peso, masa muscular, pérdida de peso y comidas**, diseñada alrededor de un flujo de **preguntas guiadas** para ingresar datos en segundos.

## Qué incluye esta versión (v1.0.0)

- **Preguntas guiadas (`CheckInScreen`)**
  - **Entrenamiento de gym (5 preguntas):** grupo muscular → ejercicio (sugerencias + personalizado) → peso, series y repeticiones (con vista previa en vivo de **1RM estimado Epley** y **volumen**) → esfuerzo percibido (**RPE 1–10**) → resumen para agregar más ejercicios o guardar la sesión.
  - **Chequeo corporal (3 preguntas):** peso actual (kg), % de grasa y masa muscular opcionales, y nivel de energía (1–5).
  - **Registro de comida (3 preguntas):** tiempo de comida, descripción con atajos rápidos, y estimación de calorías/macros (proteína, carbohidratos, grasa).
- **Análisis automático (`DashboardScreen`)**
  - KPIs de volumen semanal, sesiones últimos 7 días, peso actual y ritmo semanal (`kg/sem`), y masa muscular.
  - Insights automáticos en español según tus metas.
  - Gráfica nativa de **1RM estimado** y **volumen total** por ejercicio seleccionado.
  - Distribución de volumen por grupo muscular.
  - Tendencia de peso con promedio móvil + evolución de masa muscular.
  - Progreso diario de calorías y proteína vs metas.
- **Historial (`HistoryScreen`)**: filtro por categoría (Todo / Gym / Corporal / Comidas) y eliminación de registros.
- **Metas y datos (`ProfileScreen`)**: edición de objetivo, peso meta, estatura, calorías y proteína diaria, **exportación a CSV**, carga de datos de ejemplo y limpieza de datos.

## Requisitos y compilación

- JDK 17+ (verificado con OpenJDK 21)
- Android SDK `compileSdk = 35` (`minSdk = 26`, `targetSdk = 35`)
- Gradle 8.8 (wrapper incluido)

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.

## Nota de entorno

`settings.gradle.kts` incluye el espejo oficial de Maven Central en Google Cloud Storage (`https://maven-central.storage-download.googleapis.com/maven2/`) antes de `mavenCentral()` para evitar errores HTTP 429 en entornos compartidos en la nube.
