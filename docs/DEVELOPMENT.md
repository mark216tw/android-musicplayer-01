# 開發與建置

## 環境需求

- JDK 17
- Android Studio 或 Android SDK Command-line Tools
- Android SDK Platform 35
- Git

專案使用 Gradle Wrapper 8.9。首次建置時需要網路下載 Gradle 與 Maven 依賴。

## 取得專案

```bash
git clone https://github.com/mark216tw/mini-music-player.git
cd mini-music-player
```

使用 Android Studio 開啟根目錄，或在本機設定 `ANDROID_HOME`。也可以建立不提交至 Git 的 `local.properties`：

```properties
sdk.dir=C\:\\Users\\你的帳號\\AppData\\Local\\Android\\Sdk
```

## 專案結構

完整元件關係、資料流、儲存 schema 與播放架構請參考 [系統架構與技術文件](ARCHITECTURE.md)。

```text
mini-music-player/
├─ app/
│  ├─ build.gradle.kts
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ java/com/miniplayer/app/
│     │  ├─ MainActivity.kt
│     │  ├─ library/
│     │  ├─ playback/
│     │  ├─ playlist/
│     │  ├─ theme/
│     │  └─ ui/
│     └─ res/
├─ docs/
├─ build.gradle.kts
└─ settings.gradle.kts
```

主要職責：

- `MainActivity`：權限處理、Compose 根節點與 ViewModel 狀態收集。
- `MiniPlayerApp`：畫面、元件及應用程式內部導航狀態。
- `MusicRepository`：查詢 Android `MediaStore`。
- `MusicViewModel`：協調音樂庫、播放控制與播放清單。
- `PlaybackService`：Media3 `MediaSessionService` 與 ExoPlayer。
- `PlaylistDatabase`：Room 實體、DAO 與播放清單交易。
- `ThemePreferences`、`PlaybackPreferences`：DataStore 偏好設定。

## Build Types

| Build Type | Application ID | Version Name | R8／資源縮減 | 簽章 |
|---|---|---|---|---|
| `debug` | `com.miniplayer.app` | `1.3.0` | 關閉 | Debug |
| `release` | `com.miniplayer.app` | `1.3.0` | 關閉 | 未設定正式簽章 |
| `prerelease` | `com.miniplayer.app` | `1.3.0-prerelease` | 開啟 | Debug |

所有 Build Type 的 Version Code 目前皆為 `4`。`prerelease` 僅供測試，不應上架應用程式商店。

## 建置指令

Windows PowerShell：

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat assemblePrerelease
.\gradlew.bat bundlePrerelease
.\gradlew.bat installDebug
.\gradlew.bat installPrerelease
```

macOS 或 Linux：

```bash
./gradlew assembleDebug
./gradlew assemblePrerelease
./gradlew bundlePrerelease
./gradlew installDebug
./gradlew installPrerelease
```

預發行 APK 產出位置：

```text
app/build/outputs/apk/prerelease/app-prerelease.apk
```

## 品質檢查

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintPrerelease
.\gradlew.bat connectedDebugAndroidTest
```

目前已有播放錯誤分類與自動恢復政策、佇列狀態、封面解碼取樣尺寸及封面後備判斷的 JUnit 單元測試；尚未加入儀器測試。新增功能時應優先補上 ViewModel、Room DAO、MediaSession Service 與 Compose UI 測試。

## 發行流程

1. 更新 `versionCode`、`versionName` 與 `docs/CHANGELOG.md`。
2. 執行測試與 lint。
3. 建置對應 Build Type。
4. 驗證套件 ID、版本、簽章與 APK 雜湊。
5. 建立 Git 標籤及 GitHub Release。
6. 測試版本必須勾選 GitHub 的 Pre-release 選項，並在說明中標示 Debug 簽章。

正式發行前必須另外建立安全保存的正式簽章設定，不可使用目前的 Debug 金鑰。
