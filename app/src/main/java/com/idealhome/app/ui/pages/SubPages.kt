package com.idealhome.app.ui.pages

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.data.AssetCategory
import com.idealhome.app.data.Channel
import com.idealhome.app.data.Countdown
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.data.Habit
import com.idealhome.app.data.Location
import com.idealhome.app.ui.components.LineIcons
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
import com.idealhome.app.vm.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class SubPage {
    HABITS, COUNTDOWNS, GOALS, POMODORO, BUDGET, AI_SETTINGS, WEBDAV, SEARCH, SETTINGS, CATEGORIES, TIME_TRACKING, STATS,
    // 记物模块 v3：拆成 8 个独立页
    ASSETS_HOME, ASSET_DETAIL, ASSET_EDIT, ASSET_QUICK_ADD, ASSET_NEW,
    PROFILE, CATEGORY_MANAGE, CHANNEL_MANAGE, LOCATION_MANAGE,
    MEMO,
    // 模块设置页（v0.8.3 设置内三级入口）
    ACCOUNTING_SETTINGS, TIME_SETTINGS, ASSET_SETTINGS
}

/** 二级页面通用外壳：返回 + 标题 + 内容 */
@Composable
internal fun SubShell(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(LineIcons.Close, "返回", tint = MaterialTheme.colorScheme.onSurface)
            }
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text(com.idealhome.app.ui.components.APP_VERSION, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        content()
    }
}

/** 页面分发 */
@Composable
fun SubPageContent(
    page: SubPage,
    vm: AppViewModel,
    onBack: () -> Unit,
    onNav: (SubPage, Long?) -> Unit = { _, _ -> },
    assetId: Long? = null
) {
    when (page) {
        SubPage.HABITS -> HabitsScreen(vm, onBack)
        SubPage.COUNTDOWNS -> CountdownsScreen(vm, onBack)
        SubPage.ASSETS_HOME -> AssetsHomeScreen(
            vm = vm, onBack = onBack,
            onOpenDetail = { onNav(SubPage.ASSET_DETAIL, it.id) },
            onOpenQuickAdd = { onNav(SubPage.ASSET_QUICK_ADD, null) },
            onOpenMy = { onNav(SubPage.PROFILE, null) }
        )
        SubPage.ASSET_DETAIL -> AssetDetailScreen(
            vm = vm, assetId = assetId ?: 0L, onBack = onBack,
            onEdit = { onNav(SubPage.ASSET_EDIT, it.id) }
        )
        SubPage.ASSET_EDIT -> AssetEditScreen(
            vm = vm, assetId = assetId, onBack = onBack,
            onSaved = onBack
        )
        SubPage.ASSET_QUICK_ADD -> AssetQuickAddScreen(
            vm = vm, onBack = onBack,
            onSaved = onBack,
            onOpenDetailEdit = { onNav(SubPage.ASSET_NEW, null) }
        )
        SubPage.ASSET_NEW -> AssetEditScreen(
            vm = vm, assetId = null, onBack = onBack,
            onSaved = onBack
        )
        SubPage.PROFILE -> ProfileScreen(
            vm = vm, onBack = onBack,
            onCategoryManage = { onNav(SubPage.CATEGORY_MANAGE, null) },
            onChannelManage = { onNav(SubPage.CHANNEL_MANAGE, null) },
            onLocationManage = { onNav(SubPage.LOCATION_MANAGE, null) },
            onBackup = { onNav(SubPage.WEBDAV, null) },
            onImport = { onNav(SubPage.WEBDAV, null) }
        )
        SubPage.CATEGORY_MANAGE -> {
            val cats by vm.assetCategories.collectAsStateWithLifecycle(emptyList())
            ManageListScreen(
                title = "分类管理",
                items = cats.map { it.id to it.name },
                onAdd = { vm.addAssetCategory(it) },
                onDelete = { id -> cats.firstOrNull { it.id == id }?.let { vm.deleteAssetCategory(it) } },
                onBack = onBack
            )
        }
        SubPage.CHANNEL_MANAGE -> {
            val chs by vm.channels.collectAsStateWithLifecycle(emptyList())
            ManageListScreen(
                title = "渠道管理",
                items = chs.map { it.id to it.name },
                onAdd = { vm.addChannel(it) },
                onDelete = { id -> chs.firstOrNull { it.id == id }?.let { vm.deleteChannel(it) } },
                onBack = onBack
            )
        }
        SubPage.LOCATION_MANAGE -> {
            val locs by vm.locations.collectAsStateWithLifecycle(emptyList())
            ManageListScreen(
                title = "位置管理",
                items = locs.map { it.id to it.name },
                onAdd = { vm.addLocation(it) },
                onDelete = { id -> locs.firstOrNull { it.id == id }?.let { vm.deleteLocation(it) } },
                onBack = onBack
            )
        }
        SubPage.GOALS -> GoalsScreen(vm, onBack)
        SubPage.STATS -> {
            val recent by vm.recentEvents.collectAsStateWithLifecycle()
            val cats by vm.categories.collectAsStateWithLifecycle(emptyList())
            com.idealhome.app.ui.stats.StatsScreen(recent, cats, onSettings = { onNav(SubPage.SETTINGS, null) }, onBack = onBack)
        }
        SubPage.POMODORO -> PomodoroScreen(vm, onBack)
        SubPage.BUDGET -> BudgetScreen(vm, onBack)
        SubPage.AI_SETTINGS -> AiSettingsScreen(vm, onBack)
        SubPage.WEBDAV -> WebDavScreen(vm, onBack)
        SubPage.SEARCH -> SearchScreen(vm, onBack)
        SubPage.SETTINGS -> SettingsScreen(vm, onBack, { p -> onNav(p, null) })
        // 兼容旧 CATEGORIES 枚举（记账分类管理）走原实现
        SubPage.CATEGORIES -> CategoryManageScreen(vm, onBack)
        SubPage.TIME_TRACKING -> Unit // 记时间已升级为主 Tab（MainScreen 直接渲染），此处兜底不渲染
        SubPage.MEMO -> MemoScreen(vm, onBack)
        SubPage.ACCOUNTING_SETTINGS -> AccountingSettingsScreen(vm, onBack, { p -> onNav(p, null) })
        SubPage.TIME_SETTINGS -> TimeSettingsScreen(vm, onBack)
        SubPage.ASSET_SETTINGS -> AssetSettingsScreen(vm, onBack)
    }
}

/** 备忘录：NOTE 事件列表（可手动新增 / 删除，也可由 AI 一句话创建） */
@Composable
fun MemoScreen(vm: AppViewModel, onBack: () -> Unit) {
    val notes by vm.noteEvents.collectAsStateWithLifecycle(emptyList())
    var text by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<Event?>(null) }
    val fmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    SubShell(title = "备忘录", onBack = onBack) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            // 手动新增
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier
                        .weight(1f)
                        .background(AmberBg, RoundedCornerShape(12.dp)),
                    decorationBox = { inner ->
                        Box(Modifier.padding(12.dp)) {
                            if (text.isEmpty()) Text("写点什么…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else inner()
                        }
                    }
                )
                IconButton(onClick = {
                    val t = text.trim()
                    if (t.isNotEmpty()) {
                        vm.addEvent(
                            Event(
                                type = EventType.NOTE,
                                title = t,
                                startTime = System.currentTimeMillis(),
                                source = "manual"
                            )
                        )
                        text = ""
                    }
                }) {
                    Icon(LineIcons.Add, "添加", tint = Amber)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (notes.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "还没有备忘录。\n主页点中间的 AI，一句话即可创建，例如：\n「记一下：明天交水电费」",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(notes) { n ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    n.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                n.startTime?.let {
                                    Text(
                                        fmt.format(java.util.Date(it)),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { toDelete = n }) {
                                Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { ev ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("删除这条备忘？") },
            text = { Text(ev.title) },
            confirmButton = {
                TextButton(onClick = { vm.deleteEvent(ev); toDelete = null }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("取消") }
            }
        )
    }
}

// ==================== 模块设置页（v0.8.3） ====================

/** 记账设置：分类管理入口 + 预算设置 */
@Composable
fun AccountingSettingsScreen(vm: AppViewModel, onBack: () -> Unit, onNavigate: (SubPage) -> Unit) {
    SubShell("记账设置", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            SettingRow("分类管理", "编辑一级/二级分类", com.idealhome.app.ui.components.LineIcons.Wallet) {
                onNavigate(SubPage.CATEGORIES)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("月预算", "设置每月支出上限", com.idealhome.app.ui.components.LineIcons.Chart) {
                onNavigate(SubPage.BUDGET)
            }
            Spacer(Modifier.height(10.dp))
            Text("更多记账设置（默认分类、货币单位等）即将推出", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 记时间设置 */
@Composable
fun TimeSettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    SubShell("记时间设置", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("记时间模块设置（默认计时项目、提醒规则等）即将推出", fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text("当前功能：手动计时 / 自动停止 / 日/周统计查看", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 记物设置 */
@Composable
fun AssetSettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    SubShell("记物设置", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            Text("记物模块设置（资产分类、折旧方式等）即将推出", fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text("当前功能：资产登记 / 总价 / 日均持有成本", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun todayStr(): String = LocalDate.now().toString()

// ==================== 习惯打卡 ====================
@Composable
fun HabitsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val habits by vm.habits.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val today = todayStr()

    SubShell("习惯打卡", onBack) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        decorationBox = { inner ->
                            if (input.isEmpty()) Text("新习惯，如：每天读 30 分钟", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            inner()
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { if (input.isNotBlank()) { vm.addHabit(input.trim()); input = "" } },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) { Text("添加") }
                }
            }
            if (habits.isEmpty()) {
                item { Text("还没有习惯，添加一个开始打卡吧", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 30.dp)) }
            }
            items(habits, key = { it.id }) { h ->
                HabitRow(vm, h, today)
            }
        }
    }
}

@Composable
private fun HabitRow(vm: AppViewModel, h: Habit, today: String) {
    val ctx = LocalContext.current
    val dates by remember(h.id) { vm.logDates(h.id) }.collectAsState(initial = emptyList())
    val done = dates.contains(today)
    val streak = remember(dates) {
        var s = 0
        var d = LocalDate.now()
        while (dates.contains(d.toString())) { s++; d = d.minusDays(1) }
        s
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(h.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text("连续 $streak 天", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { vm.deleteHabit(h) }) {
            Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
        Row(
            Modifier.clip(RoundedCornerShape(999.dp)).background(if (done) Green else MaterialTheme.colorScheme.surfaceVariant)
                .clickable { vm.toggleHabit(h, today) }.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(if (done) "✓ 已打卡" else "打卡", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ==================== 倒数纪念日 ====================
@Composable
fun CountdownsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val countdowns by vm.countdowns.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(System.currentTimeMillis()) }

    fun pickDate() {
        val c = Calendar.getInstance().apply { timeInMillis = date }
        DatePickerDialog(
            ctx, { _, y, m, d -> date = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.timeInMillis },
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    SubShell("倒数纪念日", onBack) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        decorationBox = { inner ->
                            if (input.isEmpty()) Text("名称，如：生日 / 纪念日", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            inner()
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        SimpleDateFormat("M月d日", Locale.CHINA).format(Date(date)),
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(BlueBg)
                            .clickable { pickDate() }.padding(horizontal = 10.dp, vertical = 12.dp),
                        fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Blue
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { if (input.isNotBlank()) { vm.addCountdown(input.trim(), date, true); input = "" } },
                        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) { Text("添加") }
                }
                Text("每年重复（生日 / 纪念日）", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
            }
            if (countdowns.isEmpty()) {
                item { Text("添加纪念日，倒数天数一目了然", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 30.dp)) }
            }
            items(countdowns, key = { it.id }) { c ->
                CountdownRow(vm, c)
            }
        }
    }
}

@Composable
private fun CountdownRow(vm: AppViewModel, c: Countdown) {
    var days = ChronoUnit.DAYS.between(
        LocalDate.now(),
        LocalDate.ofInstant(java.time.Instant.ofEpochMilli(c.targetDate), ZoneId.systemDefault())
    )
    if (c.repeatYearly && days < 0) {
        days = ChronoUnit.DAYS.between(
            LocalDate.now(),
            LocalDate.ofInstant(java.time.Instant.ofEpochMilli(c.targetDate), ZoneId.systemDefault()).plusYears(1)
        )
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(c.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text(SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date(c.targetDate)), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            if (days > 0) "还有 $days 天" else if (days == 0L) "就是今天" else "已过 ${-days} 天",
            fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
            color = if (days < 0) Red else Green
        )
        IconButton(onClick = { vm.deleteCountdown(c) }) {
            Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
        }
    }
}

// ==================== 目标追踪 ====================
@Composable
fun GoalsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val recent by vm.recentEvents.collectAsStateWithLifecycle()
    val goals = recent.filter { it.type == EventType.GOAL }
    var input by remember { mutableStateOf("") }

    SubShell("目标追踪", onBack) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BasicTextField(
                        value = input, onValueChange = { input = it },
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        decorationBox = { inner ->
                            if (input.isEmpty()) Text("新目标，如：三个月减 10 斤", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            inner()
                        }
                    )
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { if (input.isNotBlank()) { vm.addEvent(Event(type = EventType.GOAL, title = input.trim(), startTime = System.currentTimeMillis())); input = "" } },
                        shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) { Text("添加") }
                }
            }
            if (goals.isEmpty()) {
                item { Text("没有进行中的目标", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 30.dp)) }
            }
            items(goals, key = { it.id }) { g ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(g.title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text("进度 ${g.progress}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(Modifier.clip(RoundedCornerShape(999.dp)).background(IndigoBg).padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("+10%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Indigo, modifier = Modifier.clickable {
                            vm.updateEvent(g.copy(progress = (g.progress + 10).coerceAtMost(100)))
                        })
                        Text("  ", fontSize = 12.sp)
                        Text("完成", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Green, modifier = Modifier.clickable { vm.toggleDone(g) })
                    }
                    IconButton(onClick = { vm.deleteEvent(g) }) {
                        Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

// ==================== 番茄钟 ====================
@Composable
fun PomodoroScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("专注") }
    var minutes by remember { mutableStateOf(25) }
    var remaining by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            if (remaining > 0) remaining--
            if (remaining == 0) {
                running = false
                vm.pomodoroDone(title, minutes)
                Toast.makeText(ctx, "番茄钟完成：$title（已记录 ${minutes} 分钟）", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun reset() {
        running = false
        remaining = minutes * 60
    }

    SubShell("番茄钟", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            BasicTextField(
                value = title, onValueChange = { title = it },
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                textStyle = MaterialTheme.typography.bodyLarge
            )
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier.size(200.dp).clip(CircleShape)
                    .background(if (running) BlueBg else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "%02d:%02d".format(remaining / 60, remaining % 60),
                    fontSize = 42.sp, fontWeight = FontWeight.ExtraBold,
                    color = if (remaining <= 60) Red else Blue
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(15, 25, 45).forEach { m ->
                    Text(
                        "$m 分",
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (minutes == m) Blue else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { minutes = m; reset() }.padding(horizontal = 16.dp, vertical = 9.dp),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (minutes == m) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = { running = !running },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) Red else Blue)
                ) { Text(if (running) "暂停" else "开始", fontWeight = FontWeight.Bold) }
                Button(onClick = { reset() }, shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Text("重置", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("完成后自动写入时间记录", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ==================== 月度预算 ====================
@Composable
fun BudgetScreen(vm: AppViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val budget by vm.prefs.monthlyBudget.collectAsStateWithLifecycle(initialValue = 0.0)
    val recent by vm.recentEvents.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }

    val monthStart = remember {
        val c = Calendar.getInstance()
        c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        c.timeInMillis
    }
    val spent = recent.filter { it.type == EventType.EXPENSE && (it.startTime ?: 0) >= monthStart }
        .sumOf { -(it.amount ?: 0.0) }

    SubShell("月度预算", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = input, onValueChange = { input = it.filter { c -> c.isDigit() || c == '.' } },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    decorationBox = { inner ->
                        if (input.isEmpty()) Text("本月预算（当前 ¥${budget.toInt()}）", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        inner()
                    }
                )
                Spacer(Modifier.width(10.dp))
                Button(onClick = { scope.launch { vm.prefs.setBudget(input.toDoubleOrNull() ?: 0.0) }; input = "" },
                    shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("保存") }
            }
            Spacer(Modifier.height(20.dp))
            Text("本月已支出：¥${spent.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
                color = if (budget > 0 && spent > budget) Red else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text("剩余额度：¥${(budget - spent).toInt()}", fontSize = 14.sp, color = if (budget - spent < 0) Red else Green)
            Spacer(Modifier.height(16.dp))
            // 预算进度条
            if (budget > 0) {
                val ratio = (spent / budget).toFloat().coerceIn(0f, 1f)
                Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(ratio).height(10.dp)
                        .background(if (spent > budget) Red else Blue))
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("超支时记账页面顶部会显示警告条（开发中）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ==================== 全局搜索 ====================
@Composable
fun SearchScreen(vm: AppViewModel, onBack: () -> Unit) {
    val recent by vm.recentEvents.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    val result = recent.filter { it.title.contains(q, ignoreCase = true) || (it.note ?: "").contains(q, ignoreCase = true) }

    SubShell("搜索", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            BasicTextField(
                value = q, onValueChange = { q = it },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                decorationBox = { inner ->
                    if (q.isEmpty()) Text("搜索所有记录…", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    inner()
                }
            )
            Spacer(Modifier.height(12.dp))
            if (q.isNotBlank()) {
                if (result.isEmpty()) Text("无结果", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                else result.take(50).forEach { e ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
                        Text(e.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(SimpleDateFormat("M月d日", Locale.CHINA).format(Date(e.startTime ?: System.currentTimeMillis())), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

// ==================== 设置（统一入口）====================
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, onNavigate: (SubPage) -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark by vm.prefs.darkTheme.collectAsStateWithLifecycle(initialValue = false)
    val xfOn by vm.prefs.xfOn.collectAsStateWithLifecycle(initialValue = true)
    val aiMode by vm.prefs.aiMode.collectAsStateWithLifecycle(initialValue = "local")

    SubShell("设置", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            // 主题
            SettingRow("主题", if (dark) "深色" else "浅色", com.idealhome.app.ui.components.LineIcons.Gear) {
                scope.launch { vm.prefs.setDarkTheme(!dark) }
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("AI 引擎", if (aiMode == "cloud") "云端 API" else "本地（离线）", com.idealhome.app.ui.components.LineIcons.Star) {
                onNavigate(SubPage.AI_SETTINGS)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("讯飞听写", if (xfOn) "已开启" else "已关闭", com.idealhome.app.ui.components.LineIcons.Mic) {
                scope.launch { vm.prefs.setXfOn(!xfOn) }
                android.widget.Toast.makeText(ctx, if (xfOn) "讯飞听写已关闭" else "讯飞听写已开启", android.widget.Toast.LENGTH_SHORT).show()
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("WebDAV 备份", "坚果云 / 自建", com.idealhome.app.ui.components.LineIcons.Cloud) {
                onNavigate(SubPage.WEBDAV)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("导入 / 导出", "JSON", com.idealhome.app.ui.components.LineIcons.Edit) {
                onNavigate(SubPage.WEBDAV)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("记账设置", "分类 / 预算 / 默认", com.idealhome.app.ui.components.LineIcons.Wallet) {
                onNavigate(SubPage.ACCOUNTING_SETTINGS)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("记时间设置", "计时 / 默认项目", com.idealhome.app.ui.components.LineIcons.Timer) {
                onNavigate(SubPage.TIME_SETTINGS)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("记物设置", "资产 / 分类 / 折旧", com.idealhome.app.ui.components.LineIcons.List) {
                onNavigate(SubPage.ASSET_SETTINGS)
            }
            Spacer(Modifier.height(10.dp))
            SettingRow("全局搜索", "搜索所有记录", com.idealhome.app.ui.components.LineIcons.List) {
                onNavigate(SubPage.SEARCH)
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, sub: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ==================== 记账分类管理 ====================
@Composable
fun CategoryManageScreen(vm: AppViewModel, onBack: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    var expandId by remember { mutableStateOf<Long?>(null) }
    var showAddTop by remember { mutableStateOf(false) }
    var addChildForId by remember { mutableStateOf<Long?>(null) }
    var editTarget by remember { mutableStateOf<com.idealhome.app.data.Category?>(null) }
    val palette = listOf("#FB923C", "#059669", "#4F46E5", "#7C3AED", "#D97706", "#E11D48", "#6366F1", "#F59E0B", "#10B981", "#0EA5A4", "#EC4899", "#A78BFA")
    val topCats = remember(categories) { categories.filter { it.parentId == 0L }.sortedBy { it.sortOrder } }
    fun childrenOf(id: Long): List<com.idealhome.app.data.Category> =
        categories.filter { it.parentId == id }.sortedBy { it.sortOrder }

    SubShell("分类管理", onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
            // 提示条（仿截图3）
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text("长按拖动一级或二级分类进行排序 / 点击可修改、删除", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            // 一级分类列表
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                topCats.forEach { top ->
                    val children = childrenOf(top.id)
                    val expanded = expandId == top.id
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { expandId = if (expanded) null else top.id }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(parseColor(top.color)))
                        Spacer(Modifier.width(10.dp))
                        Text(top.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${children.size}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(if (expanded) "▲" else "▼", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        // 添加二级
                        IconButton(onClick = { addChildForId = top.id }, modifier = Modifier.size(28.dp)) {
                            Icon(com.idealhome.app.ui.components.LineIcons.Add, "加二级", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                        }
                        // 更多（编辑/删除）
                        IconButton(onClick = { editTarget = top }, modifier = Modifier.size(28.dp)) {
                            Text("⋮", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    // 二级分类（展开显示 5 列网格）
                    if (expanded) {
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)).padding(vertical = 8.dp)
                        ) {
                            if (children.isEmpty()) {
                                Text("暂无二级分类，点 + 添加", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                            }
                            children.chunked(5).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    row.forEach { child ->
                                        Column(
                                            Modifier.clickable { editTarget = child }.padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(Modifier.size(34.dp).clip(CircleShape).background(parseColor(child.color).copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center) {
                                                Text(child.name.first().toString(), fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold, color = parseColor(child.color))
                                            }
                                            Text(child.name, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            // 底部添加一级
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).clickable { showAddTop = true }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("+ 添加一级分类", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Blue)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    // 添加一级分类
    if (showAddTop) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddTop = false },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) { vm.addCategory(newName.trim(), palette[0], "expense"); newName = "" }
                    showAddTop = false
                }) { Text("添加", color = Blue) }
            },
            dismissButton = { TextButton(onClick = { showAddTop = false; newName = "" }) { Text("取消") } },
            title = { Text("添加一级分类") },
            text = {
                BasicTextField(
                    value = newName, onValueChange = { newName = it },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    decorationBox = { inner -> if (newName.isEmpty()) Text("分类名，如：咖啡", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                )
            }
        )
    }

    // 添加二级分类
    addChildForId?.let { pid ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { addChildForId = null },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        val parent = categories.firstOrNull { it.id == pid }
                        vm.addCategory(newName.trim(), parent?.color ?: palette[0], "expense", parentId = pid)
                        newName = ""
                    }
                    addChildForId = null
                }) { Text("添加", color = Blue) }
            },
            dismissButton = { TextButton(onClick = { addChildForId = null; newName = "" }) { Text("取消") } },
            title = { Text("添加二级分类") },
            text = {
                BasicTextField(
                    value = newName, onValueChange = { newName = it },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    decorationBox = { inner -> if (newName.isEmpty()) Text("二级分类名，如：午餐", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                )
            }
        )
    }

    // 编辑/删除
    editTarget?.let { c ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteCategory(c)
                    editTarget = null
                }) { Text("删除", color = Red) }
            },
            dismissButton = { TextButton(onClick = { editTarget = null }) { Text("取消") } },
            title = { Text(c.name) },
            text = { Text(if (c.parentId == 0L) "一级分类 · 删除将同时移除其下二级分类" else "二级分类 · 删除后相关记账归为未分类") }
        )
    }
}

private fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) { Color(0xFF6366F1) }

// ==================== 记时间（爱时间风格：24h环 + 时间轴）====================
@Composable
fun TimeTrackingScreen(vm: AppViewModel, onShowStats: (() -> Unit)? = null) {
    val recent by vm.recentEvents.collectAsStateWithLifecycle()
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var viewMode by remember { mutableStateOf(0) }
    var manualTitle by remember { mutableStateOf("") }
    var manualStart by remember { mutableStateOf("") }
    var manualEnd by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }
    // 1 分钟心跳：驱动进行中弧段/中心时长实时增长
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            now = System.currentTimeMillis()
        }
    }

    val zone = ZoneId.systemDefault()
    val dayStart = remember(selectedDate) { selectedDate.atStartOfDay(zone).toInstant().toEpochMilli() }
    val dayEnd = remember(selectedDate) { selectedDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val dayRecords = remember(recent, selectedDate) {
        recent.filter { it.type == EventType.TIME_RECORD && (it.startTime ?: 0) in dayStart until dayEnd }
            .sortedBy { it.startTime ?: 0 }
    }
    val totalMin = dayRecords.filter { it.endTime != null }
        .sumOf { ((it.endTime!! - (it.startTime ?: it.endTime!!)) / 60000) }
    val ongoing = dayRecords.firstOrNull { it.endTime == null }
    val ongoingMin = if (ongoing != null && ongoing.startTime != null) ((now - ongoing.startTime!!) / 60000).toInt().coerceAtLeast(0) else 0
    val recordedMin = (totalMin + ongoingMin).toInt()
    val totalDayMin = 24 * 60
    val unrecordedMin = totalDayMin - recordedMin
    val isToday = selectedDate == LocalDate.now()
    val titleStr = if (isToday) "今天" else "${selectedDate.monthValue}月${selectedDate.dayOfMonth}日"

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部蓝色栏（爱时间风格：← 返回 / < 今天 > / 柱状 / ⋮）
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                Icon(LineIcons.ChevronLeft, "前一天", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Text(
                titleStr, modifier = Modifier.weight(1f), color = Color.White,
                fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                Icon(LineIcons.ChevronRight, "后一天", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = { viewMode = if (viewMode == 0) 1 else 0 }) {
                Icon(LineIcons.Chart, "切换视图", tint = Color.White, modifier = Modifier.size(22.dp))
            }
            if (onShowStats != null) {
                IconButton(onClick = { onShowStats() }) {
                    Icon(LineIcons.Star, "统计", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }

        // 中间内容（verticalScroll 避免被底部操作条/悬浮底栏遮挡）
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            if (viewMode == 0) {
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    ClockFace(records = dayRecords, now = now, ongoing = ongoing != null)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val hh = recordedMin / 60; val mm = recordedMin % 60
                        val unhh = unrecordedMin / 60; val unmm = unrecordedMin % 60
                        val rangeText = if (dayRecords.isEmpty()) "00:00-24:00"
                        else "${fmtTime(dayRecords.first().startTime)}-${fmtTime(dayRecords.last().endTime ?: dayRecords.last().startTime ?: System.currentTimeMillis())}"
                        Text(rangeText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(if (recordedMin == 0) "未记录" else "已记录", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text(if (recordedMin == 0) "${unhh}小时${unmm}分钟" else "${hh}小时${mm}分钟", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(200.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                    Text("列表视图", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(14.dp))

            // 汇总行（爱时间风格）
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (dayRecords.isEmpty()) "暂无记录" else "${fmtTime(dayRecords.first().startTime)}-${fmtTime(dayRecords.last().endTime ?: dayRecords.last().startTime)}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(if (recordedMin == 0) "未记录 ${unrecordedMin / 60}小时${unrecordedMin % 60}分钟" else "已记录 ${recordedMin / 60}小时${recordedMin % 60}分钟", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("›", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))

            // 时间轴
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (dayRecords.isEmpty()) {
                    Text("还没有记录，点下方 ＋ 开始计时或补录", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    dayRecords.forEach { e ->
                        val endMs = e.endTime ?: System.currentTimeMillis()
                        val mins = ((endMs - (e.startTime ?: endMs)) / 60000).toInt()
                        val statusLabel = if (e.endTime == null) "  ·  进行中" else ""
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.title, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("${fmtTime(e.startTime)} - ${fmtTime(e.endTime ?: e.startTime ?: System.currentTimeMillis())}$statusLabel", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${mins / 60}h${"%02d".format(mins % 60)}m", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Spacer(Modifier.height(120.dp))
        }

        // 底部操作条（爱时间风格：开始 [＋大圆 + 时钟小图标] 结束）
        Surface(modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { vm.startTimer("计时") }, enabled = ongoing == null) {
                    Text("开始", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (ongoing == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary).clickable { showManual = true }, contentAlignment = Alignment.Center) {
                        Icon(LineIcons.Add, "补录", tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)).clickable { showManual = true }, contentAlignment = Alignment.Center) {
                        Icon(LineIcons.Timer, "补录", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
                TextButton(onClick = { vm.stopActiveTimer() }, enabled = ongoing != null) {
                    Text("结束", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (ongoing != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // 补录弹层（时间段：开始时间 → 结束时间，不是时长分钟）
    if (showManual) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("补录时间段") },
            text = {
                Column {
                    Text("做了什么？", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    BasicTextField(
                        value = manualTitle, onValueChange = { manualTitle = it },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 10.dp),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        decorationBox = { inner -> if (manualTitle.isEmpty()) Text("如：写小说", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text("开始", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            BasicTextField(
                                value = manualStart, onValueChange = { manualStart = it.filter { c -> c.isDigit() || c == ':' } },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 10.dp),
                                textStyle = MaterialTheme.typography.bodyLarge,
                                decorationBox = { inner -> if (manualStart.isEmpty()) Text("HH:mm", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("结束", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            BasicTextField(
                                value = manualEnd, onValueChange = { manualEnd = it.filter { c -> c.isDigit() || c == ':' } },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 14.dp, vertical = 10.dp),
                                textStyle = MaterialTheme.typography.bodyLarge,
                                decorationBox = { inner -> if (manualEnd.isEmpty()) Text("HH:mm", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = parseHHmmToEpoch(manualStart, selectedDate)
                    val e = parseHHmmToEpoch(manualEnd, selectedDate)
                    if (s != null && e != null && e > s) {
                        vm.addManualTime(manualTitle.ifBlank { "手动计时" }, s, e)
                        manualStart = ""; manualEnd = ""; manualTitle = ""; showManual = false
                    }
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { showManual = false }) { Text("取消") } }
        )
    }
}

/** HH:mm → 选中日期的 epoch millis（解析失败返回 null） */
private fun parseHHmmToEpoch(text: String, date: LocalDate): Long? {
    val t = text.trim()
    if (t.isEmpty()) return null
    val parts = t.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return null
    val m = if (parts.size > 1) parts[1].toIntOrNull() ?: 0 else 0
    val ld = date.atTime(h.coerceIn(0, 23), m.coerceIn(0, 59))
    return ld.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

/** 格式化 epoch → HH:mm */
private fun fmtTime(ms: Long?): String {
    if (ms == null) return "—"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = ms }
    return "%02d:%02d".format(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
}

@Composable
private fun RatioRow(label: String, valueMin: Int, totalMin: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(72.dp))
        Text("${valueMin / 60}h${valueMin % 60}分", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
        Text("${"%.1f".format(valueMin * 100f / totalMin.coerceAtLeast(1))}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp))
        Box(
            Modifier.weight(1f).height(12.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            val ratio = (valueMin.toFloat() / totalMin.coerceAtLeast(1)).coerceIn(0f, 1f)
            Box(
                Modifier.fillMaxWidth(ratio).height(12.dp).clip(CircleShape).background(color)
            )
        }
    }
}

/** 24 小时时间轴圆环：外圈刻度对应真实时间点，每条记录按起止时间画对应弧段 */
private data class ArcSeg(val startAngle: Float, val sweepAngle: Float, val color: Color)

/** Event → 圆环弧段：角度 = ((hour + min/60)/24)*360 - 90，0点=顶部顺时针 */
private fun Event.toArcSeg(now: Long, color: Color): ArcSeg {
    fun toAngle(ms: Long): Float {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = ms }
        val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val m = cal.get(java.util.Calendar.MINUTE)
        return ((h + m / 60f) / 24f) * 360f - 90f
    }
    val s = startTime ?: 0L
    val e = endTime ?: now
    var startA = toAngle(s)
    var endA = toAngle(e)
    if (endA <= startA) endA = startA + 0.01f // 极小段保底
    var sweep = endA - startA
    // 相邻弧段留 1.5° 间隙
    if (sweep > 2.5f) sweep -= 1.5f else sweep = 1f
    return ArcSeg(startA, sweep, color)
}

@Composable
private fun ClockFace(records: List<Event>, now: Long, ongoing: Boolean) {
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val rOuter = w / 2f
            val rInner = w * 0.36f
            val rTickOuter = w / 2f - 2f
            val rTickInner = w / 2f - 12f

            // 外圈底色
            drawCircle(color = Color(0xFFE5E7EB), radius = (rOuter + rInner) / 2f, center = Offset(cx, cy))
            drawCircle(color = Color.White, radius = (rInner), center = Offset(cx, cy))

            // 每条记录画独立弧段（按真实时间段）
            val segs = records.map { it.toArcSeg(now, com.idealhome.app.ui.components.typeColor(EventType.TIME_RECORD)) }
            segs.forEach { seg ->
                drawArc(
                    color = seg.color,
                    startAngle = seg.startAngle,
                    sweepAngle = seg.sweepAngle,
                    useCenter = false,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = (rOuter - rInner) / 2f)
                )
            }

            // 进行中：弧尾绿点（画在 now 时刻位置）
            if (ongoing) {
                val last = records.firstOrNull { it.endTime == null }
                if (last != null && last.startTime != null) {
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = now }
                    val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
                    val m = cal.get(java.util.Calendar.MINUTE)
                    val ang = ((h + m / 60f) / 24f) * 360f - 90f
                    val rad = Math.toRadians(ang.toDouble())
                    val px = cx + ((rOuter + rInner) / 2f) * Math.cos(rad).toFloat()
                    val py = cy + ((rOuter + rInner) / 2f) * Math.sin(rad).toFloat()
                    drawCircle(color = Color(0xFF10B981), radius = 7f, center = Offset(px, py))
                }
            }

            // 刻度：每小时短刻度，每 3 小时长刻度
            for (h in 0 until 24) {
                val angle = (h / 24f) * 360f - 90f
                val rad = Math.toRadians(angle.toDouble())
                val long = h % 3 == 0
                val inner = if (long) rTickInner else rTickInner + 8f
                val sx = cx + rTickOuter * Math.cos(rad).toFloat()
                val sy = cy + rTickOuter * Math.sin(rad).toFloat()
                val ex = cx + inner * Math.cos(rad).toFloat()
                val ey = cy + inner * Math.sin(rad).toFloat()
                drawLine(
                    color = if (long) Color(0xFF8A8F98) else Color(0xFFC9CDD4),
                    start = Offset(sx, sy), end = Offset(ex, ey),
                    strokeWidth = if (long) 2f else 1f
                )
            }
            // 标签（真实时间点：24顶/3右上/6右/9右下/12底/15左下/18左/21左上）
            val labels = listOf(0 to "24", 3 to "3", 6 to "6", 9 to "9", 12 to "12", 15 to "15", 18 to "18", 21 to "21")
            for ((h, txt) in labels) {
                val angle = (h / 24f) * 360f - 90f
                val rad = Math.toRadians(angle.toDouble())
                val lx = cx + (rTickInner - 16f) * Math.cos(rad).toFloat()
                val ly = cy + (rTickInner - 16f) * Math.sin(rad).toFloat()
                drawIntoCanvas { canvas ->
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#52525B")
                        textSize = 11f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isAntiAlias = true
                    }
                    canvas.nativeCanvas.drawText(txt, lx, ly + 4f, paint)
                }
            }
        }
    }
}
