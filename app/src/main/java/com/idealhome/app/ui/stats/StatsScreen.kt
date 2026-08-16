package com.idealhome.app.ui.stats

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.idealhome.app.data.Category
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.components.APP_VERSION
import com.idealhome.app.ui.components.TopGear
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.Indigo
import com.idealhome.app.ui.theme.Orange
import com.idealhome.app.ui.theme.Pink
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.ui.theme.colorOf
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private val donutColors = listOf(Blue, Orange, Green, Indigo, Pink, Teal, Amber, Red)

/**
 * v0.7.0 统计页（按截图4+5）：
 * 顶栏粒度(总-年-月-周) + 收支总览卡 + 汇总表(总计/年均/年份) + 底 Tab(总览&明细/分类)
 */
@Composable
fun StatsScreen(recent: List<Event>, categories: List<Category>, onSettings: () -> Unit, onBack: () -> Unit) {
    var periodIdx by remember { mutableStateOf(0) } // 0 总 1 年 2 月 3 周
    var year by remember { mutableStateOf(Year.now().value) }
    var bottomTab by remember { mutableStateOf(0) } // 0 总览&明细 1 分类
    var moneyTab by remember { mutableStateOf(0) } // 0 支出 1 收入

    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val (rangeStart, rangeEnd, rangeLabel) = when (periodIdx) {
        0 -> Triple(0L, Long.MAX_VALUE, "全部")
        1 -> Triple(
            Year.of(year).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            Year.of(year + 1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            "$year 年"
        )
        2 -> Triple(
            today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            today.plusMonths(1).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            "本月"
        )
        else -> Triple(
            today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli(),
            today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            "本周"
        )
    }
    val periodEvents = remember(recent, periodIdx, year) {
        recent.filter { (it.startTime ?: 0) in rangeStart until rangeEnd }
    }

    val expense = periodEvents.filter { it.type == EventType.EXPENSE }.sumOf { -(it.amount ?: 0.0) }
    val income = periodEvents.filter { it.type == EventType.INCOME }.sumOf { it.amount ?: 0.0 }
    val balance = income - expense
    val billCount = periodEvents.count { it.type == EventType.EXPENSE || it.type == EventType.INCOME }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶栏：返回 + 粒度 + 齿轮
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(com.idealhome.app.ui.components.LineIcons.Arrow, "返回", tint = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("统计 · $APP_VERSION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(rangeLabel, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            TopGear(onClick = onSettings)
        }
        Spacer(Modifier.height(4.dp))

        // 粒度切换 + 年份切换
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            GranularityPill(listOf("总", "年", "月", "周"), periodIdx) { i -> periodIdx = i }
            if (periodIdx == 1) {
                Spacer(Modifier.width(10.dp))
                Text("◀", fontSize = 14.sp, color = Blue, modifier = Modifier.clickable { year -= 1 })
                Text(" $year ", fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                Text("▶", fontSize = 14.sp, color = Blue, modifier = Modifier.clickable { year += 1 })
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 收支总览卡（截图4）
            item {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatCell("支出", "¥${"%,.2f".format(expense)}", Red, Modifier.weight(1f))
                        StatCell("收入", "¥${"%,.2f".format(income)}", Green, Modifier.weight(1f))
                        StatCell("结余", "¥${"%,.2f".format(balance)}", if (balance >= 0) Teal else Red, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("优惠/退款", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text("0.00", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text("总笔数", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text("$billCount", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (bottomTab == 0) {
                // 汇总表（总计/年均 + 年度行）
                item {
                    SummaryTable(periodEvents, zone, today, periodIdx, year)
                }
            } else {
                // 分类统计（截图5：环形图 + 列表）
                item {
                    CategoryDonut(
                        events = periodEvents, categories = categories,
                        moneyTab = moneyTab, onMoneyTab = { moneyTab = it }
                    )
                }
            }
        }

        // 底 Tab（总览&明细 / 分类）
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 40.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BottomTab("总览&明细", bottomTab == 0) { bottomTab = 0 }
            BottomTab("分类", bottomTab == 1) { bottomTab = 1 }
        }
    }
}

@Composable
private fun GranularityPill(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(3.dp)
    ) {
        options.forEachIndexed { i, o ->
            val active = i == selected
            Text(
                o,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (active) Blue else Color.Transparent)
                    .clickable { onSelect(i) }.padding(horizontal = 16.dp, vertical = 6.dp),
                textAlign = TextAlign.Center, fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = tint)
    }
}

@Composable
private fun SummaryTable(events: List<Event>, zone: ZoneId, today: LocalDate, periodIdx: Int, year: Int) {
    fun rows(): List<Triple<String, Double, Double>> {
        val yearStart = Year.of(year).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val nextYearStart = Year.of(year + 1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val ys = events.filter { (it.startTime ?: 0) in yearStart until nextYearStart }
        val exp = ys.filter { it.type == EventType.EXPENSE }.sumOf { -(it.amount ?: 0.0) }
        val inc = ys.filter { it.type == EventType.INCOME }.sumOf { it.amount ?: 0.0 }
        val avgExp = exp / 2.0
        val avgInc = inc / 2.0
        return listOf(
            Triple("总计", inc, exp),
            Triple("年均", avgInc, avgExp),
            Triple("$year 年", inc, exp),
            Triple("${year - 1} 年", 0.0, 0.0)
        )
    }
    val data = rows()

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(vertical = 6.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text("汇总", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("收入", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("支出", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("结余", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        }
        data.forEach { (label, inc, exp) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp)) {
                Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("¥${"%,.1f".format(inc)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("¥${"%,.1f".format(exp)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("¥${"%,.1f".format(inc - exp)}", fontSize = 12.sp, color = if (inc - exp >= 0) Teal else Red, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategoryDonut(
    events: List<Event>,
    categories: List<Category>,
    moneyTab: Int,
    onMoneyTab: (Int) -> Unit
) {
    val type = if (moneyTab == 0) EventType.EXPENSE else EventType.INCOME
    // 按分类聚合
    val grouped = remember(events, moneyTab) {
        events.filter { it.type == type }.groupBy { it.categoryId }
            .map { (cid, list) ->
                val c = categories.firstOrNull { it.id == cid }
                Triple(c?.name ?: "未分类", c, list.sumOf { if (moneyTab == 0) -(it.amount ?: 0.0) else (it.amount ?: 0.0) })
            }
            .sortedByDescending { it.third }
            .take(6)
    }
    val total = grouped.sumOf { it.third }
    val colors = remember(grouped) {
        grouped.mapIndexed { i, (_, _) -> donutColors[i % donutColors.size] }
    }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("分类统计", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text("一级分类", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        // 支出/收入 切换
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniPill("支出", moneyTab == 0) { onMoneyTab(0) }
            MiniPill("收入", moneyTab == 1) { onMoneyTab(1) }
            Spacer(Modifier.weight(1f))
            Text("环比", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(14.dp))

        if (grouped.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 30.dp), contentAlignment = Alignment.Center) {
                Text("暂无数据", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            // 环形图 + 中心合计
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        var start = -90f
                        val stroke = 16.dp.toPx()
                        grouped.forEachIndexed { i, (_, _, v) ->
                            val sweep = (v / total * 360).toFloat()
                            drawArc(
                                color = colors[i],
                                startAngle = start, sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(stroke / 2, stroke / 2),
                                size = Size(size.width - stroke, size.height - stroke),
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("合计", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("¥${"%,.1f".format(total)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.width(14.dp))
                // 图例
                Column(Modifier.weight(1f)) {
                    grouped.take(4).forEachIndexed { i, (name, _, v) ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(colors[i]))
                            Spacer(Modifier.width(6.dp))
                            Text(name, fontSize = 11.5.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            Text("${(v / total * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            // 分类列表
            grouped.forEachIndexed { i, (name, _, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(colors[i]))
                    Spacer(Modifier.width(8.dp))
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${(v / total * 100).toInt()}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text("¥${"%,.2f".format(v)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (moneyTab == 0) Red else Green)
                }
            }
        }
    }
}

@Composable
private fun MiniPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background(if (selected) Blue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 5.dp),
        fontSize = 12.sp, fontWeight = FontWeight.Bold,
        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.BottomTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
            .background(if (selected) BlueBg else Color.Transparent)
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold,
            color = if (selected) Blue else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
