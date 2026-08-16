package com.idealhome.app.ui.calendar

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.components.EventEditSheet
import com.idealhome.app.ui.components.EventRow
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.components.Segmented
import com.idealhome.app.ui.components.TopGear
import com.idealhome.app.ui.theme.Blue
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/** 月历 + 点击日期高亮 + 当天事件列表（默认/记账/时间 分段过滤） */
@Composable
fun CalendarScreen(
    recent: List<Event>,
    onUpdate: (Event) -> Unit = {},
    onDelete: (Event) -> Unit = {},
    onSettings: () -> Unit
) {
    val ym = remember { YearMonth.now() }
    val today = remember { LocalDate.now() }
    var selected by remember { mutableStateOf(today) }
    var viewMode by remember { mutableStateOf(0) } // 0 默认 1 记账 2 时间
    var editing by remember { mutableStateOf<Event?>(null) }

    val eventDays = remember(recent) {
        recent.mapNotNull { e ->
            e.startTime?.let { ms ->
                Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
            }
        }.toSet()
    }

    // 选中日期的事件（按分段过滤）
    val dayEvents = remember(recent, selected, viewMode) {
        recent.filter { e ->
            e.startTime?.let { ms ->
                Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
            } == selected
        }.filter { e ->
            when (viewMode) {
                1 -> e.type == EventType.EXPENSE || e.type == EventType.INCOME || e.type == EventType.TRANSFER
                2 -> e.type == EventType.TIME_RECORD
                else -> true
            }
        }.sortedBy { it.startTime ?: 0L }
    }

    val firstOffset = ym.atDay(1).dayOfWeek.value - 1
    val daysInMonth = ym.lengthOfMonth()
    val cells = MutableList(firstOffset) { 0 } + (1..daysInMonth).toList()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 18.dp)) {
        // 顶栏：标题 + 齿轮
        Row(Modifier.fillMaxWidth().padding(end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("日历 · ${com.idealhome.app.ui.components.APP_VERSION}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, letterSpacing = 1.5.sp)
                Text("${ym.year} 年 ${ym.monthValue} 月", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            }
            TopGear(onClick = onSettings)
        }
        Spacer(Modifier.height(14.dp))
        Segmented(listOf("默认", "记账", "时间"), viewMode, onSelect = { viewMode = it })
        Spacer(Modifier.height(14.dp))

        // 星期头
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { d ->
                Text(
                    d, modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center, fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        // 网格
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    week.forEach { day ->
                        val isSel = day > 0 && day == selected.dayOfMonth
                        val isToday = day > 0 && day == today.dayOfMonth
                        val hasEvent = day > 0 && eventDays.contains(ym.atDay(day))
                        Box(
                            Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSel -> Blue
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = day > 0) { selected = ym.atDay(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (day > 0) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$day",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSel -> Color.White
                                            isToday -> Blue
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isToday || hasEvent) {
                                        Box(
                                            Modifier.padding(top = 2.dp).size(4.dp).clip(CircleShape)
                                                .background(if (isSel) Color.White else Blue)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        // 选中日期事件列表
        Text(
            "${selected.monthValue}月${selected.dayOfMonth}日 · ${if (dayEvents.isEmpty()) "无事件" else "${dayEvents.size} 条"}",
            fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (dayEvents.isEmpty()) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(20.dp), contentAlignment = Alignment.Center) {
                Text("无事件", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(dayEvents, key = { it.id }) { e ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface).clickable { editing = e }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            val timeStr = e.startTime?.let { SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(it)) } ?: ""
                            val sub = when (e.type) {
                                EventType.EXPENSE -> "支出 ¥${"%.2f".format(-(e.amount ?: 0.0))}"
                                EventType.INCOME -> "收入 ¥${"%.2f".format(e.amount ?: 0.0)}"
                                EventType.TRANSFER -> "转账 ¥${"%.2f".format(e.amount ?: 0.0)}"
                                EventType.TIME_RECORD -> com.idealhome.app.ui.components.formatRange(e)
                                else -> timeStr
                            }
                            Text(sub, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
    }
}
