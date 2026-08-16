package com.idealhome.app.ui.ai

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.ai.AiAction
import com.idealhome.app.ai.CloudAi
import com.idealhome.app.ai.IntentRouter
import com.idealhome.app.data.AiCloudConfig
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.add.AddKind
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.pages.SubPage
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.vm.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * AI 助手面板：三个模块之上的「统一自然语言操作层」入口。
 * - 说一句话即可记账/记时间/加待办/记物/习惯/目标/倒数/预算
 * - 问一句即可读取时间记录+日程 / 记账数据，并返回自然语言回答
 * - 说"打开XX"即可跳转到对应页面或录入表单
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onNavigate: (SubPage) -> Unit = {},
    onAdd: (AddKind) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // 问答展示：最后一条用户问 + AI 答
    var question by remember { mutableStateOf<String?>(null) }
    var answer by remember { mutableStateOf<String?>(null) }

    val xfOn by vm.prefs.xfOn.collectAsStateWithLifecycle(initialValue = true)
    val aiMode by vm.prefs.aiMode.collectAsStateWithLifecycle(initialValue = "local")
    val cloudCfg by vm.prefs.cloudConfig.collectAsStateWithLifecycle(initialValue = AiCloudConfig())
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val listening = voiceState is AppViewModel.VoiceState.Listening

    LaunchedEffect(voiceState) {
        val s = voiceState
        if (s is AppViewModel.VoiceState.Partial) text = s.text
        if (s is AppViewModel.VoiceState.Result) text = s.text
    }

    val voicePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startVoice()
        else Toast.makeText(ctx, "需要麦克风权限才能语音输入", Toast.LENGTH_SHORT).show()
    }

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    fun toggleMic() {
        if (listening) { vm.stopVoice(); return }
        if (!xfOn) { toast("讯飞听写已关闭（顶栏齿轮→AI 设置打开）"); return }
        voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    /** 执行一个 AiAction（写操作/跳转/查询统一处理） */
    fun handle(action: AiAction) {
        when (action) {
            is AiAction.Insert -> {
                val ev = if (action.categoryName != null) {
                    val id = vm.categoryIdByName(action.categoryName)
                    action.event.copy(categoryId = id)
                } else action.event
                vm.addAiEvent(ev)   // 内部处理"新计时先停旧计时"的互斥
                val cat = action.categoryName?.let { "（${it}）" } ?: ""
                toast("已记录：${ev.title}$cat")
            }
            is AiAction.AddHabit -> { vm.addHabit(action.title); toast("已添加习惯：${action.title}") }
            is AiAction.AddGoal -> {
                vm.addEvent(Event(type = EventType.GOAL, title = action.title, startTime = System.currentTimeMillis()))
                toast("已添加目标：${action.title}")
            }
            is AiAction.AddCountdown -> { vm.addCountdown(action.title, action.targetDate, false); toast("已添加倒数日：${action.title}") }
            is AiAction.AddAsset -> {
                vm.addAsset(
                    com.idealhome.app.data.Asset(
                        title = action.title, price = action.price,
                        purchaseDate = System.currentTimeMillis(), pricingMode = "DAILY"
                    )
                )
                toast("已登记物品：${action.title}" + if (action.price > 0) " ¥${action.price.toInt()}" else "")
            }
            is AiAction.SetBudget -> {
                scope.launch { vm.prefs.setBudget(action.amount) }
                toast("本月预算已设为 ¥${action.amount.toInt()}")
            }
            is AiAction.Ask -> toast(action.question)
            is AiAction.Reply -> toast(action.text)
            is AiAction.Navigate -> {
                when (action.target) {
                    "stats" -> onNavigate(SubPage.STATS)
                    "time_tracking" -> onNavigate(SubPage.TIME_TRACKING)
                    "assets" -> onNavigate(SubPage.ASSETS_HOME)
                    "habits" -> onNavigate(SubPage.HABITS)
                    "goals" -> onNavigate(SubPage.GOALS)
                    "countdowns" -> onNavigate(SubPage.COUNTDOWNS)
                    "memo" -> onNavigate(SubPage.MEMO)
                    "settings" -> onNavigate(SubPage.SETTINGS)
                    "add_expense" -> onAdd(AddKind.EXPENSE)
                    "add_task" -> onAdd(AddKind.TASK)
                    "add_timer" -> onAdd(AddKind.TIMER)
                    else -> toast("暂不支持打开该页面")
                }
                onDismiss()
                return
            }
            is AiAction.QueryTime -> {
                question = "这${action.period}时间都花哪儿了？"
                busy = true
                scope.launch {
                    val ans = vm.analyzeTime(action.period)
                    answer = ans
                    busy = false
                }
                return
            }
            is AiAction.QueryExpense -> {
                question = "这${action.period}钱花哪儿了？"
                busy = true
                scope.launch {
                    val ans = vm.analyzeExpense(action.period)
                    answer = ans
                    busy = false
                }
                return
            }
        }
        onDismiss()
    }

    fun send() {
        val t = text.trim()
        if (t.isEmpty() || busy) return
        busy = true
        scope.launch {
            if (aiMode == "cloud" && cloudCfg.apiKey.isNotBlank()) {
                try {
                    val raw = CloudAi.chat(cloudCfg, t)
                    val action = CloudAi.parseToAction(raw, System.currentTimeMillis())
                    if (action != null) { handle(action); return@launch }
                    // query 意图 → 回退本地
                } catch (_: Exception) { /* 云端失败降级本地 */ }
            }
            handle(IntentRouter.route(t))
        }
    }

    // 语音识别完成 → 自动发送
    var autoSent by remember { mutableStateOf(false) }
    LaunchedEffect(voiceState) {
        val s = voiceState
        if (s is AppViewModel.VoiceState.Result && s.text.isNotBlank() && !autoSent) {
            autoSent = true
            text = s.text
            delay(500)
            send()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 34.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(LineIcons.Star, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                Spacer(Modifier.width(10.dp))
                Text("AI 助手 · 统一操作层", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (aiMode == "cloud") "云端" else "本地",
                    modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(LineIcons.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))

            // 问答展示区
            if (question != null) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp)
                ) {
                    Text("我：$question", fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    if (busy) {
                        Text("AI 正在读取数据…", fontSize = 13.5.sp, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text("AI：${answer ?: ""}", fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // 云端/本地分析中提示（防止等待时界面"看似卡死"）
            if (busy && question == null) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("AI 正在分析…", fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    decorationBox = { inner ->
                        if (text.isEmpty()) Text(
                            if (listening) "聆听中…" else "说点什么，或点麦克风语音输入…",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        inner()
                    }
                )
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (listening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        .clickable { toggleMic() },
                    contentAlignment = Alignment.Center
                ) { Icon(LineIcons.Mic, "语音", tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
            Spacer(Modifier.height(12.dp))

            // 示例 chips
            val chips = listOf(
                "明天下午三点提醒我给孩子买奶粉" to "明天下午三点提醒我给孩子买奶粉",
                "刚才买咖啡18块" to "刚才买咖啡18块",
                "今天下午两点开始写小说" to "今天下午两点开始写小说",
                "这个月钱花哪儿了" to "这个月为什么花这么多钱"
            )
            LazyColumn(
                Modifier.fillMaxWidth().height(96.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                items(chips) { (label, fill) ->
                    Text(
                        label,
                        modifier = Modifier
                            .fillMaxWidth().clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                            .clickable { text = fill }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { send() },
                enabled = text.isNotBlank() && !busy,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text(if (busy) "处理中…" else "发送", fontWeight = FontWeight.Bold) }
        }
    }
}
