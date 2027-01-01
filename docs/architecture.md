# 早安康 Morning Care｜系統架構

![系統架構](architecture.png)

![核心流程](flow.png)

> 圖檔可直接放進簡報（3200px 寬）。要修改文字：用瀏覽器打開 `docs/diagrams/*.html` 改內容後截圖即可。

## 文字版（GitHub 會自動畫成圖）

```mermaid
flowchart LR
  subgraph E["👵 長輩手機"]
    E1["吃藥提醒<br/>AlarmManager（本機）"]
    E2["大字畫面＋語音 TTS"]
    E3["早安圖編輯器＋花朵"]
    E4["背景同步 WorkManager"]
    E5["取得更多花朵<br/>長輩主動看廣告"]
  end
  subgraph F["☁️ Firebase"]
    F1["Authentication<br/>匿名登入"]
    F2[("Cloud Firestore<br/>即時同步＋離線快取")]
    F3["Security Rules"]
    F4["AI Logic → Gemini"]
    F5["App Check"]
    F6["AdMob<br/>獎勵廣告（測試 ID）"]
  end
  subgraph M["👨‍👩‍👧 家人手機"]
    M1["今天的狀況"]
    M2["藥品／回診管理"]
    M3["拍藥袋 OCR<br/>ML Kit（離線）"]
    M4["早安圖＋按讚"]
  end
  E <-->|"藥品、打卡、早安圖"| F2
  M <-->|"藥品、狀態、鼓勵"| F2
  M3 -->|"OCR 文字"| F4
  F5 -.驗證.-> F4
  F3 -.保護.-> F2
  E5 -->|"看完 +1 花（每日上限）"| F6
```

```mermaid
sequenceDiagram
  participant 家人 as 家人手機
  participant DB as Firestore
  participant 長輩 as 長輩手機
  家人->>DB: 1 新增藥品（每天 08:00）
  DB-->>長輩: 2 即時同步
  長輩->>長輩: 3 排定本機鬧鐘
  Note over 長輩: 4 08:00 響鈴＋語音<br/>沒按 → 15 分鐘後再提醒
  長輩->>DB: 5 我吃好了 → 寫入 logs，+1 朵花
  DB-->>家人: 6 即時顯示「已吃」
  Note over 家人: 超過 30 分鐘沒吃 → 背景檢查發通知
```

## 技術選擇一覽

| 層 | 技術 | 為什麼 |
|---|---|---|
| App | Kotlin、Jetpack Compose、Material 3 | Android 官方推薦的現代寫法；元件化，方便做大字與黏土風 |
| 登入 | Firebase Anonymous Auth＋6 位數配對碼 | 長輩不用記帳號密碼；家人用號碼加入 |
| 資料 | Cloud Firestore | 即時同步、內建離線快取，不需要自己架伺服器或另做 Room 資料庫 |
| 權限 | Firestore Security Rules | 只有長輩本人與已配對的家人能讀寫 |
| 提醒 | AlarmManager（精準鬧鐘）、BootReceiver | 在長輩手機本機排程，沒網路也準時；重開機自動重設 |
| 背景 | WorkManager（每 15 分鐘） | 家人通知、資料同步，不需付費的推播伺服器 |
| 文字辨識 | ML Kit 中文 OCR（離線） | 藥袋照片不用上傳就能辨識 |
| AI | Firebase AI Logic → Gemini（gemini-3.5-flash-lite） | App 內不放 API 金鑰；配合 App Check 防止被盜用 |
| 圖片 | Compose Canvas、GraphicsLayer、FileProvider、MediaStore | 早安圖背景用程式畫；存相簿、分享 LINE |
| 語音 | Android TextToSpeech（zh-TW） | 長輩可以用聽的 |
| 廣告 | Google AdMob 獎勵廣告（Rewarded Ad） | 只在「取得更多花朵」由長輩主動選擇；不放橫幅／插頁；家人端無廣告；限普遍級內容；每日上限用 Firestore 交易檢查 |

## 資料結構（Firestore）

```
users/{uid}                        身分（ELDER / FAMILY）、連結的長輩
pairing_codes/{6位數}               配對碼（30 分鐘有效）
elders/{elderId}                   名稱、連續天數、花朵數、已解鎖背景、畫面設定、今日看廣告次數
 ├─ members/{uid}                  已連結的家人
 ├─ medications/{id}               藥品（名稱、劑量、叮嚀、時間、AI 白話說明）
 ├─ logs/{日期_時間_藥}              服藥紀錄（ID 固定 → 重複打卡不會重複記）
 ├─ appointments/{id}              回診／領藥
 ├─ cheers/{id}                    家人的鼓勵
 └─ cards/{id}                     早安圖（只存參數，家人端重畫）
```
