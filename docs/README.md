# 專案文件

本目錄集中保存 mini 音樂播放器的產品、使用、開發與規劃文件。專案入口、授權及 GitHub 社群文件保留在儲存庫根目錄，以便 GitHub 正確辨識。

## 使用者文件

- [使用指南](USER_GUIDE.md)：安裝、權限、音樂瀏覽、播放清單與播放控制。
- [隱私說明](PRIVACY.md)：裝置資料存取、本機儲存、網路使用與資料刪除。

## 開發者文件

- [系統架構與技術文件](ARCHITECTURE.md)：元件邊界、資料流、MediaStore、Room、Media3、持久化、建置與已知限制。
- [開發與建置](DEVELOPMENT.md)：環境需求、架構、Build Type、建置指令與發行流程。
- [版本紀錄](CHANGELOG.md)：已發行版本的功能與調整。
- [App 優化建議](APP_OPTIMIZATION.md)：介面、功能、可靠性、無障礙與工程品質改善方向。
- [App 優化待辦清單](OPTIMIZATION_TODO.md)：以核取方塊追蹤已完成與後續優化工作。

## 根目錄文件

- [專案說明](../README.md)
- [貢獻指南](../CONTRIBUTING.md)
- [安全性政策](../SECURITY.md)
- [MIT License](../LICENSE)

## 維護原則

- 使用者可見行為變更時，同步更新 `USER_GUIDE.md`。
- 建置需求、架構或發行流程變更時，同步更新 `DEVELOPMENT.md`。
- 元件責任、資料流、儲存、播放或平台整合變更時，同步更新 `ARCHITECTURE.md`。
- 權限、資料存取或備份行為變更時，同步更新 `PRIVACY.md`。
- 每次發行前更新 `CHANGELOG.md`，並讓內容與 GitHub Release 說明一致。
- 完成優化項目後更新 `OPTIMIZATION_TODO.md`，並視需要同步調整 `APP_OPTIMIZATION.md`。
