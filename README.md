<div align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.svg">
    <img src="docs/logo-light.svg" height="176" alt="Spotter">
  </picture>

  <p>Aplicación Android minimalista para registrar entrenamientos, controlar rutinas y visualizar tu progreso en el gimnasio.</p>

  <p>
    <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
    <img src="https://img.shields.io/badge/Material_3-757575?style=for-the-badge&logo=material-design&logoColor=white" alt="Material 3" />
    <img src="https://img.shields.io/badge/Room-4285F4?style=for-the-badge&logo=google-cloud&logoColor=white" alt="Room" />
  </p>
</div>

## Características

- **Rutinas y Splits:** plantillas clásicas (PPL, Upper/Lower, Arnold, Full Body), splits personalizados y entrenamiento libre.
- **Tracker de entrenamiento:** registro de peso (`kg`, `lbs`, `placas`) y repeticiones, referencia de sesiones anteriores y caché automático ante cierres.
- **Progreso y rendimiento:** heatmap de constancia, volumen semanal, gráficas por ejercicio y comparativa serie a serie.
- **Peso corporal:** registro histórico y gráfico de tendencia.
- **Datos y temas:** base de datos local con Room, importación/exportación CSV y temas Oscuro, Claro y Super AMOLED.

## Capturas

| Inicio | Rutinas | Historial | Progreso | Ajustes |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/home.jpeg" width="160" alt="Inicio"/> | <img src="docs/routine.jpeg" width="160" alt="Rutinas"/> | <img src="docs/history.jpeg" width="160" alt="Historial"/> | <img src="docs/progress.jpeg" width="160" alt="Progreso"/> | <img src="docs/settings.jpeg" width="160" alt="Ajustes"/> |

## Stack técnico

- **Lenguaje:** Kotlin
- **Arquitectura:** MVVM + LiveData + Navigation Component
- **Persistencia:** Room + KSP
- **UI y gráficos:** Material Design 3, MPAndroidChart

## Compilar e instalar

Requisitos: **JDK 17+** y **Android SDK (minSdk 29 / targetSdk 36)**.

```bash
git clone https://github.com/Jose-Garcia02/Spotter-Android.git
cd Spotter-Android
./gradlew installDebug
```

---
Desarrollado por José García.
