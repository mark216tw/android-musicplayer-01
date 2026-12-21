# mini 音樂播放器

一款使用 Kotlin 與 Jetpack Compose 開發的 Android 離線音樂播放器。應用程式透過 Android `MediaStore` 讀取裝置上的音樂，支援分類瀏覽、搜尋、播放清單、播放佇列、背景播放、專輯封面與睡眠定時器。

> 目前版本為 `1.5.0-prerelease`。這是使用 Debug 金鑰簽署的測試預發行版本，不是正式上線版本。

## 主要功能

- 掃描手機與可用 SD 卡中的本機音樂
- 依曲目、資料夾、專輯及藝人瀏覽
- 依歌名、藝人或新增日期排序
- 依曲名、藝人或專輯搜尋，支援一鍵清除條件
- 建立、重新命名、刪除及手動排序播放清單，支援批次加入、從歌曲選單加入播放清單及移除個別歌曲
- 從資料夾、專輯或藝人快速建立播放清單
- 背景播放、系統媒體控制及通知列控制
- 迷你播放器與現正播放畫面顯示專輯封面，支援內嵌封面、Android 10 以上系統縮圖、解碼尺寸限制、快取與相鄰歌曲封面預先載入
- 播放／暫停、上一首（3 秒內切換上一首，超過 3 秒重播目前歌曲）、下一首、進度調整、隨機與循環播放，並保存隨機及循環模式
- 全域預設速度及可記憶的單曲播放速度
- 可檢視、編輯、排序及保存的播放佇列，並在程序重啟後恢復佇列與位置
- 5 至 60 分鐘或目前歌曲播完時停止的睡眠定時器
- 分類播放錯誤並限制連續自動跳過次數
- 淺色、深色、跟隨系統與自訂主題色

## 系統需求

- Android 8.0（API 26）或以上
- 音樂／音訊讀取權限

## 安裝

1. 前往本專案的 [Releases](../../releases) 頁面。
2. 下載最新 Pre-release 中的 `app-prerelease.apk`。
3. 在 Android 裝置上允許從該來源安裝 APK。
4. 開啟應用程式並授予音樂／音訊讀取權限。

預發行 APK 的 Application ID 為 `com.miniplayer.app`，與 Debug APK 相同；Version Name 為 `1.5.0-prerelease`。使用相同 Debug 簽章安裝時，兩種 APK 會互相覆蓋，不能同時安裝。

## 文件

- [文件索引](docs/README.md)
- [系統架構與技術文件](docs/ARCHITECTURE.md)
- [使用指南](docs/USER_GUIDE.md)
- [開發與建置](docs/DEVELOPMENT.md)
- [隱私說明](docs/PRIVACY.md)
- [App 優化建議](docs/APP_OPTIMIZATION.md)
- [App 優化待辦清單](docs/OPTIMIZATION_TODO.md)
- [貢獻指南](CONTRIBUTING.md)
- [安全性政策](SECURITY.md)
- [版本紀錄](docs/CHANGELOG.md)

## 技術架構

- Kotlin 2.1.0、JDK 17
- Jetpack Compose、Material 3
- AndroidX Media3、ExoPlayer、MediaSessionService
- Room、DataStore、ViewModel、StateFlow
- Android Gradle Plugin 8.7.3、Gradle Wrapper 8.9

專案採單一 `:app` 模組。音樂檔案不會匯入或複製至應用程式，音樂庫資料由 `MediaStore` 重新建立；播放清單與播放佇列快照存於 Room，主題、播放速度、隨機及循環偏好存於 DataStore。

## 已知限制

- 僅支援裝置上的本機音樂，不支援串流或雲端來源。
- 歌曲列表與系統媒體通知尚未顯示專輯封面；MediaStore `ALBUM_ID` 查詢尚未支援。
- 尚未提供歌詞、等化器與下載功能。
- 睡眠定時器不會在播放服務被系統終止後恢復。
- `release` Build Type 尚未設定正式發行簽章。

## 授權

本專案採用 [MIT License](LICENSE)。
