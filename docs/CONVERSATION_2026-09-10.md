# 對談紀錄：播放佇列功能

日期：2026-09-10

## 對談目標

在 Android 音樂播放器中加入完整播放佇列功能，包含佇列操作介面、歌曲選單、拖曳排序、儲存為播放清單，以及程序重啟後恢復播放佇列。

## 需求與決策

- 佇列畫面顯示播放歷史、目前歌曲與接下來歌曲。
- 佇列允許加入同一首歌曲多次，每個項目必須具有獨立且穩定的 ID。
- 儲存佇列為播放清單時，依歌曲第一次出現的順序去除重複項目。
- 隨機播放模式下停用拖曳排序與「下一首播放」。
- 單曲循環模式下停用「下一首播放」。
- 點選佇列項目後立即切換並播放該歌曲。
- 移除目前歌曲後接續下一首；沒有其他歌曲時停止播放。
- 空佇列加入歌曲後立即開始播放。
- 清除操作不顯示確認，立即移除接下來歌曲。
- Repeat All 模式下清除接下來歌曲時關閉循環，避免播放完目前歌曲後繞回歷史歌曲。
- 完整佇列可儲存為播放清單。
- 佇列持續保存，直到使用者以新的播放內容取代。
- 程序重啟後恢復佇列、目前索引及播放位置，但保持暫停。
- 功能確認前不更新既有架構與使用說明文件。

## 實作內容

### 佇列資料與持久化

- 新增 `PlaybackQueueDatabase.kt`。
- 建立獨立 Room 資料庫 `playback_queue.db`。
- 新增 `QueueItem`、`PlaybackQueueState`、`QueueSnapshotEntity` 與 `QueueItemEntity`。
- 使用 UUID 作為每個佇列項目的 `mediaId`，讓重複歌曲仍可獨立操作。
- 歌曲 URI 儲存在 `MediaItem.RequestMetadata`，保留既有以 URI 識別歌曲及播放速度的行為。
- 歌曲長度儲存在穩定的 MediaMetadata extras，避免使用 Media3 unstable API。
- 快照資料與項目清單以 Room transaction 原子讀寫。

### PlaybackService

- timeline、切歌、seek 與播放狀態改變時排程保存佇列。
- 播放期間每 5 秒保存一次播放位置。
- Service 啟動時恢復完整佇列、目前項目與位置，並保持暫停。
- Service 結束前取消延遲工作並同步保存最後快照。
- 背景切歌時套用單曲保存速度或預設速度。
- 使用 generation 防止較舊的非同步速度讀取覆蓋使用者的新設定。

### MusicViewModel

- 暴露 `queue: StateFlow<PlaybackQueueState>`。
- 新增以下操作：
  - `addToQueue`
  - `playNext`
  - `playQueueItem`
  - `removeQueueItem`
  - `clearUpcomingQueue`
  - `moveQueueItem`
  - `saveQueueAsPlaylist`
- 依 Media3 的有效播放順序切分歷史、目前與接下來歌曲。
- Controller 尚在連線時暫存加入佇列與下一首播放操作，連線完成後執行。
- 播放已結束時加入歌曲，會切換到新加入的歌曲並開始播放。

### 使用者介面

- 新增 `AppScreen.QUEUE`。
- 在現正播放畫面加入播放佇列入口。
- 新增播放歷史、目前歌曲與接下來歌曲三個區段。
- 支援點選播放、移除、清除、拖曳排序與儲存播放清單。
- 在一般歌曲與播放清單歌曲選單加入「下一首播放」及「加入播放佇列」。
- 佇列畫面不顯示 Mini Player，避免 Queue 與 Now Playing 之間形成返回循環。
- 拖曳結束後重新同步期間收到的佇列更新，避免顯示過期資料。

### Activity 串接

- `MainActivity` 收集播放佇列 StateFlow。
- 將所有佇列操作 callback 傳入 Compose UI。

## 程式審查發現與修正

實作完成後進行了針對 Media3、Room、Service lifecycle 與 Compose 拖曳行為的程式審查，修正以下問題：

- Repeat All 下清除接下來歌曲後仍可能繞回歷史歌曲。
- Service 快速停止時可能取消尚未完成的最後一次快照保存。
- Room 還原時分開讀取快照與項目，可能取得不同世代的資料。
- 非同步播放速度還原可能覆蓋使用者剛選擇的新速度。
- 播放結束後執行「下一首播放」無法直接播放新加入的歌曲。
- Controller 連線期間點選佇列選單可能被靜默忽略。
- Queue 與 Now Playing 之間可能產生返回導覽循環。
- 拖曳期間收到新的 timeline 狀態後，畫面可能保留過期排序。
- Media3 `MediaMetadata.durationMs` 造成 prerelease lint experimental API 錯誤。

## 測試

新增 `PlaybackQueueStateTest.kt`，涵蓋：

- 依有效播放順序切分歷史、目前及接下來歌曲。
- 相同歌曲 URI 在佇列中仍保有不同 entry ID。
- 空佇列沒有目前歌曲。

## 驗證結果

以下工作均已成功：

```text
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintPrerelease
.\gradlew.bat assembleDebug
.\gradlew.bat assemblePrerelease
git diff --check
```

產出檔案：

- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- Prerelease APK：`app/build/outputs/apk/prerelease/app-prerelease.apk`
- Lint 報告：`app/build/reports/lint-results-prerelease.html`
- 單元測試報告：`app/build/reports/tests/testDebugUnitTest/`

Lint 仍列出既有的 SDK、相依套件版本與資源目錄警告，但沒有錯誤，建置成功。

## 變更檔案

- `app/src/main/java/com/miniplayer/app/MainActivity.kt`
- `app/src/main/java/com/miniplayer/app/library/MusicViewModel.kt`
- `app/src/main/java/com/miniplayer/app/playback/PlaybackQueueDatabase.kt`
- `app/src/main/java/com/miniplayer/app/playback/PlaybackService.kt`
- `app/src/main/java/com/miniplayer/app/ui/MiniPlayerApp.kt`
- `app/src/test/java/com/miniplayer/app/playback/PlaybackQueueStateTest.kt`

## 目前狀態

- 核心實作、程式審查與自動驗證已完成。
- 尚待安裝 prerelease APK 進行實機驗收，特別確認程序重啟恢復、系統媒體控制與拖曳操作手感。
- 本次功能變更與此對談紀錄尚未提交 Git。
- 使用者確認功能後，再更新既有架構文件、使用說明與變更紀錄。
