# CameraPreset — Project Mindmap & Architecture Map

> Компактная карта проекта (**v1.8.0**, модульная архитектура Compose + CameraX/Camera2) для быстрой навигации и экономии контекста/токенов.

```mermaid
flowchart LR
    ROOT["CameraPreset v1.8.0<br/>Android API 24-35 • Compose + CameraX/Camera2"]

    ROOT --> ENTRY["MainActivity.kt<br/>Edge-to-edge + Volume-key shutter"]
    ROOT --> DATA["data/ (Модели и хранение)"]
    ROOT --> CAM["camera/ (Камера и сенсор)"]
    ROOT --> VM["viewmodel/ (Состояние)"]
    ROOT --> UI["ui/ (Модульный Compose UI)"]
    ROOT --> UPD["updater/ (Автообновление)"]
    ROOT --> TEST["test/ (Unit-тесты)"]

    DATA --> D1["CameraSettings.kt<br/>ISO, S, EV, MF/AF, WB+K, Tone,<br/>Metering, Zoom, Flash, Timer, Ratio"]
    DATA --> D2["CameraPreset.kt<br/>UUID, name, desc, fav + org.json"]
    DATA --> D3["PresetRepository.kt<br/>filesDir/camera_presets.json<br/>async IO atomic write + 5 presets"]
    DATA --> D4["CameraCapabilities.kt<br/>Аппаратные лимиты Camera2"]

    CAM --> C1["ProCameraController.kt<br/>UseCaseGroup + ViewPort (3:4/9:16/1:1)<br/>Camera2Interop (ISO/S/MF/WB/Tone/AE_REGIONS)<br/>Pausable 48-bin histogram + telemetry"]

    VM --> V1["CameraViewModel.kt<br/>uiState (low-freq) + telemetry/histogram (isolated)<br/>SharedPreferences keepLastSettings + CRUD"]

    UI --> U1["CameraScreen.kt (~500L)<br/>Permissions, BackHandler, Sensor level,<br/>Static aspect PreviewView, Swipe-hide UI"]
    UI --> U2["ui/components/CameraBars.kt<br/>TopBar, AiryPresetStrip, QuickTools,<br/>LensSelector, ShutterRow, HiddenShutter"]
    UI --> U3["ui/components/CameraOverlays.kt<br/>LiveHistogramOverlay, CompositionOverlay,<br/>PermissionRequestView"]
    UI --> U4["ui/components/ProControlsPanel.kt<br/>Capsule F|S|ISO|EV|WB + SamsungTickDial"]
    UI --> U5["ui/components/PresetDialogs.kt<br/>PresetArchiveSheet, SaveDialog, Full EditDialog"]
    UI --> U6["ui/components/SettingsScreen.kt<br/>One UI Settings + KeepLastSettings + Update"]
    UI --> U7["ui/components/UpdateDialog.kt<br/>GitHubUpdateDialog"]

    UPD --> P1["GitHubUpdater.kt<br/>GitHub Releases API + cache cleanup<br/>FileProvider -> in-place APK install"]

    TEST --> T1["CoreUnitTests.kt<br/>Semver, Shutter format, Settings badges"]
```

---

## Быстрая карта файлов (где что менять)

| Задача | Файл | Ключевые символы |
| :--- | :--- | :--- |
| Добавить параметр камеры | `data/CameraSettings.kt`, `data/CameraPreset.kt`, `camera/ProCameraController.kt` | `CameraSettings`, `settingsToJson/FromJson`, `applySettings()` |
| Изменить логику пресетов / сессии | `data/PresetRepository.kt`, `viewmodel/CameraViewModel.kt` | `saveNewPreset`, `updateFullPreset`, `persistSessionIfEnabled` |
| Править шкалы / капсулу Pro | `ui/components/ProControlsPanel.kt` | `ProControlsPanel`, `SamsungTickDial` |
| Править верхнюю/нижнюю панели | `ui/components/CameraBars.kt` | `CameraTopBar`, `AiryPresetStrip`, `LensSelectorRow`, `ShutterRow` |
| Править гистограмму / сетку / уровень | `ui/components/CameraOverlays.kt` | `LiveHistogramOverlay`, `CompositionOverlay` |
| Править архив / редактор пресетов | `ui/components/PresetDialogs.kt` | `PresetArchiveSheet`, `SavePresetDialog`, `EditPresetDialog` |
| Править экран настроек | `ui/components/SettingsScreen.kt` | `CameraSettingsScreen` |
| Править автообновление | `updater/GitHubUpdater.kt`, `ui/components/UpdateDialog.kt` | `checkForUpdate`, `downloadApk`, `cleanupOldUpdates` |
| Аппаратные кнопки / точка входа | `MainActivity.kt` | `onKeyDown` (Volume shutter) |
| Поднять версию и собрать релиз | `app/build.gradle.kts` | `versionCode`, `versionName`, `outputFileName` |

---

## Поток данных (Data Flow)

```mermaid
flowchart TD
    USER["Жесты / Кнопки громкости / Пресет"] --> VM["CameraViewModel"]
    VM --> PREFS["SharedPreferences (keepLastSettings)"]
    VM --> UISTATE["StateFlow&lt;CameraUiState&gt; (низкая частота)"]
    UISTATE --> CTRL["ProCameraController<br/>UseCaseGroup + ViewPort + Camera2"]
    CTRL --> HW["Camera2 Hardware"]
    HW -->|TotalCaptureResult ~4fps| TELEM["StateFlow&lt;LiveCameraTelemetry&gt;<br/>-> только ProControlsPanel"]
    HW -->|Y-plane ~9fps, пауза при скрытии| HIST["StateFlow&lt;FloatArray&gt;<br/>-> только LiveHistogramOverlay"]
```

---

## Оставшиеся идеи на будущее (Backlog)
- Экспорт / импорт архива пресетов в JSON-файл (через Android Share / SAF).
- Настройка RAW (DNG) + JPEG для устройств с поддержкой `RAW_SENSOR`.
- Поддержка горизонтальной ориентации (поворот иконок по акселерометру).
