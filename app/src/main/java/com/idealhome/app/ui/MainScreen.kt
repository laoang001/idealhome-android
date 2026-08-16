package com.idealhome.app.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.idealhome.app.ui.add.AddKind
import com.idealhome.app.ui.add.AddSheets
import com.idealhome.app.ui.ai.AiSheet
import com.idealhome.app.ui.calendar.CalendarScreen
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.components.SuspendedBottomBar
import com.idealhome.app.ui.components.VoiceStatusBar
import com.idealhome.app.ui.menu.MenuScreen
import com.idealhome.app.ui.pages.SubPage
import com.idealhome.app.ui.pages.SubPageContent
import com.idealhome.app.ui.stats.StatsScreen
import com.idealhome.app.ui.today.TodayScreen
import com.idealhome.app.vm.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MainScreen() {
    val vm: AppViewModel = viewModel()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(0) }
    var lastMainTab by rememberSaveable { mutableStateOf(0) } // 仅 0(首页) / 1(日历) 为主页签
    var aiOpen by rememberSaveable { mutableStateOf(false) }
    var addKind by remember { mutableStateOf<AddKind?>(null) }
    var subPage by remember { mutableStateOf<SubPage?>(null) }
    var currentAssetId by remember { mutableStateOf<Long?>(null) }

    val todayEvents by vm.todayEvents.collectAsStateWithLifecycle()
    val recent by vm.recentEvents.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val dark by vm.prefs.darkTheme.collectAsStateWithLifecycle(initialValue = false)
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val xfOn by vm.prefs.xfOn.collectAsStateWithLifecycle(initialValue = true)

    fun toast(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_SHORT).show()

    LaunchedEffect(Unit) { vm.refreshToday() }

    // 自动云同步：进前台拉取合并，退后台推送全量（仅在开启自动同步且有配置时）
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.triggerPull()
                Lifecycle.Event.ON_STOP -> vm.triggerPush()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val voicePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.startVoice()
        else toast("需要麦克风权限才能语音输入")
    }

    fun startVoiceFlow() {
        if (!xfOn) { toast("讯飞听写已关闭（顶栏齿轮→AI 设置打开）"); return }
        voicePermLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    // ========== 微信式按住说话：FAB 上的 press + 上滑取消 ==========
    // 按住说话模式下：松开发送；上滑（dy < -80dp）松手视为取消。
    // 语音识别完成后，AI 自动分析并写入对应模块（与 AiSheet 面板里麦克风走同一规则）。
    var holdTalking by remember { mutableStateOf(false) }
    var cancelHold by remember { mutableStateOf(false) }
    // 语音结果去重：一次按住说话只处理一次（Result 异步晚到，不能依赖 holdTalking）
    var lastHandledVoiceText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(voiceState) {
        if (aiOpen) return@LaunchedEffect   // AiSheet 打开时由它自己的 autoSent 处理
        val s = voiceState
        if (s is AppViewModel.VoiceState.Result) {
            val text = s.text
            if (text.isNotBlank() && text != lastHandledVoiceText) {
                lastHandledVoiceText = text
                if (!cancelHold) {
                    // 正常动作：本地 AI 分析并写入对应模块
                    val action = com.idealhome.app.ai.IntentRouter.route(text)
                    toast(when (action) {
                        is com.idealhome.app.ai.AiAction.Insert -> "已记录（语音）：${action.event.title}"
                        is com.idealhome.app.ai.AiAction.AddHabit -> "已添加习惯：${action.title}"
                        is com.idealhome.app.ai.AiAction.AddGoal -> "已添加目标：${action.title}"
                        is com.idealhome.app.ai.AiAction.AddCountdown -> "已添加倒数日：${action.title}"
                        is com.idealhome.app.ai.AiAction.AddAsset -> "已登记物品：${action.title}"
                        is com.idealhome.app.ai.AiAction.SetBudget -> "预算已设为 ¥${action.amount.toInt()}"
                        is com.idealhome.app.ai.AiAction.Ask -> action.question
                        is com.idealhome.app.ai.AiAction.Reply -> action.text
                        is com.idealhome.app.ai.AiAction.Navigate -> "已打开：${action.target}"
                        is com.idealhome.app.ai.AiAction.QueryTime -> "正在分析…"
                        is com.idealhome.app.ai.AiAction.QueryExpense -> "正在分析…"
                    })
                    vm.applyAiAction(action)
                } else {
                    toast("已取消")
                }
                cancelHold = false
            }
        }
        // Listening/Partial 结束时没有 Result（如 Error/超时）→ 退出按住态
        if (s is AppViewModel.VoiceState.Error) {
            cancelHold = false
        }
    }

    // 全局返回：依次关闭 sheet / drawer / subPage / 录入 / AI
    BackHandler {
        when {
            addKind != null -> addKind = null
            voiceState is AppViewModel.VoiceState.Listening -> vm.stopVoice()
            aiOpen -> aiOpen = false
            subPage != null -> { subPage = null }
            else -> { /* 让系统退出 */ }
        }
    }

    Box(Modifier.fillMaxSize().systemBarsPadding()) {
        if (subPage != null) {
            SubPageContent(
                page = subPage!!,
                vm = vm,
                onBack = { subPage = null; currentAssetId = null },
                onNav = { p, id -> subPage = p; currentAssetId = id ?: currentAssetId },
                assetId = currentAssetId
            )
        } else {
            // 主页面 + 顶栏齿轮
            when (tab) {
                0 -> TodayScreen(
                    vm = vm,
                    events = todayEvents, categories = categories,
                    onAdd = { addKind = it },
                    onDelete = { vm.deleteEvent(it) },
                    onToggleDone = { vm.toggleDone(it) },
                    onStopTime = { vm.stopTime(it) },
                    onUpdate = { vm.updateEvent(it) },
                    onSettings = { subPage = SubPage.SETTINGS }
                )
                1 -> CalendarScreen(
                    recent = recent,
                    onUpdate = { vm.updateEvent(it) },
                    onDelete = { vm.deleteEvent(it) },
                    onSettings = { subPage = SubPage.SETTINGS }
                )
                4 -> MenuScreen(
                    onSettings = { subPage = SubPage.SETTINGS },
                    onNavigate = { p, _ -> subPage = p },
                    onAdd = { addKind = it }
                )
                else -> { /* 中央 FAB 位置（tab=2）不承载页面 */ }
            }
            // tab=3 记时间作为主页面（与今天/日历同级，底部栏保留）
            if (tab == 3) {
                com.idealhome.app.ui.pages.TimeTrackingScreen(
                    vm = vm,
                    onShowStats = { subPage = SubPage.STATS }
                )
            }

            // 悬浮胶囊底栏（4 tab + 中央 AI FAB · 微信式按住说话）
            Box(Modifier.align(Alignment.BottomCenter)) {
                SuspendedBottomBar(
                    selected = tab,
                    onSelect = { i ->
                        when (i) {
                            0, 1 -> { tab = i; lastMainTab = i; subPage = null }
                            3 -> { tab = 3; lastMainTab = 3; subPage = null }  // 记时间 = 主 Tab
                            4 -> { tab = 4; subPage = null }                    // 菜单 = 全部功能主 Tab
                        }
                    },
                    customFab = {
                        // 微信式按住说话 FAB
                        val holding = holdTalking
                        Box(
                            Modifier
                                .size(58.dp)
                                .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (holding) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val threshold = 90.dp.toPx()
                                        var cancelled = false
                                        var started = false
                                        // 按下即启动 280ms 计时：到点进入按住说话（不依赖触摸事件流，
                                        // 否则手指不动时永远触发不了）
                                        val trigger = scope.launch {
                                            delay(280)
                                            if (!cancelled) {
                                                started = true
                                                holdTalking = true
                                                cancelHold = false
                                                lastHandledVoiceText = null
                                                startVoiceFlow()
                                            }
                                        }
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Main)
                                            val change: PointerInputChange = event.changes.firstOrNull { it.id == down.id } ?: break
                                            val dy = change.position.y - down.position.y
                                            if (dy < -threshold) cancelled = true
                                            if (change.changedToUp()) {
                                                trigger.cancel()
                                                if (started) {
                                                    cancelHold = cancelled
                                                    vm.stopVoice()
                                                }
                                                holdTalking = false
                                                if (!started && !cancelled) {
                                                    aiOpen = true
                                                }
                                                break
                                            }
                                        }
                                        // 手势异常结束（事件流中断）时兜底
                                        trigger.cancel()
                                        if (started) {
                                            cancelHold = cancelled
                                            vm.stopVoice()
                                        }
                                        holdTalking = false
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (holding) LineIcons.Mic else LineIcons.Star,
                                if (holding) "松开结束·上滑取消" else "AI 助手",
                                tint = Color.White, modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                )
            }

            // AI 文字面板（统一操作层：可跳转页面 / 打开录入）
            if (aiOpen) AiSheet(
                vm = vm,
                onDismiss = { aiOpen = false },
                onNavigate = { p ->
                    aiOpen = false
                    if (p == SubPage.TIME_TRACKING) {
                        tab = 3; subPage = null  // 记时间是主 Tab
                    } else subPage = p
                },
                onAdd = { k -> aiOpen = false; addKind = k }
            )

            // 录入表单
            AddSheets(
                kind = addKind,
                vm = vm,
                categories = categories,
                onDismiss = { addKind = null },
                onSave = { vm.addEvent(it) },
                onShowStats = { addKind = null; subPage = SubPage.STATS }
            )

            // 语音状态条
            VoiceStatusBar(
                state = voiceState,
                onStop = { vm.stopVoice() },
                onDismissResult = { vm.stopVoice() }
            )
        }
    }
}
