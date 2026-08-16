package com.idealhome.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.data.Category
import com.idealhome.app.data.DefaultData
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.add.AddKind
import com.idealhome.app.ui.components.APP_VERSION
import com.idealhome.app.ui.components.EventEditSheet
import com.idealhome.app.ui.components.EventRow
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.AmberBg
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Indigo
import com.idealhome.app.ui.theme.Pink
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.RedBg
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.ui.theme.TealBg
import com.idealhome.app.ui.theme.Violet
import com.idealhome.app.vm.AppViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    vm: AppViewModel,
    events: List<Event>,
    categories: List<Category>,
    onAdd: (AddKind) -> Unit,
    onDelete: (Event) -> Unit,
    onToggleDone: (Event) -> Unit,
    onStopTime: (Event) -> Unit,
    onUpdate: (Event) -> Unit,
    onSettings: () -> Unit
) {
    val dateStr = remember { SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date()) }
    val todayStr = remember { SimpleDateFormat("M/d", Locale.CHINA).format(Date()) }
    val scene by vm.scene.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Event?>(null) }
    var showScenePicker by remember { mutableStateOf(false) }

    // v4 三卡片数据
    val summary = remember(events) { vm.todaySummary() }
    val timeMin = summary.first
    val expense = summary.second
    val todoDone = summary.third.first
    val todoTotal = summary.third.second

    // 进行中计时额外累加
    val ongoing = remember(events) {
        events.firstOrNull { it.type == EventType.TIME_RECORD && it.endTime == null }
    }
    val ongoingExtraMin = if (ongoing?.startTime != null)
        ((System.currentTimeMillis() - ongoing.startTime!!) / 60000).toInt().coerceAtLeast(0) else 0
    val displayTimeMin = timeMin + ongoingExtraMin
    val timeHours = "%.1f".format(displayTimeMin / 60.0)

    // AI 摘要（从最近事件生成简单摘要）
    val aiSummary = remember(events, displayTimeMin, expense) {
        buildString {
            if (displayTimeMin > 0) {
                val topTask = events.filter { it.type == EventType.TIME_RECORD && it.endTime != null }
                    .maxByOrNull { ((it.endTime ?: 0L) - (it.startTime ?: 0L)) }?.title
                if (topTask != null) append("你今天已经写了${timeHours}小时${topTask}，")
            }
            if (expense > 0) append("产生了¥${"%.0f".format(expense)}支出。")
            if (isEmpty()) append("今天还没有记录，开始记一笔吧！")
        }
    }

    val todayBills = remember(events) { events.sortedByDescending { it.startTime ?: 0L } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶栏：TODAY + 今天·日期 + 设置
        Row(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("TODAY · $APP_VERSION", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("今天 · $todayStr", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surface)
                            .clickable { showScenePicker = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📍 $scene", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Blue)
                        Text(" ▼", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(dateStr, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp))
            }
            com.idealhome.app.ui.components.TopGear(onClick = onSettings)
        }
        Spacer(Modifier.height(12.dp))

        // 专注按钮（今天 · 专注时长之间）：点击开始，再次点击结束
        val ongoingTitle = ongoing?.title.orEmpty()
        val isFocusing = ongoing != null
        val focusBtnLabel = if (isFocusing) "结束专注 · $ongoingTitle" else "开始专注"
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).shadow(10.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isFocusing) androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(MaterialTheme.colorScheme.error, Pink)
                    ) else androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(Blue, Indigo)
                    )
                )
                .clickable {
                    if (isFocusing) vm.stopActiveTimer()
                    else vm.startTimer("专注")
                }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isFocusing) "■" else "▶", fontSize = 11.sp, color = Color.White)
                }
                Spacer(Modifier.width(10.dp))
                Text(focusBtnLabel, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 18.dp, end = 18.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ===== v4 三卡片行 =====
            item {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCard("专注时长", "${timeHours}h", "计时中", Blue, BlueBg, Modifier.weight(1f))
                    SummaryCard("今日支出", "¥${"%.0f".format(expense)}", "今日支出", Red, RedBg, Modifier.weight(1f))
                    SummaryCard("待办完成", "$todoDone/$todoTotal", "待办完成", Amber, AmberBg, Modifier.weight(1f))
                }
            }

            // ===== AI 摘要卡（紫色） =====
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Indigo.copy(alpha = 0.10f), Violet.copy(alpha = 0.12f))
                            )
                        ).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Indigo), contentAlignment = Alignment.Center) {
                        Text("✦", fontSize = 16.sp, color = Color.White)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(aiSummary, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp, modifier = Modifier.weight(1f))
                    Text("›", fontSize = 18.sp, color = Indigo.copy(alpha = 0.5f))
                }
            }

            // ===== 快捷操作三按钮 =====
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickBtnIcon("开始计时", LineIcons.Timer, Teal, TealBg) { onAdd(AddKind.TIMER) }
                    QuickBtnIcon("记一笔", LineIcons.Wallet, Red, RedBg) { onAdd(AddKind.EXPENSE) }
                    QuickBtnIcon("加待办", LineIcons.Check, Amber, BlueBg) { onAdd(AddKind.TASK) }
                }
            }

            // ===== 今日动态 =====
            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(3.dp, 14.dp).clip(RoundedCornerShape(2.dp)).background(Indigo))
                    Spacer(Modifier.width(6.dp))
                    Text("今日动态", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (todayBills.isEmpty()) {
                item {
                    Text("今天还没有记录", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp))
                }
            } else {
                items(todayBills, key = { it.id }) { e ->
                    EventRow(
                        e = e,
                        onDelete = { onDelete(e) },
                        onToggleDone = { editing = e }
                    )
                }
            }
        }
    }

    editing?.let { ev ->
        EventEditSheet(
            e = ev,
            onUpdate = onUpdate,
            onDelete = { onDelete(ev) },
            onDismiss = { editing = null }
        )
    }

    if (showScenePicker) {
        ModalBottomSheet(onDismissRequest = { showScenePicker = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("选择场景", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("按居住/工作地点区分账本", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                DefaultData.SCENES.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.setScene(s); showScenePicker = false }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s, fontSize = 14.sp, fontWeight = if (s == scene) FontWeight.Bold else FontWeight.Medium,
                            color = if (s == scene) Blue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f))
                        if (s == scene) Text("✓", color = Blue, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/** v4 首页摘要卡片 */
@Composable
private fun SummaryCard(title: String, value: String, sub: String, tint: Color, bg: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(bg).padding(vertical = 14.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = tint)
        Spacer(Modifier.height(4.dp))
        Text(title, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** v4 带图标快捷按钮 */
@Composable
private fun androidx.compose.foundation.layout.RowScope.QuickBtnIcon(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, bg: Color, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tint)
    }
}
