package com.example.healthapp.data

/**
 * 衛教資源（內建在 App 裡，沒網路也能看）。
 * 內容為一般衛教資訊，整理自政府衛生單位的公開宣導重點；每則都附官方網站連結。
 */
data class HealthTopic(
    val id: String,
    val emoji: String,
    val title: String,
    val points: List<String>,
    val sourceName: String,
    val sourceUrl: String,
)

data class HelpLine(val emoji: String, val number: String, val title: String, val subtitle: String)

object HealthContent {
    private const val HPA = "https://www.hpa.gov.tw"
    private const val FDA = "https://www.fda.gov.tw"
    private const val CDC = "https://www.cdc.gov.tw"

    val topics = listOf(
        HealthTopic(
            "med", "💊", "用藥安全",
            listOf(
                "照醫師、藥師說的時間和份量吃藥，不要自己加量或停藥。",
                "忘記吃藥時，不要下一次吃兩倍；不知道怎麼辦就問藥師。",
                "看病時帶著藥袋，讓醫師知道您正在吃哪些藥。",
                "不要吃別人的藥，也不要把自己的藥給別人。",
                "吃藥後如果頭暈、起疹子或不舒服，要馬上告訴醫師或藥師。",
            ),
            "衛生福利部食品藥物管理署", FDA,
        ),
        HealthTopic(
            "bp", "🩺", "量血壓的好習慣",
            listOf(
                "記住「722」：連續 7 天、每天早晚 2 次、每次量 2 遍。",
                "早上起床一小時內、上完廁所、吃藥和吃早餐前量；晚上睡前量。",
                "量之前先坐著休息 5 分鐘，量的時候不要說話。",
                "把數字記下來，回診時拿給醫師看。",
            ),
            "衛生福利部國民健康署", HPA,
        ),
        HealthTopic(
            "fall", "🚶", "預防跌倒",
            listOf(
                "起床時先坐一下，再慢慢站起來，避免頭暈。",
                "浴室鋪止滑墊、裝扶手，地板保持乾燥。",
                "晚上走道留一盞小夜燈。",
                "穿合腳、防滑的鞋子。",
                "多做適合自己的運動，讓腿更有力氣。",
            ),
            "衛生福利部國民健康署", HPA,
        ),
        HealthTopic(
            "food", "🥗", "健康飲食",
            listOf(
                "少鹽、少油、少糖，多吃蔬菜和水果。",
                "吃飯定時定量，細嚼慢嚥。",
                "多吃魚、豆腐、蛋、牛奶等蛋白質，保持肌肉力氣。",
                "記得喝水；有心臟或腎臟病的人，喝多少水請問醫師。",
            ),
            "衛生福利部國民健康署", HPA,
        ),
        HealthTopic(
            "memory", "🧠", "記憶力的照顧",
            listOf(
                "常忘記剛剛發生的事、一直問同樣的問題，要多注意。",
                "在熟悉的地方迷路、搞不清楚時間，也是警訊。",
                "有這些情形，可以到醫院的神經內科或記憶門診檢查。",
                "多動腦、多運動、多和朋友聊天，幫助頭腦保持靈活。",
            ),
            "衛生福利部國民健康署", HPA,
        ),
        HealthTopic(
            "vaccine", "💉", "打疫苗保護自己",
            listOf(
                "65 歲以上的長輩，每年秋冬可以打公費流感疫苗。",
                "可以問醫師，自己是否需要打肺炎鏈球菌等其他疫苗。",
                "打疫苗前，告訴醫護人員您的身體狀況和正在吃的藥。",
            ),
            "衛生福利部疾病管制署", CDC,
        ),
    )

    val helpLines = listOf(
        HelpLine("🚑", "119", "緊急救護", "身體很不舒服、跌倒受傷"),
        HelpLine("🏠", "1966", "長照服務專線", "申請居家照顧、交通接送等服務"),
        HelpLine("💚", "1925", "安心專線", "心情不好、想找人說說話（24 小時）"),
    )

    const val DISCLAIMER = "以上是一般衛教資訊，每個人的身體狀況不同，請以醫師、藥師的建議為準。"
}
