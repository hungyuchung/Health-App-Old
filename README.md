# 長者健康守護 HealthApp

給長輩用的吃藥提醒 App，搭配家人端遠端關心。
Android（Kotlin + Jetpack Compose）＋ Firebase（匿名登入、Cloud Firestore）。

| 歡迎頁 | 長輩首頁 | 家人首頁 |
|---|---|---|
| ![](docs/screenshots/1_welcome.png) | ![](docs/screenshots/2_elder_due.png) | ![](docs/screenshots/4_family.png) |

## 功能（目前進度）

**核心流程（P0，已完成）**
1. 長輩手機選「我是長輩」→ 畫面出現 6 位數配對碼（長輩不用打字）
2. 家人手機選「我是家人」→ 輸入號碼完成連結
3. 家人新增藥品與每天的吃藥時間
4. 時間到了，長輩手機響鈴＋通知，可以直接在通知上按「我吃好了」
5. 15 分鐘後還沒吃，再提醒一次
6. 家人手機即時看到服藥狀況；超過 30 分鐘沒吃會收到通知

**其他**
- 🔊 語音朗讀（目前要吃什麼藥、家人的鼓勵、配對號碼）
- 🌱 健康小樹：連續按時吃藥的天數
- 💌 家人傳鼓勵貼圖與留言給長輩
- 長輩可調整字體大小（大／特大）
- 沒有網路也能打卡，恢復連線後自動上傳

**待做（P1／P2）**
- 回診／領藥行事曆
- 拍藥袋自動辨識藥名（ML Kit 中文文字辨識）
- 衛教資源頁
- Gemini 白話用藥說明

## 第一次設定（Firebase）

1. 到 [Firebase Console](https://console.firebase.google.com/) 開啟（或沿用）專案，
   Android 應用程式的套件名稱為 `com.example.healthapp`。
2. 下載 `google-services.json`，放到 **`app/google-services.json`**。
   ⚠️ 這個倉庫是公開的，這個檔案已列入 `.gitignore`，**請不要上傳**。
3. **Authentication → Sign-in method → 啟用「匿名（Anonymous）」**。
4. **Firestore Database → 建立資料庫**（位置建議 `asia-east1`）。
5. **Firestore → 規則（Rules）**：把本倉庫的 [`firestore.rules`](firestore.rules) 全部貼上並發布。

## 用 Android Studio 開啟

1. `File → Open` 選這個資料夾，等 Gradle 同步完成。
2. 把兩支手機都接上（或一支手機＋模擬器），分別安裝執行。
3. 長輩手機建議設定：
   - 設定 → 應用程式 → 長者健康守護 → 電池 → **不受限制**（避免鬧鐘被省電模式擋掉）
   - 文字轉語音：安裝 Google 語音服務並下載「中文（台灣）」語音

## Demo 建議流程

1. 長輩手機：我是長輩 → 顯示號碼
2. 家人手機：我是家人 → 輸入號碼、稱呼
3. 家人手機：管理藥品 → 新增藥品，時間設成「現在的 2 分鐘後」（＋其他時間）
4. 長輩手機：時間到響鈴 → 在通知上或 App 內按「我吃好了」
5. 家人手機：狀態即時變成「✔ 已吃」
6. 家人手機：傳鼓勵貼圖 → 長輩手機顯示並唸出來

## 專案結構

```
app/src/main/java/com/example/healthapp/
├─ MainActivity.kt / AppViewModel.kt   進入點、畫面路由（身分與配對狀態）
├─ data/        資料模型、Firestore 存取（Repo）、手機本地設定（LocalStore）、服藥時段計算
├─ reminder/    鬧鐘排程、通知、通知上的打卡按鈕、開機重設、背景同步（WorkManager）
└─ ui/
   ├─ theme/       黏土風配色、粉圓字體、放大字級
   ├─ components/  黏土卡片／按鈕、語音朗讀、共用元件
   ├─ onboarding/  歡迎、配對畫面
   ├─ elder/       長輩首頁
   ├─ family/      家人首頁、藥品管理
   └─ Previews.kt  Android Studio 預覽（假資料）
```

### Firestore 資料結構

```
users/{uid}                        身分（ELDER / FAMILY）、連結的長輩
pairing_codes/{6位數}               配對碼（30 分鐘有效）
elders/{elderId}                   長輩名稱、連續天數
elders/{elderId}/members/{uid}     已連結的家人
elders/{elderId}/medications/{id}  藥品（名稱、劑量、叮嚀、每天時間）
elders/{elderId}/logs/{日期_時間_藥}  服藥紀錄
elders/{elderId}/cheers/{id}       家人的鼓勵
```

### 設計決策

- **匿名登入＋配對碼**：長輩不需要 Google 帳號密碼，也免去 SHA-1 憑證設定。
- **鬧鐘在長輩手機本地排程**（AlarmManager），不需要網路也會準時響。
- **家人通知用 WorkManager 每 15 分鐘檢查**，不需要架設伺服器或付費方案。
- **Firestore 內建離線快取**，不需要另外做 Room 資料庫。

## 授權

字體：[jf open 粉圓](https://github.com/justfont/open-huninn-font)（SIL Open Font License 1.1）
