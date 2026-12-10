# 📚 Расписание

<p align="center">
  <strong>Школьное расписание, домашние задания и важные события — в одном Android-приложении.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin" alt="Kotlin">
  <img src="https://img.shields.io/badge/Version-1.10.1-blue" alt="Version 1.10.1">
</p>

---

## ✨ Возможности

- **Расписание на шесть дней** — просмотр и редактирование уроков.
- **Звонки** — настройка времени уроков и перемен.
- **Домашние задания** — хранение заданий по предметам.
- **Замены и выходные** — отметки об изменениях расписания и днях без занятий.
- **События** — контрольные и другие важные даты с обратным отсчётом.
- **Виджет Android** — быстрый просмотр расписания с главного экрана.
- **Оформление** — темы, цвета и настройки отображения.
- **Локальное хранение** — данные приложения сохраняются на устройстве.

## 📱 Требования

- Android 7.0 (API 24) или новее.
- Для сборки: JDK 17 и Android SDK.
- Используются Gradle Wrapper и Kotlin.

## 🔧 Сборка проекта

1. Склонируйте репозиторий:

   ```bash
   git clone https://github.com/MNxyNA/Raspisanie.git
   cd Raspisanie
   ```

2. Соберите debug-версию.

   **Windows (PowerShell):**
   ```powershell
   .\gradlew.bat assembleDebug
   ```

   **Linux / macOS:**
   ```bash
   ./gradlew assembleDebug
   ```

3. APK появится здесь:

   ```
   app/build/outputs/apk/debug/
   ```

## 🗂️ Структура

```
Raspisanie/
├── app/
│   └── src/main/
│       ├── java/com/example/raspisanie/   # Kotlin-код приложения
│       └── res/                           # Ресурсы Android
├── gradle/                                # Gradle Wrapper
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🤝 Обратная связь

Нашли ошибку или хотите предложить улучшение? Создайте [Issue](https://github.com/MNxyNA/Raspisanie/issues).

## 📄 Лицензия

В репозитории пока не указана лицензия. До её добавления все права на исходный код остаются у правообладателя.

---

<p align="center">💜 Спасибо, что заглянули в проект!</p>
