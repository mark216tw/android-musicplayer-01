# 系統架構與技術文件

最後更新：2026-12-20

## 1. 文件目的

本文件說明 mini 音樂播放器目前已實作的系統架構、資料流、儲存方式、播放機制、平台整合與建置設定，供開發、維護、除錯及後續重構參考。

本專案是一個 Android 離線音樂播放器，主要技術如下：

- Kotlin 與 Java 17
- Jetpack Compose 與 Material 3
- Android MediaStore
- AndroidX Media3、ExoPlayer 與 MediaSessionService
- Room
- Preferences DataStore
- ViewModel、StateFlow 與 Kotlin Coroutines

## 2. 架構摘要

專案採單一 `:app` 模組、單 Activity 與 Compose UI。程式目前沒有 DI framework、Navigation Compose 或獨立 domain/use-case 層。

主要責任分工：

- `MainActivity`：權限、Activity lifecycle、ViewModel 狀態收集及 UI callback 串接。
- `MiniPlayerApp`：畫面、元件及 App 內導航狀態。
- `MusicViewModel`：協調音樂庫、播放清單、播放佇列、MediaController、播放狀態、封面載入與速度偏好。
- `MusicRepository`：查詢 Android MediaStore。
- `PlaylistDatabase`：保存播放清單、歌曲 URI 關聯及排序。
- `PlaybackService`：持有 ExoPlayer 與 MediaSession，負責背景播放、佇列快照、睡眠定時器、模式保存及錯誤恢復。
- `ThemeViewModel`：管理主題狀態與持久化。

```mermaid
flowchart LR
    UI[Compose UI<br/>MiniPlayerApp] -->|操作 callback| ACT[MainActivity]
    ACT --> MVM[MusicViewModel]
    ACT --> TVM[ThemeViewModel]

    MVM --> REPO[MusicRepository]
    REPO --> MS[(Android MediaStore)]

    MVM --> DAO[PlaylistDao]
    DAO --> ROOM[(Room<br/>playlists.db)]

    SERVICE --> QROOM[(Room<br/>playback_queue.db)]

    MVM --> CTRL[MediaController]
    CTRL <--> SERVICE[PlaybackService]
    SERVICE --> SESSION[MediaSession]
    SESSION --> PLAYER[ExoPlayer]
    SESSION <--> SYSTEM[系統通知／媒體控制]

    MVM --> PDS[(playback_settings)]
    SERVICE --> PDS
    TVM --> TDS[(theme_settings)]
    ACT --> SP[(permission_state)]
```

## 3. 專案結構

```text
mini-music-player/
├─ app/
│  ├─ build.gradle.kts
│  ├─ proguard-rules.pro
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml
│     │  ├─ java/com/miniplayer/app/
│     │  │  ├─ MainActivity.kt
│     │  │  ├─ library/
│     │  │  ├─ playback/
│     │  │  ├─ playlist/
│     │  │  ├─ theme/
│     │  │  └─ ui/
│     │  └─ res/
│     └─ test/java/com/miniplayer/app/playback/
├─ docs/
├─ build.gradle.kts
└─ settings.gradle.kts
```

### 3.1 套件責任

| 套件 | 主要檔案 | 責任 |
|---|---|---|
| `com.miniplayer.app` | `MainActivity.kt` | App 入口、權限、狀態收集與事件串接 |
| `library` | `Song.kt`、`MusicRepository.kt`、`MusicViewModel.kt` | 音樂模型、MediaStore 查詢與主要應用狀態 |
| `playback` | `PlaybackService.kt`、`PlaybackPreferences.kt`、`PlaybackModels.kt`、`PlaybackArtworkLoader.kt` | 背景播放、播放偏好、階段、錯誤分類、恢復政策與封面解碼快取 |
| `playlist` | `PlaylistDatabase.kt` | Room entities、DAO、transaction 與清單排序 |
| `theme` | `ThemeSettings.kt`、`ThemePreferences.kt`、`ThemeViewModel.kt`、`MiniPlayerTheme.kt` | 主題模型、偏好與 Material 3 配色 |
| `ui` | `MiniPlayerApp.kt` | 所有 Compose 畫面、元件及本機導航 |

## 4. UI 與狀態管理

### 4.1 單向資料流

1. `MainActivity` 使用 `collectAsStateWithLifecycle()` 收集 ViewModel 的 `StateFlow`。
2. Activity 將 state 與 callback 傳入 `MiniPlayerApp`。
3. 使用者操作透過 callback 回到 ViewModel。
4. ViewModel 更新 StateFlow、Room、DataStore 或 MediaController。
5. Compose 收到新 state 後重新組合畫面。

主要公開狀態：

- `ThemeViewModel.settings`
- `MusicViewModel.library`
- `MusicViewModel.playback`
- `MusicViewModel.queue`
- `MusicViewModel.playlists`
- `MusicViewModel.playlistDetail`

### 4.2 導航

目前未導入 Navigation Compose。根畫面以 `AppScreen` enum 與 Compose `remember` 管理：

```text
HOME
├─ SETTINGS
├─ CATEGORY
├─ PLAYLISTS
│  └─ PLAYLIST
└─ NOW_PLAYING
   └─ QUEUE
```

`NOW_PLAYING` 會記錄來源畫面，返回時回到原來源。Android 返回鍵由各畫面的 `BackHandler` 處理。

導航、搜尋、排序、Dialog、多選與捲動狀態多數使用 `remember`，Activity 或程序重建後不保證恢復。

### 4.3 UI 集中度

`MiniPlayerApp.kt` 目前集中所有主要畫面與共用元件，包括：

- 首頁與分類入口
- 曲目、資料夾、專輯、藝人列表
- 搜尋與排序
- 播放清單總覽、明細、加入歌曲流程與單曲加入播放清單 Dialog
- 長按拖曳播放清單排序
- 迷你播放器與現正播放
- 播放佇列與睡眠定時器 Dialog
- 播放速度 Dialog
- 設定、權限、空白及錯誤狀態

## 5. 音樂庫與 MediaStore

### 5.1 掃描流程

`MainActivity.onResume()` 會重新檢查媒體權限；有權限時呼叫 `MusicViewModel.scanMusic()`，無權限時清除記憶體音樂庫。

```mermaid
sequenceDiagram
    participant A as MainActivity
    participant VM as MusicViewModel
    participant R as MusicRepository
    participant M as MediaStore
    participant U as Compose UI

    A->>VM: scanMusic()
    VM->>U: isLoading = true
    VM->>R: loadSongs()
    R->>M: 查詢 external volumes
    loop 每個 volume
        R->>M: query(IS_MUSIC != 0)
        M-->>R: Cursor
    end
    R-->>VM: List<Song>
    VM->>VM: 驗證 scanGeneration
    VM-->>U: MusicLibraryState
```

### 5.2 平台差異

- API 29 以上查詢 `MediaStore.getExternalVolumeNames()` 的所有 external volumes。
- API 26 至 28 使用 `MediaStore.Audio.Media.EXTERNAL_CONTENT_URI`。
- API 29 以上優先由 `RELATIVE_PATH` 取得資料夾名稱。
- API 30 以上查詢 `GENRE`。
- 查詢條件為 `IS_MUSIC != 0`。
- 合併結果依 URI 去重，最後依曲名排序。

### 5.3 Song 模型

`Song` 保存：

- MediaStore ID 與 content URI
- 曲名、藝人、專輯、流派與作曲家
- 資料夾名稱
- 歌曲長度
- MediaStore 新增時間

MediaStore 結果只保存在 `MusicLibraryState` 記憶體中，不會複製音樂檔案，也不會建立另一份音樂索引資料庫。

### 5.4 掃描競態保護

`MusicViewModel` 使用 `scanGeneration` 防止舊掃描在權限撤銷或新掃描啟動後回寫過期資料。掃描進行中收到的另一個掃描要求目前會直接忽略。

## 6. 播放清單與 Room

### 6.1 資料庫設定

- 資料庫：`playlists.db`
- 版本：`2`
- Schema export：關閉
- Migration：`fallbackToDestructiveMigration(dropAllTables = true)`

資料庫版本不相容時會清除並重建播放清單資料。

### 6.2 Schema

```mermaid
erDiagram
    PLAYLISTS ||--o{ PLAYLIST_SONGS : contains

    PLAYLISTS {
        LONG id PK
        STRING name
        LONG createdAt
        INT position
    }

    PLAYLIST_SONGS {
        LONG playlistId PK,FK
        STRING songUri PK
        INT position
    }
```

`playlist_songs` 使用 `(playlistId, songUri)` 複合主鍵，刪除播放清單時透過 foreign key cascade 清除關聯。

### 6.3 主要資料流

- 新播放清單插入 `position = 0`，原有清單整體向後位移。
- 長按拖曳結束後，UI 傳送 ordered IDs，由 DAO transaction 重新寫入連續 position。
- 批次加入歌曲會去除重複 URI、排除已存在項目並在 transaction 內配置位置。
- 播放清單明細依歌曲 position 讀取 URI，再與目前 MediaStore 音樂庫對應成 `Song`。
- 暫時不存在的 URI 保留在 Room，但不顯示也不計入目前可播放數量。

播放清單資料變更不會修改已建立的 ExoPlayer timeline；下次重新播放該清單時才會使用新內容。

## 7. 播放架構

### 7.1 Service 端

`PlaybackService` 繼承 `MediaSessionService`，持有單一 ExoPlayer 與 MediaSession：

- 設定 music audio attributes。
- 由播放器處理 Audio Focus。
- 啟用耳機拔除等 becoming noisy 處理。
- 提供系統媒體通知與外部媒體控制。
- 點擊媒體通知時透過 `PendingIntent` 開啟 `MainActivity`。
- 保存及還原 shuffle、repeat。
- 保存及還原播放佇列、目前項目與播放位置，還原後維持暫停。
- 接收 MediaSession 自訂指令並管理睡眠定時器。
- 執行分類錯誤後的有限自動跳過。

### 7.2 Controller 端

`MusicViewModel` 使用 `SessionToken` 與 `MediaController.Builder.buildAsync()` 連接 Service。

連線成功後：

1. 註冊 `Player.Listener`。
2. 將 Player 狀態映射成 `PlaybackState`。
3. 執行連線前暫存的播放要求。
4. 查詢 Service 中的睡眠定時器狀態。
5. 每 500 ms 更新 position、duration 與睡眠定時器剩餘時間。

選歌時會將 UI 當下的歌曲清單轉成 MediaItem timeline：

```text
Song list → MediaItem list → setMediaItems → prepare → play
```

MediaItem 使用 UUID 作為佇列項目 `mediaId`，歌曲 URI 保存在 request metadata，並附帶曲名、藝人、專輯及長度 metadata。相同歌曲因此可在佇列中存在多個獨立項目。

### 7.3 專輯封面

`PlaybackState.artwork` 由 `MusicViewModel` 維護。歌曲變更或播放器中繼資料更新時，封面載入流程如下：

1. 先檢查目前 URI 的記憶體快取，或沿用目前播放狀態已載入的封面。
2. 未快取時，`PlaybackArtworkLoader` 在 `Dispatchers.IO` 以歌曲 URI 為來源：先由 `MediaMetadataRetriever` 讀取內嵌圖片，Android 10（API 29）以上再嘗試 `ContentResolver.loadThumbnail`。
3. 取得目前歌曲封面後，背景依序預先載入佇列中上一首與下一首的封面。
4. 當播放器發出中繼資料更新且不是歌曲切換事件時（`shouldUseMetadataArtworkFallback`），才將 `mediaMetadata.artworkData` 視為後備封面解碼。
5. 圖片以 `inSampleSize` 降低取樣尺寸，最長邊限制為 768px，並以 URI 為鍵快取 12 筆 `ImageBitmap`。

載入與預先載入工作會在切換歌曲或 ViewModel 清除時取消，完成後只於 URI 仍相符時寫回，避免舊封面覆蓋目前歌曲。迷你播放器與現正播放畫面顯示封面，無封面或載入失敗時顯示音樂圖示占位。目前尚未設定 Media3 `artworkUri`，因此系統媒體通知不顯示封面。

### 7.4 播放階段

| App phase | 來源／意義 |
|---|---|
| `CONNECTING` | MediaController 正在連線 |
| `IDLE` | Player 尚未準備或已停止 |
| `BUFFERING` | `Player.STATE_BUFFERING` |
| `READY` | `Player.STATE_READY`，可為播放或暫停 |
| `ENDED` | 目前 timeline 已播放完畢 |
| `ERROR` | Player error 或 Controller 連線錯誤 |

播放結束後按播放鍵，會依目前 shuffle order 找到第一個項目並重新播放整個佇列。

迷你播放器與現正播放畫面的連線、緩衝狀態會延遲 350 ms 才顯示，避免短暫緩衝造成閃爍；現正播放另以封面底部浮層呈現連線與緩衝狀態，速度標籤則位於標題列。

```mermaid
stateDiagram-v2
    [*] --> CONNECTING
    CONNECTING --> IDLE: Controller connected
    IDLE --> BUFFERING: prepare/play
    BUFFERING --> READY
    READY --> BUFFERING: seek/transition
    READY --> ENDED: queue completed
    BUFFERING --> ERROR: PlaybackException
    READY --> ERROR: PlaybackException
    ERROR --> BUFFERING: retry or skip
    ENDED --> BUFFERING: replay queue
```

## 8. 播放錯誤與恢復

### 8.1 錯誤分類

`PlaybackErrorClassifier` 依 Media3 error code 與 exception cause chain 分類：

| 類型 | 判斷來源 | UI 操作 |
|---|---|---|
| `MISSING_FILE` | File not found code 或 `FileNotFoundException` | 重新掃描；有下一首時可跳過 |
| `PERMISSION` | No permission code 或 `SecurityException` | 開啟 App 設定 |
| `DECODER` | Media3 解析與解碼錯誤範圍 | 有下一首時跳過，否則重試 |
| `IO` | Media3 I/O 錯誤範圍或 `IOException` | 重試；有下一首時可跳過 |
| `UNKNOWN` | 無法可靠歸類 | 通用重試 |

底層 exception message 不直接顯示給使用者；UI 使用固定且可操作的訊息。

### 8.2 自動跳過政策

Service 允許下列錯誤自動跳過：

- 檔案遺失
- 解碼或格式問題
- I/O 讀取問題

權限及未知錯誤不自動跳過。`PlaybackErrorRecoveryPolicy` 最多允許連續自動跳過 3 首，並記錄已失敗的 timeline index，防止 repeat 或 shuffle 回到同一失敗項目。

計數會在以下情況重設：

- 使用者手動切換歌曲。
- timeline 被新佇列取代。
- 終止錯誤後使用者手動重試。
- 同一首歌曲成功播放 3 秒。
- 正常歌曲轉換。

自動跳過會保留原本的 `playWhenReady`，不會在使用者原本暫停時擅自開始播放。

## 9. 偏好與本機儲存

| 儲存技術 | 名稱 | 內容 |
|---|---|---|
| Room | `playlists.db` | 播放清單、歌曲 URI 關聯及排序 |
| Room | `playback_queue.db` | 播放佇列項目、目前項目與播放位置快照 |
| Preferences DataStore | `theme_settings` | 主題模式、預設色票與自訂色相 |
| Preferences DataStore | `playback_settings` | 預設速度、單曲速度、shuffle、repeat |
| SharedPreferences | `permission_state` | 是否曾要求媒體權限 |
| 記憶體 | `MusicLibraryState` | MediaStore 掃描結果 |
| PlaybackService memory | sleep timer | 倒數截止時間或等待播放完畢的佇列項目 ID |

Manifest 目前設定 `android:allowBackup="true"`，且沒有額外的 backup exclusion rules，因此 Room、DataStore 與 SharedPreferences 可能由 Android 系統備份及還原。播放清單保存的是裝置 MediaStore URI；資料還原至不同裝置後，這些 URI 可能失效，目前沒有自動驗證或重新連結策略。

### 9.1 播放模式

Shuffle 與 repeat 由 Service-owned Player listener 保存。Service 啟動時非同步讀取 DataStore，並以獨立旗標處理載入期間的模式變更，避免舊設定覆蓋使用者剛做的操作。

Repeat 切換順序：

```text
OFF → ALL → ONE → OFF
```

### 9.2 播放速度

- 全域預設速度保存在 DataStore。
- 單曲速度 key 為 `song_speed_<SHA-256(uri)>`。
- MediaItem 切換後由 `MusicViewModel` 讀取並套用單曲速度；若無保存值則使用全域預設。

播放佇列在 timeline、切歌、seek 與播放狀態變更後以 debounce 保存，播放期間每 5 秒 checkpoint，Service 結束前再保存最後快照。重新啟動後還原佇列、目前項目及位置，但不自動播放。

### 9.3 睡眠定時器

`MusicViewModel` 透過 MediaSession custom command 設定、取消或查詢睡眠定時器；`PlaybackService` 是定時器狀態的權威來源，並向已連線 Controller 廣播變更。分鐘模式依 `SystemClock.elapsedRealtime()` 計算，時間到後暫停播放器；歌曲播完模式綁定設定當下的佇列 entry ID，自然切歌或單曲循環時暫停，手動切歌則取消。

睡眠定時器只存在於播放服務記憶體，不在服務或程序終止後恢復。

### 9.4 主題

主題支援跟隨系統、淺色與深色模式，以及預設色票或自訂 HSL 色相。`ThemeViewModel` 立即更新 UI，並在短暫 debounce 後寫入 DataStore。

## 10. 權限與 Android 整合

### 10.1 權限矩陣

| Android 版本 | 執行期媒體權限 |
|---|---|
| API 26 至 32 | `READ_EXTERNAL_STORAGE` |
| API 33 以上 | `READ_MEDIA_AUDIO` |

Manifest 另外宣告：

- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK`

`PlaybackService` 設定為 `exported=false` 與 `foregroundServiceType="mediaPlayback"`。

### 10.2 權限狀態

Activity 使用 Activity Result API 要求權限，並以 SharedPreferences 記錄是否曾要求過該權限，搭配 `shouldShowRequestPermissionRationale()` 推定永久拒絕。永久拒絕時 UI 可開啟 App 系統設定。

## 11. 建置與版本

### 11.1 Toolchain

| 元件 | 版本 |
|---|---|
| Android Gradle Plugin | 8.7.3 |
| Gradle Wrapper | 8.9 |
| Kotlin | 2.1.0 |
| KSP | 2.1.0-1.0.29 |
| Java／Kotlin JVM target | 17 |
| compileSdk／targetSdk | 35 |
| minSdk | 26 |

主要 runtime 依賴：

| 依賴 | 版本 |
|---|---|
| Compose BOM | 2024.12.01 |
| Activity Compose | 1.10.0 |
| Lifecycle Compose | 2.8.7 |
| DataStore Preferences | 1.1.1 |
| Media3 ExoPlayer／Session | 1.5.1 |
| Room | 2.7.0 |

### 11.2 Build Types

| Build Type | Application ID | Version Name | R8／資源縮減 | 簽章 |
|---|---|---|---|---|
| `debug` | `com.miniplayer.app` | `1.5.0` | 關閉 | Debug |
| `release` | `com.miniplayer.app` | `1.5.0` | 關閉 | 未設定正式簽章 |
| `prerelease` | `com.miniplayer.app` | `1.5.0-prerelease` | 開啟 | Debug |

所有 Build Type 的 `versionCode` 目前為 `6`。Gradle configuration 時會以 UTC 時間產生 `BuildConfig.BUILD_NUMBER`，格式為 `yyyyMMdd.HHmmss.SSS`。

## 12. 測試現況

目前有三個 JUnit 4 測試類別：

- `app/src/test/java/com/miniplayer/app/playback/PlaybackModelsTest.kt`
- `app/src/test/java/com/miniplayer/app/playback/PlaybackQueueStateTest.kt`
- `app/src/test/java/com/miniplayer/app/playback/PlaybackArtworkLoaderTest.kt`

測試範圍：

- 播放錯誤分類。
- 最多三次連續自動跳過。
- 權限錯誤不自動跳過。
- 不重訪失敗項目。
- Recovery policy reset。
- 播放佇列狀態處理。
- 封面解碼取樣尺寸計算。
- 封面中繼資料後備判斷。

目前沒有 Room、ViewModel、Compose UI、MediaSession Service、MediaStore 或 instrumented tests，也沒有 CI workflow。

## 13. 已知架構限制

- `MusicViewModel` 同時負責音樂庫、播放清單、MediaController、播放狀態與速度，責任集中。
- `MiniPlayerApp.kt` 集中所有畫面與元件，檔案較大。
- 沒有 dependency injection、domain layer、Navigation Compose 或正式 back stack。
- 多數 UI 與導航狀態未使用 `rememberSaveable` 或 `SavedStateHandle`。
- MediaStore 每次掃描皆全量載入，沒有 ContentObserver、paging 或持久索引。
- 不同 volume/path 的同名末層資料夾可能合併。
- 播放清單歌曲只以 MediaStore URI 識別，檔案移動或重新索引後沒有重新連結策略。
- Room schema 未匯出，且沒有 migration；版本不符時會清除資料。
- 空白播放清單建立與重新命名沒有一致的重複名稱限制。
- 單首加入播放清單的 position 查詢與 insert 不在同一 transaction。
- 播放清單內歌曲尚未支援拖曳排序。
- 播放 Service 與 ViewModel 共同持有播放政策；單曲速度仍由 ViewModel 套用。
- 專輯封面僅顯示於 App 內迷你播放器與現正播放，歌曲列表與系統媒體通知尚未顯示，也未查詢 MediaStore `ALBUM_ID`。
- 播放位置 ticker 在 ViewModel 生命週期內每 500 ms 執行，未依畫面可見性節流。
- 正式 `release` 尚未配置正式簽章，R8 目前只在 `prerelease` 啟用。
- UI 文字大多硬編碼於 Kotlin，完整在地化與部分無障礙語意尚未完成。

後續改善方向與優先順序請參考 [App 優化建議](APP_OPTIMIZATION.md) 及 [App 優化待辦清單](OPTIMIZATION_TODO.md)。

## 14. 維護原則

以下變更應同步更新本文件：

- 新增模組、資料層或 domain layer。
- 改變 MediaStore、Room schema 或 migration 策略。
- 改變 PlaybackService、MediaSession、錯誤恢復或狀態模型。
- 新增持久化資料、權限或平台整合。
- 調整 SDK、核心依賴、Build Type、簽章或發布流程。
- 增加測試層級、CI 或品質閘門。

建置指令與發行操作請參考 [開發與建置](DEVELOPMENT.md)。
