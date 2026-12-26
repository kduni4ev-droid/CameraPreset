<p align="center">
  <img src="docs/icon.png" alt="CameraPreset Icon" width="128" />
</p>

# CameraPreset

[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84?logo=android&logoColor=white)](https://github.com/kduni4ev-droid/CameraPreset/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Release](https://img.shields.io/github/v/release/kduni4ev-droid/CameraPreset?color=F5A623)](https://github.com/kduni4ev-droid/CameraPreset/releases/latest)

Профессиональное Android-приложение для камеры смартфона: настраивайте ручные параметры съёмки, сохраняйте их в собственный **архив пресетов** под нужными названиями и переключайтесь между ними в одно касание перед съёмкой.

---

## Скачать APK

Готовый подписанный релизный APK доступен в разделе **[Releases](https://github.com/kduni4ev-droid/CameraPreset/releases/latest)**:

1. Скачайте файл `CameraPreset.apk` на телефон.
2. Откройте файл и разрешите установку из неизвестных источников.
3. Предоставьте доступ к камере при первом запуске.

---

## Возможности

### Профессиональные настройки камеры (CameraX + Camera2 Interop)
| Параметр | Описание |
| :--- | :--- |
| **ISO** | Авто или ручной выбор светочувствительности в диапазоне сенсора + быстрые значения (`100`–`3200`) |
| **Выдержка (S)** | Авто или ручная настройка времени экспозиции с быстрыми шагами (`1/2000` .. `1с`) |
| **Экспокоррекция (EV)** | Точный сдвиг яркости кадра по аппаратным шагам камеры |
| **Фокус (MF / AF)** | Ручной фокус от бесконечности (`∞`) до макро + автофокус по касанию экрана |
| **Баланс белого (WB)** | Пресеты (Авто, Солнечно, Облачно, Тень, Лампа, Флуоресцент, Сумерки) + ручная температура в Кельвинах (`2300K–9000K`) |
| **Оптика и утилиты** | Переключатель объективов (`UW / W / T / ST`), пинч-зум, вспышка / фонарик, таймер (`3 / 5 / 10 с`), соотношение сторон (`3:4`, `9:16`, `1:1`), живая гистограмма, сетка 3×3 и электронный уровень горизонта |
| **Автообновление** | Проверка новых релизов прямо с GitHub Releases и установка обновления поверх установленного приложения без потери архива пресетов |

### Архив пресетов
- **Сохранение** текущих настроек камеры под любым названием, с заметкой и отметкой избранного (`★`).
- **Быстрая лента пресетов** прямо над кнопкой затвора — смена всех параметров в 1 нажатие и мгновенный снимок.
- **Управление архивом**: поиск по названию, фильтр «Избранные», обновление активного пресета, переименование, дублирование и удаление.
- **Стартовый набор пресетов**: «Авто», «Ночной город», «Макро», «Динамика», «Тёплый закат».
- **Умное сохранение фото**: снимки сохраняются в галерею (`Pictures/CameraPreset`) с названием активного пресета в имени файла.

---

## Стек технологий

- **Kotlin** + **Jetpack Compose (Material 3)**
- **CameraX 1.4** + **Camera2 Interop** (`CaptureRequestOptions`)
- **Coroutines / StateFlow** + локальное JSON-хранилище архива пресетов
- **R8 / ProGuard** оптимизация и сжатие ресурсов для релизной сборки

---

## Сборка из исходников

Требуется JDK 17+ (или Android Studio JBR 21) и Android SDK 35.

```bash
# Сборка release APK (подписывается через keystore.properties или переменные окружения)
./gradlew assembleRelease
```

Для подписи релиза создайте `keystore.properties` в корне проекта (файл в `.gitignore`):

```properties
storeFile=release.jks
storePassword=YOUR_PASSWORD
keyAlias=camerapreset
keyPassword=YOUR_PASSWORD
```
