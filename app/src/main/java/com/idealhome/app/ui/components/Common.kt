package com.idealhome.app.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.AmberBg
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.GreenBg
import com.idealhome.app.ui.theme.Indigo
import com.idealhome.app.ui.theme.IndigoBg
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.RedBg
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.ui.theme.TealBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 全局版本号：每个页面标题都带上 */
const val APP_VERSION = "v0.8.7"

/** 事件类型 → 语义色（对齐 v4） */
fun typeColor(type: EventType): Color = when (type) {
    EventType.TIME_RECORD -> Teal
    EventType.TASK -> Amber
    EventType.GOAL -> Indigo
    EventType.EXPENSE -> Red
    EventType.INCOME -> Green
    EventType.TRANSFER -> Blue
    EventType.ASSET -> Indigo
    EventType.NOTE -> Blue
}

fun typeBg(type: EventType): Color = when (type) {
    EventType.TIME_RECORD -> TealBg
    EventType.TASK -> AmberBg
    EventType.GOAL -> IndigoBg
    EventType.EXPENSE -> RedBg
    EventType.INCOME -> GreenBg
    EventType.TRANSFER -> BlueBg
    EventType.ASSET -> IndigoBg
    EventType.NOTE -> BlueBg
}

fun typeIcon(type: EventType): ImageVector = when (type) {
    EventType.TIME_RECORD -> LineIcons.Timer
    EventType.TASK -> LineIcons.Check
    EventType.GOAL -> LineIcons.Star
    EventType.EXPENSE -> LineIcons.Wallet
    EventType.INCOME -> LineIcons.Wallet
    EventType.TRANSFER -> LineIcons.Wallet
    EventType.ASSET -> LineIcons.List
    EventType.NOTE -> LineIcons.Edit
}

/** 悬浮胶囊底部导航（5 项，中间 AI FAB 上凸） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SuspendedBottomBar(
    selected: Int,
    onSelect: (Int) -> Unit,
    fabClick: () -> Unit = {},
    fabLongClick: (() -> Unit)? = null,
    customFab: @Composable (() -> Unit)? = null
) {
    val tabs = listOf(
        Triple(LineIcons.Today, "今天", 0),
        Triple(LineIcons.Calendar, "日历", 1),
        null,
        Triple(LineIcons.Timer, "记时间", 3),
        Triple(LineIcons.Menu, "菜单", 4)
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    if (tab == null) {
                        Box(Modifier.weight(1f))
                    } else {
                        val active = selected == tab.third
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                .clickable { onSelect(tab.third) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                tab.first, contentDescription = tab.second,
                                modifier = Modifier.size(22.dp),
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                tab.second, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        // FAB 区域：customFab 非空时由调用方绘制（用于按住说话等自定义手势）
        if (customFab != null) {
            Box(Modifier.offset(y = (-30).dp), contentAlignment = Alignment.Center) { customFab() }
        } else {
            Box(Modifier.offset(y = (-30).dp), contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier
                        .size(58.dp)
                        .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
                        .combinedClickable(onClick = fabClick, onLongClick = fabLongClick),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 14.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(LineIcons.Star, "AI 助手", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}

/** 分段控件（实心品牌色胶囊） */
@Composable
fun Segmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, o ->
            val active = i == selectedIndex
            Text(
                o,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center,
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 区标题（左侧小色条） */
@Composable
fun SectionTitle(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
private val dayFmt = SimpleDateFormat("M月d日 E", Locale.getDefault())

fun formatTime(t: Long?): String = t?.let { timeFmt.format(Date(it)) } ?: ""

fun formatDay(t: Long?): String = t?.let { dayFmt.format(Date(it)) } ?: ""

/**
 * 时间记录时间段格式：统一三处展示（圆环/日历/首页动态）用同一时间段文案。
 * - 已结束：05:00-06:00
 * - 进行中：05:00- 进行中
 * - 跨天： 23:00-01:00（次日）
 */
fun formatRange(e: Event): String {
    val s = e.startTime ?: return ""
    val eTime = e.endTime
    val startStr = timeFmt.format(Date(s))
    if (eTime == null) return "$startStr- 进行中"
    val endStr = timeFmt.format(Date(eTime))
    val startDay = java.time.LocalDate.ofInstant(java.time.Instant.ofEpochMilli(s), java.time.ZoneId.systemDefault())
    val endDay = java.time.LocalDate.ofInstant(java.time.Instant.ofEpochMilli(eTime), java.time.ZoneId.systemDefault())
    return if (endDay.isAfter(startDay)) "$startStr-$endStr（次日）" else "$startStr-$endStr"
}

/** 时间线事件行：左侧色条 + 图标 + 标题 + 时间/金额 */
@Composable
fun EventRow(
    e: Event,
    onDelete: () -> Unit,
    onToggleDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = typeColor(e.type)
    Row(
        modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onToggleDone?.invoke() }
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(width = 4.dp, height = 34.dp).clip(RoundedCornerShape(2.dp)).background(c))
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(typeBg(e.type)),
            contentAlignment = Alignment.Center
        ) {
            Icon(typeIcon(e.type), null, tint = c, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                e.title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (e.status == "done") MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
            )
            val sub = when (e.type) {
                EventType.EXPENSE -> e.amount?.let { "支出 ¥${"%.2f".format(-it)}" } ?: ""
                EventType.INCOME -> e.amount?.let { "收入 ¥${"%.2f".format(it)}" } ?: ""
                EventType.TRANSFER -> e.amount?.let { "转账 ¥${"%.2f".format(it)}" } ?: ""
                EventType.TASK -> "截止 ${formatDay(e.endTime) ?: "今天"}"
                EventType.TIME_RECORD -> {
                    val s = e.startTime ?: 0L
                    if (e.endTime == null) "进行中 · 点击停止"
                    else formatRange(e)
                }
                else -> formatDay(e.startTime)
            }
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onToggleDone != null && e.type == EventType.TASK) {
            Box(
                Modifier.size(26.dp).clip(CircleShape)
                    .background(if (e.status == "done") Green else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (e.status == "done") Icon(LineIcons.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
            }
        }
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
    }
}

/** 概览小卡 */
@Composable
fun SummaryCard(title: String, value: String, tint: Color, bg: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .padding(14.dp)
    ) {
        Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tint.copy(alpha = 0.85f))
        Spacer(Modifier.height(6.dp))
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = tint)
    }
}

/** 右上角齿轮按钮 */
@Composable
fun TopGear(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(LineIcons.Gear, "设置", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
    }
}

/** 语音状态条（底部悬浮底栏上方） */
@Composable
fun BoxScope.VoiceStatusBar(
    state: com.idealhome.app.vm.AppViewModel.VoiceState,
    onStop: () -> Unit,
    onDismissResult: () -> Unit
) {
    val visible = state is com.idealhome.app.vm.AppViewModel.VoiceState.Listening
        || state is com.idealhome.app.vm.AppViewModel.VoiceState.Partial
        || state is com.idealhome.app.vm.AppViewModel.VoiceState.Result
        || state is com.idealhome.app.vm.AppViewModel.VoiceState.Error
    if (!visible) return

    // 已识别 / 识别失败：1.5 秒后自动消失，无需手动点叉号
    if (state is com.idealhome.app.vm.AppViewModel.VoiceState.Result ||
        state is com.idealhome.app.vm.AppViewModel.VoiceState.Error) {
        androidx.compose.runtime.LaunchedEffect(state) {
            kotlinx.coroutines.delay(1500)
            onDismissResult()
        }
    }

    val text = when (state) {
        is com.idealhome.app.vm.AppViewModel.VoiceState.Partial -> "识别中：${state.text}"
        is com.idealhome.app.vm.AppViewModel.VoiceState.Result -> "已识别：${state.text}"
        is com.idealhome.app.vm.AppViewModel.VoiceState.Error -> "识别失败：${state.msg}"
        else -> "聆听中…"
    }
    val bg = when (state) {
        is com.idealhome.app.vm.AppViewModel.VoiceState.Error -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(22.dp))
                .background(bg).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(LineIcons.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            IconButton(onClick = {
                if (state is com.idealhome.app.vm.AppViewModel.VoiceState.Error) onDismissResult() else onStop()
            }) { Icon(LineIcons.Close, "关闭", tint = Color.White, modifier = Modifier.size(16.dp)) }
        }
    }
}

/** 事件编辑面板：点击时间线事件弹出，可改标题/金额、完成待办、停止计时、删除 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditSheet(
    e: Event,
    onUpdate: (Event) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(e.title) }
    var amountText by remember {
        mutableStateOf(
            when (e.type) {
                EventType.EXPENSE -> "%.2f".format(-(e.amount ?: 0.0))
                EventType.INCOME, EventType.TRANSFER -> "%.2f".format(e.amount ?: 0.0)
                else -> ""
            }
        )
    }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val isMoney = e.type == EventType.EXPENSE || e.type == EventType.INCOME || e.type == EventType.TRANSFER
    val typeLabel = when (e.type) {
        EventType.EXPENSE -> "支出"
        EventType.INCOME -> "收入"
        EventType.TRANSFER -> "转账"
        EventType.TASK -> "待办"
        EventType.TIME_RECORD -> "计时"
        EventType.GOAL -> "目标"
        EventType.ASSET -> "记物"
        else -> "备忘"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 34.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("编辑$typeLabel", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(LineIcons.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(12.dp))
            Text("标题", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                decorationBox = { inner ->
                    if (title.isEmpty()) Text("标题", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    inner()
                }
            )
            if (isMoney) {
                Spacer(Modifier.height(12.dp))
                Text("金额", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("¥", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                        color = if (e.type == EventType.EXPENSE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    BasicTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        decorationBox = { inner ->
                            if (amountText.isEmpty()) Text("输入金额", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            inner()
                        }
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // 类型特定操作
                when (e.type) {
                    EventType.TASK -> OutlinedAction(if (e.status == "done") "标记未完成" else "标记完成", Green) {
                        onUpdate(e.copy(status = if (e.status == "done") "active" else "done", updatedAt = System.currentTimeMillis()))
                        onDismiss()
                    }
                    EventType.TIME_RECORD -> if (e.endTime == null) OutlinedAction("停止计时", Teal) {
                        onUpdate(e.copy(endTime = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
                        onDismiss()
                    }
                    else -> Unit
                }
                OutlinedAction("删除", MaterialTheme.colorScheme.error) {
                    onDelete(); onDismiss()
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val updated = when (e.type) {
                        EventType.EXPENSE -> e.copy(title = title.trim().ifEmpty { e.title }, amount = -amount, updatedAt = System.currentTimeMillis())
                        EventType.INCOME -> e.copy(title = title.trim().ifEmpty { e.title }, amount = amount, updatedAt = System.currentTimeMillis())
                        EventType.TRANSFER -> e.copy(title = title.trim().ifEmpty { e.title }, amount = amount, updatedAt = System.currentTimeMillis())
                        else -> e.copy(title = title.trim().ifEmpty { e.title }, updatedAt = System.currentTimeMillis())
                    }
                    onUpdate(updated)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("保存修改", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.OutlinedAction(label: String, tint: Color, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        textAlign = TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tint
    )
}
