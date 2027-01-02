# 早安康 Morning Care

> 每天的平安，從一聲早安開始。

給長輩用的吃藥提醒 App，搭配家人端遠端關心；按時吃藥可以得到「花」，用來做**早安圖**傳給家人。
Android（Kotlin + Jetpack Compose）＋ Firebase（匿名登入、Cloud Firestore）。

| 長輩：吃藥 | 長輩：看醫生 | 長輩：健康知識 |
|---|---|---|
| ![](docs/screenshots/2_elder_due.png) | ![](docs/screenshots/6_elder_appts.png) | ![](docs/screenshots/7_health.png) |

| 歡迎頁 | 家人：今天 | 家人：新增藥品（拍藥袋＋AI） |
|---|---|---|
| ![](docs/screenshots/1_welcome.png) | ![](docs/screenshots/4_family.png) | ![](docs/screenshots/9_med_edit.png) |

| 長輩：早安圖 | 進階：調整文字 | 早安圖背景 | 文字樣式 |
|---|---|---|---|
| ![](docs/screenshots/10_elder_cards.png) | ![](docs/screenshots/13_card_advanced.png) | ![](docs/screenshots/11_card_gallery.png) | ![](docs/screenshots/12_card_styles.png) |

## 功能

**P0 核心流程**
1. 長輩手機選「我是長輩」→ 畫面出現 6 位數配對碼（長輩不用打字）
2. 家人手機選「我是家人」→ 輸入號碼完成連結
3. 家人新增藥品與每天的吃藥時間
4. 時間到了，長輩手機響鈴＋通知，可以直接在通知上按「我吃好了」
5. 15 分鐘後還沒吃，再提醒一次
6. 家人手機即時看到服藥狀況；超過 30 分鐘沒吃會收到通知

**P1**
- 🏥 回診／領藥行事曆：家人新增，長輩手機在**前一天晚上 7 點**與**當天 2 小時前**提醒
- 長輩端三個大分頁：吃藥／看醫生／健康知識
- 家人可遠端調整長輩手機：字體大小、要不要顯示「看醫生」「健康知識」分頁
- 🔊 語音朗讀、🌱 健康小樹（連續天數）、💌 鼓勵貼圖

**P2**
- 📷 拍藥袋自動填入：ML Kit 中文文字辨識（離線）＋ Gemini 整理欄位（沒網路時改用內建規則解析）
- ✨ AI 白話用藥說明：家人確認後儲存，長輩在「我的藥」可以看、可以聽
- 📖 健康知識：用藥安全、量血壓、防跌倒、飲食、記憶力、疫苗；附官方網站連結
- 📞 常用電話：119、1966 長照專線、1925 安心專線，按一下開啟撥號畫面

**亮點：早安圖＋花朵獎勵**
- 🌸 得到花：按時吃藥（前後 30 分鐘內）+1、一天全部吃完 +2、每連續 7 天 +5；晚吃不給但**永遠不扣**
- 長輩端「早安圖」分頁三步驟：選背景 → 選一句話（會唸出來）→ 加小圖 → 分享（可選 LINE）
- 每天第一張免費，之後每張 2 朵花；「荷花池」「星空」「喜氣」背景用花解鎖；也可以用自己的照片
- 可以「自己寫一句」（也能用鍵盤麥克風說的）；**進階模式**可調字體（粉圓／明體／黑體）、顏色（含彩虹、金色漸層）、大小、位置
- 按「完成並分享」：自動**存到相簿「Pictures/早安康」**、傳給家人，再打開分享選單（LINE 等）
- 「我做過的早安圖」：最近 30 張存在長輩手機裡，可以**免費再分享**
- 背景全部用程式畫（不需要圖片素材），雲端只存參數，家人手機會重畫出同一張圖
- 家人首頁看到最新早安圖，按讚會變成一則鼓勵，長輩手機會顯示並唸出來；家人也會收到「傳來一張早安圖」通知
- 🌱 小樹（連續天數）保留

**加分：AdMob 獎勵廣告「取得更多花朵」**（只有這裡有廣告）
- 長輩在早安圖頁**自己選擇**「看廣告拿花」：看完一段獎勵廣告 +1 朵花，**每天有次數上限**（目前為測試與展示設為 10 次，正式版建議 2 次，刻意比按時吃藥拿到的少，吃藥仍是主要來源）
- 看之前先跳出說明：大約多久、看完按「✕」回來、中途離開不扣花、不用點廣告內容；按鈕都是大按鈕
- **不放橫幅、不放插頁式廣告；家人端完全沒有廣告**；按下確認後才載入，平常不會背景載入
- 只接受普遍級（G）廣告；每天次數用 Firestore 交易檢查，連按也不會重複給花
- 目前使用 Google 官方**測試用** App ID 與獎勵廣告單元 ID（`ads/RewardedAds.kt`、`AndroidManifest.xml`），正式上架前才換成自己的

**介面**：黏土風＋粉圓字體；功能圖示統一為圓角 Material 圖示放在彩色黏土底座上，emoji 只留在有表情的地方（鼓勵貼圖、小樹、早安圖）。

## 文件

- **[期末報告簡報（PDF）](docs/slides/早安康_期末報告.pdf)**
  - **離線版 `docs/slides/早安康_期末報告_離線版.html`**：單一檔案（圖片、字型都內嵌），下載後直接用瀏覽器開啟就能播放、按 E 編輯、按「儲存」下載修改後的檔案、按 N 看講者備註
  - 原始檔 `docs/slides/slides.html`（需搭配專案資料夾內的圖片）；改完後執行 `python docs/slides/build_offline.py` 重新產生離線版
- **[報告講稿與 Demo 流程腳本](docs/demo-script.md)**：12 分鐘時間分配、上台前檢查清單、出狀況的備案
- **[技術文件（A4 可列印 PDF）](docs/tech/早安康_技術文件.pdf)**：架構、資料設計、各功能實作與設計理由、問題與解法、技術問答速查（原始檔 `docs/tech/technical-doc.html`）
- [系統架構圖與技術說明](docs/architecture.md)
- [作品集口試 Q&A 小抄](docs/interview-qa.md)
- [AI 協作聲明（草稿）](docs/ai-disclosure.md)
- [長輩試用與問卷](docs/usability-test.md)

## 第一次設定（Firebase）

1. 到 [Firebase Console](https://console.firebase.google.com/) 開啟（或沿用）專案，
   Android 應用程式的套件名稱為 `com.example.healthapp`。
2. 下載 `google-services.json`，放到 **`app/google-services.json`**。
   ⚠️ 這個倉庫是公開的，這個檔案已列入 `.gitignore`，**請不要上傳**。
3. **Authentication → Sign-in method → 啟用「匿名（Anonymous）」**。
4. **Firestore Database → 建立資料庫**（位置建議 `asia-east1`）。
5. **Firestore → 規則（Rules）**：把本倉庫的 [`firestore.rules`](firestore.rules) 全部貼上並發布。
6. **（AI 功能）AI Logic → 開始使用 → 選「Gemini Developer API」**（免費方案即可）。
   沒有啟用的話，其他功能照常使用，只有「用 AI 幫我寫」會顯示提示；拍藥袋仍可用內建規則辨識。
7. **（AI 功能）App Check 偵錯權杖**：AI Logic 會檢查 App Check，用 Android Studio 安裝的測試版要登記「偵錯權杖」：
   1. 在**家人手機**開 App → 右上角設定 → 最下面「AI 偵錯權杖（測試版）」→ 複製
      （也會印在 Logcat，搜尋 `DebugAppCheckProvider`）
   2. Firebase Console → **App Check → 應用程式** → HealthApp 那一列右邊的 **⋮ → 管理偵錯權杖 → 新增偵錯權杖**，
      名稱隨意（例如 Galaxy A71），值貼上權杖 → 儲存
   3. 回到 App 再按一次「用 AI 幫我寫」
   - 權杖是這支手機專屬的；**解除安裝再重裝會換一組**，要重新登記。權杖等同密碼，不要放進 GitHub 或簡報。
   - 正式上架 Google Play 的版本改用 Play Integrity（程式已準備好，見 `app/src/release/`）。

   目前使用 `gemini-3.5-flash-lite`；若之後 Google 更換模型名稱，修改 `scan/AiHelper.kt` 裡的 `MODEL` 即可。

## 用 Android Studio 開啟

1. `File → Open` 選這個資料夾，等 Gradle 同步完成。
2. 把兩支手機都接上（或一支手機＋模擬器），分別安裝執行。
3. 長輩手機建議設定：
   - 設定 → 應用程式 → 早安康 → 電池 → **不受限制**（避免鬧鐘被省電模式擋掉）
   - 文字轉語音：安裝 Google 語音服務並下載「中文（台灣）」語音

## 每次更新的流程（分支）

- 每次更新會建立新分支 **`ver.西元日期`**（例如 `ver.2026-12-15`；同一天第二次更新用 `ver.2026-12-15b`）。
- **`main` 永遠是「你測試過、確認沒問題」的版本**。你測試 OK 後告訴 Claude，再把該分支合併進 `main`。
- 所有檔案都由 Git 自動更新，**不需要手動挑檔案**。`app/google-services.json` 不在 Git 裡，切換分支不會被動到。

**在 Android Studio 取得新版本：**
1. 右下角點目前的分支名稱（例如 `main`）→ 上方的 **⟳ Fetch**（或選單 Git → Fetch）
2. 在 **Remote Branches → origin → ver.2026-12-15** 上點 → **Checkout**
3. 如果右上角出現 **Sync Now**（Gradle 有變動），按一下再執行
4. 想回到上一個版本：一樣在右下角切回 `main` 或舊的 `ver.` 分支即可

> 若出現「本機有修改，無法切換」：代表你在本機改過檔案。若不需要保留，
> 選 **Git → Rollback** 放棄修改；若要保留，請先告訴 Claude 你改了什麼。

## Demo 建議流程

1. 長輩手機：我是長輩 → 顯示號碼
2. 家人手機：我是家人 → 輸入號碼、稱呼
3. 家人手機：管理藥品 → 新增藥品，時間設成「現在的 2 分鐘後」（＋其他時間）
4. 長輩手機：時間到響鈴 → 在通知上或 App 內按「我吃好了」
5. 家人手機：狀態即時變成「✔ 已吃」
6. 家人手機：傳鼓勵貼圖 → 長輩手機顯示並唸出來
7. 家人手機：回診分頁 → 新增明天的回診 → 長輩手機「看醫生」分頁出現「明天」
8. 家人手機：藥品 → 新增 → 拍藥袋 → 自動填入 → 用 AI 幫我寫 → 儲存
9. 長輩手機：「我的藥」按一下 → 唸出白話說明
10. 長輩手機：按時打卡後出現「得到 🌸 朵花」→ 早安圖分頁 → 做一張並分享
11. 家人手機：首頁看到早安圖 → 按讚回應 → 長輩手機出現鼓勵
12. 長輩手機：早安圖頁往下滑 →「看廣告拿花」→ 看完測試廣告 → 得到 🌸 1 朵

> 正式報告用的精簡版（4 分鐘）見 [docs/demo-script.md](docs/demo-script.md)。

## 專案結構

```
app/src/main/java/com/example/healthapp/
├─ MainActivity.kt / AppViewModel.kt   進入點、畫面路由（身分與配對狀態）
├─ data/        資料模型、Firestore 存取（Repo）、手機本地設定（LocalStore）、服藥時段計算
├─ reminder/    鬧鐘排程（吃藥＋回診）、通知、通知上的打卡按鈕、開機重設、背景同步
├─ scan/        拍藥袋：ML Kit 文字辨識、規則式解析、Gemini（AiHelper）
└─ ui/
   ├─ theme/       黏土風配色、粉圓字體、放大字級
   ├─ components/  黏土卡片／按鈕、語音朗讀、共用元件
   ├─ onboarding/  歡迎、配對畫面
   ├─ elder/       長輩首頁、分頁（看醫生、健康知識）
   ├─ family/      家人首頁、藥品管理、回診管理
   ├─ cards/       早安圖：Canvas 繪圖、編輯器、分享、家人端顯示
   └─ Previews.kt  Android Studio 預覽（假資料）
```

### Firestore 資料結構

```
users/{uid}                        身分（ELDER / FAMILY）、連結的長輩
pairing_codes/{6位數}               配對碼（30 分鐘有效）
elders/{elderId}                   長輩名稱、連續天數、花朵數、已解鎖背景、畫面設定
elders/{elderId}/members/{uid}     已連結的家人
elders/{elderId}/medications/{id}  藥品（名稱、劑量、叮嚀、每天時間、AI 白話說明）
elders/{elderId}/logs/{日期_時間_藥}  服藥紀錄
elders/{elderId}/cheers/{id}       家人的鼓勵
elders/{elderId}/appointments/{id} 回診／領藥
elders/{elderId}/cards/{id}        早安圖（背景、問候語、小圖、日期、是否被按讚）
```

### 設計決策

- **匿名登入＋配對碼**：長輩不需要 Google 帳號密碼，也免去 SHA-1 憑證設定。
- **鬧鐘在長輩手機本地排程**（AlarmManager），不需要網路也會準時響。
- **家人通知用 WorkManager 每 15 分鐘檢查**，不需要架設伺服器或付費方案。
- **Firestore 內建離線快取**，不需要另外做 Room 資料庫。
- **Gemini 透過 Firebase AI Logic 呼叫**：公開倉庫裡不會有 API 金鑰外洩的問題。
- **拍照用系統相機 App**（不需要相機權限）；條碼改為文字辨識，因為台灣藥袋沒有統一的藥品條碼。
- **廣告只用「獎勵廣告」且由長輩主動選擇**：健康 App 不適合在吃藥、看醫生時被插頁廣告打斷；每日上限避免「看廣告」取代「按時吃藥」的動機。
- **衛教內容內建在 App**：沒網路也能看，並附政府機關官方網站連結。

## 測試

```bash
./gradlew :app:testDebugUnitTest
```
（藥袋文字解析、服藥時段狀態計算）

## 授權

字體（皆為 SIL Open Font License 1.1）：
- [jf open 粉圓](https://github.com/justfont/open-huninn-font)：App 介面與早安圖
- [Noto Serif TC（思源宋體）Black](https://fonts.google.com/noto/specimen/Noto+Serif+TC)：早安圖「明體」，只保留常用字以縮小 App；罕用字會自動改用系統字型
