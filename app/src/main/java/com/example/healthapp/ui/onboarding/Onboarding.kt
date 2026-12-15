package com.example.healthapp.ui.onboarding

import com.example.healthapp.ui.components.AppIcons
import com.example.healthapp.ui.components.ClayIcon
import com.example.healthapp.ui.components.IconText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import com.example.healthapp.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.healthapp.data.Member
import com.example.healthapp.data.PairingException
import com.example.healthapp.data.Repo
import com.example.healthapp.ui.components.ClayButton
import com.example.healthapp.ui.components.ClayCard
import com.example.healthapp.ui.components.ClayRoundButton
import com.example.healthapp.ui.components.clay
import com.example.healthapp.ui.components.rememberSpeaker
import com.example.healthapp.ui.theme.Clay
import kotlinx.coroutines.launch

/** App 圖示（與桌面圖示相同的太陽＋山丘） */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Box(modifier.clay(Clay.Butter, cornerRadius = 40.dp, elevation = 10.dp).clip(RoundedCornerShape(40.dp))) {
        androidx.compose.foundation.Image(
            painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        )
        androidx.compose.foundation.Image(
            painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.35f),
        )
    }
}

@Composable
fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(Modifier.size(110.dp))
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(color = Clay.Green)
        }
    }
}

@Composable
fun ErrorScreen(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ClayCard(color = Clay.CoralSoft, modifier = Modifier.fillMaxWidth()) {
            IconText(AppIcons.Sad, "出了點問題", MaterialTheme.typography.headlineSmall, Clay.CoralInk)
            Spacer(Modifier.height(12.dp))
            Text(message, style = MaterialTheme.typography.bodyLarge, color = Clay.Ink)
        }
        Spacer(Modifier.height(28.dp))
        ClayButton("再試一次", onClick = onRetry, icon = AppIcons.Refresh, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun WelcomeScreen(onElder: () -> Unit, onFamily: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        AppLogo(Modifier.size(132.dp))
        Spacer(Modifier.height(8.dp))
        Text("早安康", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = Clay.GreenInk)
        Text("Morning Care", style = MaterialTheme.typography.titleMedium, color = Clay.SunInk)
        Spacer(Modifier.height(8.dp))
        Text("每天的平安，從一聲早安開始", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
        Spacer(Modifier.height(36.dp))
        Text("這支手機是誰在用呢？", style = MaterialTheme.typography.titleLarge, color = Clay.Ink)
        Spacer(Modifier.height(20.dp))
        RoleCard(AppIcons.Elder, Clay.CoralInk, "我是長輩", "這支手機會提醒我吃藥", Clay.Peach, onElder)
        Spacer(Modifier.height(24.dp))
        RoleCard(AppIcons.Family, Clay.SkyInk, "我是家人", "幫長輩設定藥品、關心狀況", Clay.Sky, onFamily)
    }
}

@Composable
private fun RoleCard(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, title: String, subtitle: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    ClayCard(color = color, onClick = onClick, modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ClayIcon(icon, tint, Clay.Surface, size = 72.dp)
            Spacer(Modifier.width(18.dp))
            Column {
                Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
            }
        }
    }
}

/** 長輩端：顯示大大的配對號碼，等家人輸入（長輩不用打字） */
@Composable
fun ElderPairingScreen(elderId: String, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val speaker = rememberSpeaker()
    var code by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val members by remember(elderId) { Repo.membersFlow(elderId) }.collectAsStateWithLifecycle(emptyList<Member>())

    fun newCode() = scope.launch {
        code = null
        error = null
        try {
            code = Repo.createPairingCode(elderId)
        } catch (e: Exception) {
            error = "無法產生號碼，請確認網路"
        }
    }
    LaunchedEffect(elderId) { newCode() }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (members.isNotEmpty()) {
            Spacer(Modifier.height(40.dp))
            Text("🎉", style = MaterialTheme.typography.displayLarge)
            Text(
                "已經和 ${members.joinToString("、") { it.name.ifBlank { "家人" } }} 連結好了！",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                color = Clay.GreenInk, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text("家人可以幫您設定藥品，時間到了手機會提醒您", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            ClayButton("開始使用", onClick = onDone, icon = AppIcons.Next, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(40.dp))
            Text("還有其他家人要加入？請他輸入下面的號碼", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
        } else {
            Spacer(Modifier.height(16.dp))
            Text("請家人在他的手機上\n輸入這組號碼", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Clay.Ink, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
        }

        when {
            code != null -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    code!!.forEach { d ->
                        Box(
                            Modifier.size(width = 48.dp, height = 68.dp).clay(Clay.Butter, cornerRadius = 16.dp, elevation = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(d.toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Clay.Ink)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClayRoundButton(AppIcons.Speaker, "唸出號碼", onClick = {
                        speaker.speak("配對號碼是，" + code!!.toList().joinToString("，"))
                    })
                    Spacer(Modifier.width(16.dp))
                    Text("聽號碼", style = MaterialTheme.typography.titleMedium, color = Clay.InkSoft)
                }
                if (members.isEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Clay.Green, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("等待家人連結中…", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft)
                    }
                }
            }
            error != null -> Text(error!!, style = MaterialTheme.typography.bodyLarge, color = Clay.CoralInk)
            else -> CircularProgressIndicator(color = Clay.Green)
        }

        Spacer(Modifier.height(28.dp))
        TextButton(onClick = { newCode() }) {
            Text("換一組號碼（號碼 30 分鐘內有效）", style = MaterialTheme.typography.bodyMedium, color = Clay.SkyInk)
        }
        if (members.isEmpty()) {
            TextButton(onClick = onDone) {
                Text("先跳過，等一下再連結", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
            }
        }
    }
}

/** 家人端：輸入長輩手機上的號碼 */
@Composable
fun FamilyPairingScreen(onJoined: (elderId: String, myName: String) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var myName by remember { mutableStateOf("") }
    var elderName by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp),
    ) {
        TextButton(onClick = onBack) { Text("← 返回", style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) }
        Text("連結長輩的手機", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Clay.Ink)
        Spacer(Modifier.height(8.dp))
        Text("先在長輩手機選「我是長輩」，畫面會出現 6 位數號碼。", style = MaterialTheme.typography.bodyMedium, color = Clay.InkSoft)
        Spacer(Modifier.height(24.dp))

        ClayCard(Modifier.fillMaxWidth()) {
            ClayField("配對號碼", code, { if (it.length <= 6 && it.all(Char::isDigit)) code = it }, KeyboardType.Number, placeholder = "6 位數字")
            Spacer(Modifier.height(12.dp))
            ClayField("您的稱呼", myName, { myName = it }, placeholder = "例如：小明")
            Spacer(Modifier.height(12.dp))
            ClayField("長輩的稱呼", elderName, { elderName = it }, placeholder = "例如：媽媽、阿公")
        }

        error?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, style = MaterialTheme.typography.bodyLarge, color = Clay.CoralInk)
        }
        Spacer(Modifier.height(28.dp))
        ClayButton(
            text = if (busy) "連結中…" else "連結",
            icon = AppIcons.Link,
            enabled = !busy && code.length == 6 && myName.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                busy = true
                error = null
                scope.launch {
                    try {
                        val elderId = Repo.joinWithCode(code, myName.trim(), elderName.trim())
                        onJoined(elderId, myName.trim())
                    } catch (e: PairingException) {
                        error = e.message
                    } catch (e: Exception) {
                        error = "連結失敗，請確認網路與號碼後再試一次"
                    } finally {
                        busy = false
                    }
                }
            },
        )
    }
}

@Composable
fun ClayField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        placeholder = placeholder?.let { { Text(it, style = MaterialTheme.typography.bodyLarge, color = Clay.InkSoft) } },
        textStyle = MaterialTheme.typography.titleMedium,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Clay.Green,
            unfocusedBorderColor = Clay.Disabled,
            focusedContainerColor = Clay.Cream,
            unfocusedContainerColor = Clay.Cream,
            focusedLabelColor = Clay.GreenInk,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}
