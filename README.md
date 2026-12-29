<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg">
    <img src="docs/logo-light.svg" height="176" alt="Spotter">
  </picture>

  <p>Aplicación Android minimalista para registrar entrenamientos, controlar rutinas y visualizar tu progreso en el gimnasio.</p>

  <p>
    <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Material_3-757575?style=for-the-badge&logo=material-design&logoColor=white" alt="Material 3" />
    <img src="https://img.shields.io/badge/Room-3DDC84?style=for-the-badge&logo=sqlite&logoColor=white" alt="Room" />
  </p>
</div>

## Características

- **Rutinas y Splits:** plantillas clásicas (PPL, Upper/Lower, Arnold, Full Body), editor de splits personalizados, gestión de ejercicios y entrenamiento libre.
- **Tracker de entrenamiento:** registro de peso (`kg`, `lbs`, `placas`) y repeticiones, referencia de la sesión anterior, selección de ejercicios con filtros por grupo muscular y caché automático ante cierres.
- **Inicio y constancia:** heatmap de constancia semanal y vista de frecuencia anual personalizable en orden descendente.
- **Historial detallado:** lista de sesiones con modal Material 3 que resume ejercicios, series y pesos registrados.
- **Progreso, rendimiento y peso corporal:** gráfica unificada de progreso (1RM estimado con líneas rectas, selección por serie y filtros de tiempo), comparativa de rendimiento por rutina y registro histórico de peso corporal.
- **Datos y temas:** base de datos local con Room, importación/exportación CSV con ayuda visual integrada, y temas **Oscuro** y **Claro** con transición animada circular.

## Capturas

| Inicio | Rutinas | Historial | Progreso | Ajustes |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/home.png" width="160" alt="Inicio"/> | <img src="docs/routine.png" width="160" alt="Rutinas"/> | <img src="docs/history.png" width="160" alt="Historial"/> | <img src="docs/progress.png" width="160" alt="Progreso"/> | <img src="docs/settings.png" width="160" alt="Ajustes"/> |

## Stack técnico

- **Lenguaje:** Kotlin (`2.2.10`)
- **UI y gráficos:** Jetpack Compose (BOM `2025.05.00`), Material Design 3 y gráficas interactivas propias en `Canvas`
- **Arquitectura:** MVVM + LiveData + Navigation Compose (`2.9.0`)
- **Persistencia:** Room (`2.7.2`) + KSP (`2.3.6`)

## Compilar e instalar

Requisitos: **JDK 17+** y **Android SDK (minSdk 29 / targetSdk 36)**.

```bash
git clone https://github.com/Jose-Garcia02/Spotter.git
cd Spotter
./gradlew installRelease
```

Para ejecutar las pruebas unitarias:

```bash
./gradlew testDebugUnitTest
```

---
Desarrollado por José García.
