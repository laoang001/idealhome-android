package com.idealhome.app.ui.pages

import android.app.DatePickerDialog
import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.data.Asset
import com.idealhome.app.data.AssetCategory
import com.idealhome.app.data.AssetCost
import com.idealhome.app.data.Channel
import com.idealhome.app.data.Location
import com.idealhome.app.ui.components.APP_VERSION
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.components.Segmented
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.GreenBg
import com.idealhome.app.ui.theme.Indigo
import com.idealhome.app.ui.theme.IndigoBg
import com.idealhome.app.ui.theme.Pink
import com.idealhome.app.ui.theme.PinkBg
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.RedBg
import com.idealhome.app.ui.theme.Teal
import com.idealhome.app.ui.theme.TealBg
import com.idealhome.app.ui.theme.colorOf
import com.idealhome.app.vm.AppViewModel
import com.idealhome.app.vm.AssetStats
import com.idealhome.app.vm.AssetsSummary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ============== 公共小工具 ==============

@Composable
private fun StateRow(label: String, value: String, tint: Color = MaterialTheme.colorScheme.onBackground) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = tint)
    }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(14.dp)
    ) { content() }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) { Icon(LineIcons.Close, "返回", tint = MaterialTheme.colorScheme.onSurface) }
        Column {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text(APP_VERSION, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun dayFmt(ms: Long): String = SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date(ms))
private fun shortDay(ms: Long): String = SimpleDateFormat("M月d日", Locale.CHINA).format(Date(ms))
private fun holdDays(purchaseDate: Long): Long {
    val zone = ZoneId.systemDefault()
    return ChronoUnit.DAYS.between(
        Instant.ofEpochMilli(purchaseDate).atZone(zone).toLocalDate(),
        LocalDate.now()
    ).coerceAtLeast(0)
}

private fun holdText(purchaseDate: Long): String {
    val days = holdDays(purchaseDate)
    if (days < 30) return "${days}天"
    val months = days / 30
    val remDays = days % 30
    return if (remDays == 0L) "${months}个月" else "${months}个月${remDays}天"
}

private fun categoryColor(c: AssetCategory?): Color = c?.let { colorOf(it.color) } ?: Indigo
private fun locationName(locations: List<Location>, id: Long?): String? = id?.let { locations.firstOrNull { l -> l.id == it }?.name }
private fun channelName(channels: List<Channel>, id: Long?): String? = id?.let { channels.firstOrNull { c -> c.id == it }?.name }
private fun categoryName(categories: List<AssetCategory>, id: Long?): String? = id?.let { categories.firstOrNull { c -> c.id == it }?.name }

@Composable
private fun DateRow(label: String, dateMs: Long, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(dayFmt(dateMs), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DatePickerField(ctx: android.content.Context, initial: Long, onPick: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { timeInMillis = initial }
    DatePickerDialog(
        ctx,
        { _, y, m, d ->
            val c = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }
            onPick(c.timeInMillis)
        },
        cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

// ============== 1. 记物首页（点击物品进详情，+进快捷添加）==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetsHomeScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenDetail: (Asset) -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenMy: () -> Unit
) {
    val assets by vm.assets.collectAsStateWithLifecycle()
    val categories by vm.assetCategories.collectAsStateWithLifecycle()
    var summary by remember { mutableStateOf(AssetsSummary(0.0, 0.0, 0, 0, 0.0, 0.0)) }
    var showReviewBar by remember { mutableStateOf(true) }
    var sortMode by remember { mutableStateOf(0) } // 0 购买时间降序 1 升序 2 价格降 3 日均降
    var groupMode by remember { mutableStateOf("全部") } // 全部 / 服役中 / 退役 / 收藏
    var showFilterSheet by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(0) } // 0 网格 1 列表

    LaunchedEffect(assets) { summary = vm.assetsSummary() }

    val filtered: List<Asset> = run {
        val base: List<Asset> = when (groupMode) {
            "服役中" -> assets.filter { it.inService }
            "退役" -> assets.filter { !it.inService }
            "收藏" -> assets.filter { it.favorite }
            else -> assets
        }
        when (sortMode) {
            1 -> base.sortedBy { it.purchaseDate }
            2 -> base.sortedByDescending { it.price }
            3 -> base.sortedByDescending { it.manualDailyPrice ?: (it.price / 365.0) }
            else -> base.sortedByDescending { it.purchaseDate }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("记物", onBack)
        Column(Modifier.padding(horizontal = 16.dp)) {
            // 蓝色汇总卡
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(Blue).padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("总物品价值", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("¥${"%,.1f".format(summary.totalValue)}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("总日均", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("¥${"%.2f".format(summary.totalDaily)}", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("物品总数", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        Text("${summary.totalCount}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("最高日均", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        Text("¥${"%.2f".format(summary.maxDaily)}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("最低日均", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        Text("¥${"%.2f".format(summary.minDaily)}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (showReviewBar) {
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("喜欢整合家？您的评价是对我们最大的鼓励！", fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { showReviewBar = false }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                        Text("不再提示", fontSize = 11.sp)
                    }
                    Button(onClick = { /* 占位：跳转应用商店 */ }, shape = RoundedCornerShape(999.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                        Text("去评价", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 工具栏
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ToolbarChip(sortLabel(sortMode), hasArrow = true) {
                    sortMode = (sortMode + 1) % 4
                }
                Spacer(Modifier.width(8.dp))
                ToolbarChip(groupMode, hasArrow = true) {
                    groupMode = nextGroup(groupMode)
                }
                Spacer(Modifier.width(8.dp))
                ToolbarChip("筛选", hasArrow = true) { showFilterSheet = true }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { viewMode = 1 - viewMode }) {
                    Icon(
                        if (viewMode == 0) LineIcons.List else LineIcons.Grid,
                        "列表/网格",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Text("还没有物品，点 + 记一笔", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            } else if (viewMode == 0) {
                GridList(filtered, categories, onOpen = onOpenDetail)
            } else {
                RowList(filtered, categories, onOpen = onOpenDetail)
            }
        }
    }

    // 快捷添加按钮（右下角浮 FAB）
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
        Box(
            Modifier.padding(end = 18.dp, bottom = 96.dp).size(56.dp).clip(CircleShape)
                .background(Blue).clickable(onClick = onOpenQuickAdd),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("筛选", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(12.dp))
                FilterChip("全部", groupMode == "全部") { groupMode = "全部"; showFilterSheet = false }
                FilterChip("服役中", groupMode == "服役中") { groupMode = "服役中"; showFilterSheet = false }
                FilterChip("退役", groupMode == "退役") { groupMode = "退役"; showFilterSheet = false }
                FilterChip("收藏", groupMode == "收藏") { groupMode = "收藏"; showFilterSheet = false }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun sortLabel(mode: Int) = when (mode) {
    0 -> "购买时间↓"
    1 -> "购买时间↑"
    2 -> "价格↓"
    else -> "日均↓"
}

private fun nextGroup(current: String) = when (current) {
    "全部" -> "服役中"
    "服役中" -> "退役"
    "退役" -> "收藏"
    else -> "全部"
}

@Composable
private fun ToolbarChip(label: String, hasArrow: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        if (hasArrow) Text("  ▼", fontSize = 10.sp)
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) Blue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GridList(assets: List<Asset>, categories: List<AssetCategory>, onOpen: (Asset) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        assets.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { a ->
                    Box(Modifier.weight(1f)) { AssetGridCard(a, categories, onOpen) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RowList(assets: List<Asset>, categories: List<AssetCategory>, onOpen: (Asset) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        assets.forEach { a ->
            AssetRowCard(a, categories, onOpen)
        }
    }
}

@Composable
private fun AssetGridCard(a: Asset, categories: List<AssetCategory>, onOpen: (Asset) -> Unit) {
    val cat = categories.firstOrNull { it.id == a.categoryId }
    val accent = cat?.let { colorOf(it.color) } ?: Indigo
    val dailyPrice = if (a.pricingMode == "DAILY") a.manualDailyPrice ?: (a.price / 365.0) else null
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).clickable { onOpen(a) }
            .padding(12.dp)
    ) {
        // 缩略图占位（按分类色）
        Box(
            Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text((a.title.firstOrNull()?.toString() ?: "?"), color = accent, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (a.inService) Green else MaterialTheme.colorScheme.outline))
            Spacer(Modifier.width(4.dp))
            Text(if (a.inService) "服役中" else "退役", fontSize = 10.5.sp, color = Green, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("¥${"%,.1f".format(a.price)}", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.height(4.dp))
        Text(a.title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1)
        if (dailyPrice != null) {
            Text(
                "${holdText(a.purchaseDate)} | ¥${"%.2f".format(dailyPrice)}/天",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(shortDay(a.purchaseDate), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AssetRowCard(a: Asset, categories: List<AssetCategory>, onOpen: (Asset) -> Unit) {
    val cat = categories.firstOrNull { it.id == a.categoryId }
    val accent = cat?.let { colorOf(it.color) } ?: Indigo
    val dailyPrice = if (a.pricingMode == "DAILY") a.manualDailyPrice ?: (a.price / 365.0) else null
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).clickable { onOpen(a) }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text((a.title.firstOrNull()?.toString() ?: "?"), color = accent, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(a.title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text("¥${"%,.1f".format(a.price)}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(if (a.inService) Green else MaterialTheme.colorScheme.outline))
                Spacer(Modifier.width(4.dp))
                Text(if (a.inService) "服役中" else "退役", fontSize = 10.5.sp, color = Green)
                if (dailyPrice != null) {
                    Spacer(Modifier.width(8.dp))
                    Text("¥${"%.2f".format(dailyPrice)}/天", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ============== 2. 物品详情 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetDetailScreen(
    vm: AppViewModel,
    assetId: Long,
    onBack: () -> Unit,
    onEdit: (Asset) -> Unit
) {
    val ctx = LocalContext.current
    val assets by vm.assets.collectAsStateWithLifecycle()
    val categories by vm.assetCategories.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    val a = assets.firstOrNull { it.id == assetId }
    var stats by remember { mutableStateOf<AssetStats?>(null) }
    var costs by remember { mutableStateOf<List<AssetCost>>(emptyList()) }
    var showMore by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(assetId) {
        stats = vm.assetStats(a!!)
        vm.assetCosts(assetId).collect { costs = it }
    }

    if (a == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("物品不存在") }
        return
    }

    val cat = categories.firstOrNull { it.id == a.categoryId }
    val accent = cat?.let { colorOf(it.color) } ?: Indigo
    val dailyPrice = stats?.dailyPrice ?: 0.0

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶栏
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(LineIcons.Arrow, "返回", tint = MaterialTheme.colorScheme.onSurface) }
            Spacer(Modifier.width(4.dp))
            Text(a.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            if (a.favorite) Icon(LineIcons.Star, null, tint = Amber, modifier = Modifier.size(18.dp))
        }

        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            // 大图占位
            item {
                Box(
                    Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(16.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(a.title.firstOrNull()?.toString() ?: "?", color = accent, fontSize = 72.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(12.dp))
            }
            // 标题 / 价格 / 日均 / 日期
            item {
                Text(a.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text("¥${"%,.2f".format(a.price)}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Blue)
                Spacer(Modifier.height(2.dp))
                Text("¥${"%.2f".format(dailyPrice)}/天", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Red)
                Spacer(Modifier.height(2.dp))
                Text("${shortDay(a.purchaseDate)} 购入", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                // 标签 chips
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagChip(if (a.inService) "在役" else "退役", if (a.inService) GreenBg else MaterialTheme.colorScheme.surfaceVariant, if (a.inService) Green else MaterialTheme.colorScheme.onSurfaceVariant)
                    TagChip(if (a.pricingMode == "DAILY") "日均计价" else if (a.pricingMode == "CIRCULATE") "循环计价" else "不计价", BlueBg, Blue)
                    TagChip("已持有 ${holdText(a.purchaseDate)}", IndigoBg, Indigo)
                }
                Spacer(Modifier.height(14.dp))
            }
            // 成本构成
            item {
                InfoCard {
                    Text("成本构成", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    StateRow("物品成本", "¥${"%,.2f".format(a.price)}")
                    StateRow("累计投入", "¥${"%,.2f".format(stats?.totalCost ?: a.price)}", tint = Blue)
                    StateRow("当前残值", "¥${"%,.2f".format(stats?.residual ?: a.price)}")
                }
                Spacer(Modifier.height(10.dp))
            }
            // 折线图 + 统计维度
            item {
                if (a.pricingMode == "DAILY") {
                    InfoCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("成本", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                            Spacer(Modifier.weight(1f))
                            Text("按天", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        ResidualLineChart(stats)
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            // 4 格统计
            item {
                InfoCard {
                    StateRow("累计投入", "¥${"%,.2f".format(stats?.totalCost ?: a.price)}", tint = Blue)
                    StateRow("当前残值", "¥${"%,.2f".format(stats?.residual ?: a.price)}")
                    StateRow("估算净消耗", "¥${"%,.2f".format(stats?.netCost ?: 0.0)}", tint = Red)
                    StateRow("当前均价", "¥${"%.2f".format(stats?.avgDaily ?: 0.0)}/天")
                }
                Spacer(Modifier.height(10.dp))
            }
            // 分类 / 位置 / 渠道
            item {
                InfoCard {
                    Text("详情", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(6.dp))
                    StateRow("分类", categoryName(categories, a.categoryId) ?: "未分类")
                    StateRow("位置", locationName(locations, a.locationId) ?: "未设置")
                    StateRow("渠道", channelName(channels, a.channelId) ?: "未设置")
                    if (a.expectedRetireDate != null) StateRow("预计退役", dayFmt(a.expectedRetireDate))
                    if (a.hasWarranty && a.warrantyEndDate != null) StateRow("保修截止", dayFmt(a.warrantyEndDate))
                    if (a.trackUsage) StateRow("使用次数", "${a.usageCount}")
                    if (!a.note.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("备注", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(a.note, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            // 服役状态
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("服役状态", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (a.inService) "在役" else "退役", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (a.inService) Green else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(80.dp))
            }
        }
    }

    // 底部操作按钮
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)
                .background(MaterialTheme.colorScheme.background),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onEdit(a) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("编辑", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { showMore = true },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) { Text("更多操作", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
        }
    }

    if (showMore) {
        ModalBottomSheet(onDismissRequest = { showMore = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                MoreActionRow(LineIcons.Edit, "编辑") { showMore = false; onEdit(a) }
                MoreActionRow(LineIcons.Edit, "复制") {
                    showMore = false; vm.duplicateAsset(a)
                    Toast.makeText(ctx, "已复制", Toast.LENGTH_SHORT).show()
                }
                MoreActionRow(LineIcons.Grid, "转为子物品") {
                    showMore = false; Toast.makeText(ctx, "请在编辑中绑定父物品", Toast.LENGTH_SHORT).show()
                }
                MoreActionRow(LineIcons.Trash, "删除", danger = true) {
                    showMore = false
                    confirmDelete = true
                }
                HorizontalDivider()
                MoreActionRow(LineIcons.Star, if (a.favorite) "取消收藏" else "收藏") {
                    showMore = false; vm.toggleAssetFavorite(a)
                }
                if (a.inService) {
                    MoreActionRow(LineIcons.Mic, "退役") {
                        showMore = false; vm.retireAsset(a)
                        Toast.makeText(ctx, "已标记为退役", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    MoreActionRow(LineIcons.Refresh, "重新启用") {
                        showMore = false; vm.reactivateAsset(a)
                        Toast.makeText(ctx, "已重新启用", Toast.LENGTH_SHORT).show()
                    }
                }
                MoreActionRow(LineIcons.Share, "分享") {
                    showMore = false; Toast.makeText(ctx, "分享：${a.title} ¥${a.price.toInt()}", Toast.LENGTH_SHORT).show()
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAsset(a); onBack()
                }) { Text("删除", color = Red) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
            title = { Text("确认删除") },
            text = { Text("将删除「${a.title}」及其附加收支") }
        )
    }
}

@Composable
private fun HorizontalDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)))
}

@Composable
private fun MoreActionRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (danger) Red else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (danger) Red else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TagChip(label: String, bg: Color, fg: Color) {
    Box(
        Modifier.clip(RoundedCornerShape(999.dp)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
private fun ResidualLineChart(stats: AssetStats?) {
    val s = stats ?: return
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val days = s.heldDays.toInt().coerceAtLeast(1).coerceAtMost(180)
    val points = (0..days).map { i ->
        val d = today.minusDays((days - i).toLong())
        val remaining = (s.totalCost - s.dailyPrice * (days - i)).coerceAtLeast(0.0).toFloat()
        d to remaining
    }
    val maxY = points.maxOf { it.second }.coerceAtLeast(s.totalCost.toFloat())
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val w = size.width
        val h = size.height
        val left = 36f
        val right = w - 8f
        val top = 10f
        val bottom = h - 20f
        // y 轴刻度
        val steps = 4
        for (i in 0..steps) {
            val y = top + (bottom - top) * i / steps
            val v = maxY * (steps - i) / steps
            drawLine(Color(0xFFE5E7EB), Offset(left, y), Offset(right, y), 1f)
            drawContext.canvas.nativeCanvas.drawText("¥${v.toInt()}", 0f, y + 4f, android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#9CA3AF"); textSize = 22f; isAntiAlias = true
            })
        }
        // 折线
        val path = Path()
        points.forEachIndexed { idx, (d, v) ->
            val x = left + (right - left) * idx / (points.size - 1).coerceAtLeast(1)
            val y = top + (bottom - top) * (1 - v / maxY)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, Green, style = Stroke(width = 3f))
        // x 轴日期标签
        val dateFmt = SimpleDateFormat("M/d", Locale.CHINA)
        val xLabelCount = 5
        for (i in 0 until xLabelCount) {
            val idx = i * (points.size - 1) / (xLabelCount - 1)
            val d = points[idx].first
            val ts = d.atStartOfDay(zone).toInstant().toEpochMilli()
            val x = left + (right - left) * idx / (points.size - 1).coerceAtLeast(1)
            drawContext.canvas.nativeCanvas.drawText(dateFmt.format(Date(ts)), x - 14f, bottom + 16f,
                android.graphics.Paint().apply {
                    color = android.graphics.Color.parseColor("#9CA3AF"); textSize = 22f; isAntiAlias = true
                })
        }
    }
}

// ============== 3. 物品详细编辑页（双 Tab） ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetEditScreen(
    vm: AppViewModel,
    assetId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val ctx = LocalContext.current
    val assets by vm.assets.collectAsStateWithLifecycle()
    val categories by vm.assetCategories.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    val existing = assets.firstOrNull { it.id == assetId }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var priceText by remember { mutableStateOf(existing?.price?.takeIf { it > 0 }?.toString() ?: "") }
    var purchaseDate by remember { mutableStateOf(existing?.purchaseDate ?: System.currentTimeMillis()) }
    var categoryId by remember { mutableStateOf(existing?.categoryId) }
    var locationId by remember { mutableStateOf(existing?.locationId) }
    var channelId by remember { mutableStateOf(existing?.channelId) }
    var pricingMode by remember { mutableStateOf(existing?.pricingMode ?: "DAILY") }
    var dailyPriceText by remember { mutableStateOf(existing?.manualDailyPrice?.toString() ?: "") }
    var expectedRetireDate by remember { mutableStateOf(existing?.expectedRetireDate) }
    var trackUsage by remember { mutableStateOf(existing?.trackUsage ?: false) }
    var usageCountText by remember { mutableStateOf(existing?.usageCount?.toString() ?: "0") }
    var inService by remember { mutableStateOf(existing?.inService ?: true) }
    var hasWarranty by remember { mutableStateOf(existing?.hasWarranty ?: false) }
    var warrantyEndDate by remember { mutableStateOf(existing?.warrantyEndDate) }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var tab by remember { mutableStateOf(0) }
    var picker by remember { mutableStateOf<PickerKind?>(null) }
    var categoryPicker by remember { mutableStateOf(false) }
    var locationPicker by remember { mutableStateOf(false) }
    var channelPicker by remember { mutableStateOf(false) }
    var costs by remember { mutableStateOf<List<AssetCost>>(emptyList()) }
    var addCostOpen by remember { mutableStateOf(false) }

    LaunchedEffect(assetId) {
        if (assetId != null) vm.assetCosts(assetId).collect { costs = it }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(if (assetId == null) "记物品" else "编辑物品", onBack)
        // 双 Tab
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton("物品信息", tab == 0) { tab = 0 }
            TabButton("成本与关联", tab == 1) { tab = 1 }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.padding(horizontal = 16.dp).fillMaxSize()) {
            if (tab == 0) {
                // 物品信息
                item {
                    InfoCard {
                        Text("基本信息", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(10.dp))
                        // 物品名称（带图标占位）
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                    .background(Blue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(title.firstOrNull()?.toString() ?: "?", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Blue)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("物品名称", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                BasicTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                                    decorationBox = { inner ->
                                        if (title.isEmpty()) Text("请输入资产名称", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                        inner()
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { categoryPicker = true }) {
                            Text("分类", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(categoryName(categories, categoryId) ?: "请选择", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("购买价格", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text("¥", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.width(4.dp))
                            BasicTextField(
                                value = priceText,
                                onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                                modifier = Modifier.width(100.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                decorationBox = { inner ->
                                    if (priceText.isEmpty()) Text("0.0", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                    inner()
                                }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { picker = PickerKind.PURCHASE }) {
                            Text("购买日期", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(dayFmt(purchaseDate), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    InfoCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("计价方式", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                            Text("ℹ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable {
                                Toast.makeText(ctx, "不计价：残值不变；日均：按日扣减；循环：按总周期比例扣减", Toast.LENGTH_LONG).show()
                            })
                        }
                        Spacer(Modifier.height(8.dp))
                        Segmented(listOf("不计价", "日均计价", "循环计价"), pricingModeIndex(pricingMode), onSelect = { idx ->
                            pricingMode = listOf("NONE", "DAILY", "CIRCULATE")[idx]
                        })
                        if (pricingMode == "DAILY") {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("日均价格", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                BasicTextField(
                                    value = dailyPriceText,
                                    onValueChange = { dailyPriceText = it.filter { c -> c.isDigit() || c == '.' } },
                                    modifier = Modifier.width(110.dp),
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    decorationBox = { inner ->
                                        if (dailyPriceText.isEmpty()) Text("自动按价格/365", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                        inner()
                                    }
                                )
                            }
                        }
                        if (pricingMode == "CIRCULATE") {
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { picker = PickerKind.RETIRE }) {
                                Text("预计退役日期", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(expectedRetireDate?.let { dayFmt(it) } ?: "请选择", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            } else {
                // 成本与关联
                item {
                    InfoCard {
                        Text("使用记录", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("使用次数", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            BasicTextField(
                                value = usageCountText,
                                onValueChange = { usageCountText = it.filter { c -> c.isDigit() } },
                                enabled = trackUsage,
                                modifier = Modifier.width(80.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Spacer(Modifier.width(8.dp))
                            Switch(trackUsage, onCheckedChange = { v -> trackUsage = v })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    InfoCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("服役状态", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                            Text(if (inService) "在役" else "退役", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (inService) Green else MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Switch(inService, onCheckedChange = { inService = it })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    InfoCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("期限信息", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                            Switch(hasWarranty, onCheckedChange = { v -> hasWarranty = v })
                        }
                        if (hasWarranty) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { picker = PickerKind.WARRANTY }) {
                                Text("设置保修/保质期", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text(warrantyEndDate?.let { dayFmt(it) } ?: "请选择", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    InfoCard {
                        Text("额外信息", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { channelPicker = true }) {
                            Text("购买渠道", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(channelName(channels, channelId) ?: "请选择", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { locationPicker = true }) {
                            Text("存放位置", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(locationName(locations, locationId) ?: "请选择", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text("  ›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                item {
                    InfoCard {
                        Text("备注", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(8.dp))
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it },
                            modifier = Modifier.fillMaxWidth().height(80.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                            decorationBox = { inner ->
                                if (note.isEmpty()) Text("请输入备注信息", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                inner()
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (assetId != null) {
                    item {
                        InfoCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("成本明细", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                Text("添加 >", fontSize = 12.sp, color = Blue, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { addCostOpen = true })
                            }
                            Spacer(Modifier.height(8.dp))
                            if (costs.isEmpty()) {
                                Text("暂无附加收支", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                costs.forEach { c ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${if (c.type == "ADD") "附加支出" else "附加收入"}",
                                            fontSize = 12.sp, color = if (c.type == "ADD") Red else Green,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text("¥${"%.2f".format(c.amount)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Spacer(Modifier.width(8.dp))
                                        Text(shortDay(c.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                }
            }
        }
    }

    // 底部保存按钮
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Button(
            onClick = {
                val price = priceText.toDoubleOrNull() ?: 0.0
                if (title.isBlank() || price <= 0.0) {
                    Toast.makeText(ctx, "请填写名称和价格", Toast.LENGTH_SHORT).show(); return@Button
                }
                val now = System.currentTimeMillis()
                val a = Asset(
                    id = existing?.id ?: 0,
                    title = title.trim(),
                    price = price,
                    purchaseDate = purchaseDate,
                    imageUri = existing?.imageUri,
                    categoryId = categoryId,
                    iconKey = existing?.iconKey,
                    locationId = locationId,
                    channelId = channelId,
                    pricingMode = pricingMode,
                    manualDailyPrice = dailyPriceText.toDoubleOrNull(),
                    expectedRetireDate = expectedRetireDate,
                    trackUsage = trackUsage,
                    usageCount = usageCountText.toIntOrNull() ?: 0,
                    inService = inService,
                    hasWarranty = hasWarranty,
                    warrantyEndDate = warrantyEndDate,
                    note = note.trim().ifEmpty { null },
                    favorite = existing?.favorite ?: false,
                    retiredDate = existing?.retiredDate,
                    childOfId = existing?.childOfId,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
                if (existing == null) vm.addAsset(a) else vm.updateAsset(a)
                onSaved()
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp).height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Blue)
        ) { Text("保存", fontWeight = FontWeight.Bold) }
    }

    // 日期选择器
    when (val p = picker) {
        PickerKind.PURCHASE -> { DatePickerField(ctx, purchaseDate) { picker = null; purchaseDate = it } }
        PickerKind.RETIRE -> { DatePickerField(ctx, expectedRetireDate ?: System.currentTimeMillis()) { picker = null; expectedRetireDate = it } }
        PickerKind.WARRANTY -> { DatePickerField(ctx, warrantyEndDate ?: System.currentTimeMillis()) { picker = null; warrantyEndDate = it } }
        null -> Unit
    }

    // 分类选择
    if (categoryPicker) {
        ModalBottomSheet(onDismissRequest = { categoryPicker = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("选择分类", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                categories.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { categoryId = c.id; categoryPicker = false }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(colorOf(c.color)))
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    // 位置选择
    if (locationPicker) {
        PickerListSheet(
            title = "选择位置",
            items = locations.map { it.id to it.name },
            selectedId = locationId,
            onPick = { locationId = it; locationPicker = false },
            onDismiss = { locationPicker = false },
            onAddNew = { name -> vm.addLocation(name) }
        )
    }
    // 渠道选择
    if (channelPicker) {
        PickerListSheet(
            title = "选择渠道",
            items = channels.map { it.id to it.name },
            selectedId = channelId,
            onPick = { channelId = it; channelPicker = false },
            onDismiss = { channelPicker = false },
            onAddNew = { name -> vm.addChannel(name) }
        )
    }

    // 附加收支对话框
    if (addCostOpen && assetId != null) {
        AddCostDialog(
            onDismiss = { addCostOpen = false },
            onAdd = { type, amount, desc ->
                vm.addAssetCost(AssetCost(assetId = assetId, type = type, amount = amount, description = desc))
                addCostOpen = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickerListSheet(
    title: String,
    items: List<Pair<Long, String>>,
    selectedId: Long?,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit,
    onAddNew: (String) -> Unit
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(8.dp))
            if (items.isEmpty()) {
                Text("暂无数据，去添加", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items.forEach { (id, name) ->
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(id) }.padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, fontSize = 14.sp, fontWeight = if (selectedId == id) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        color = if (selectedId == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    if (selectedId == id) Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface),
                    decorationBox = { inner ->
                        if (newName.isEmpty()) Text("新增项目", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        inner()
                    }
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onAddNew(newName.trim()); newName = ""
                            Toast.makeText(ctx, "已添加", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text("+") }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AddCostDialog(onDismiss: () -> Unit, onAdd: (String, Double, String?) -> Unit) {
    var costType by remember { mutableStateOf(0) } // 0 ADD 1 SUB
    var amountText by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("附加收支") },
        text = {
            Column {
                Segmented(listOf("附加支出", "附加收入"), costType, onSelect = { costType = it })
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    decorationBox = { inner ->
                        if (amountText.isEmpty()) Text("金额", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        inner()
                    }
                )
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                    decorationBox = { inner ->
                        if (desc.isEmpty()) Text("说明（可选）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        inner()
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountText.toDoubleOrNull() ?: 0.0
                if (amt > 0) onAdd(if (costType == 0) "ADD" else "SUB", amt, desc.trim().ifEmpty { null })
            }) { Text("添加", color = Blue) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

private enum class PickerKind { PURCHASE, RETIRE, WARRANTY }

private fun pricingModeIndex(mode: String) = when (mode) {
    "DAILY" -> 1
    "CIRCULATE" -> 2
    else -> 0
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Box(
        Modifier.size(width = 40.dp, height = 22.dp).clip(RoundedCornerShape(999.dp))
            .background(if (checked) Blue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            .clickable { onCheckedChange(!checked) },
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(Modifier.padding(2.dp).size(18.dp).clip(CircleShape).background(Color.White))
    }
}

// ============== 4. 快捷添加 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssetQuickAddScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onOpenDetailEdit: () -> Unit
) {
    val ctx = LocalContext.current
    val categories by vm.assetCategories.collectAsStateWithLifecycle()
    val locations by vm.locations.collectAsStateWithLifecycle()
    val channels by vm.channels.collectAsStateWithLifecycle()
    var title by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var purchaseDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var locationId by remember { mutableStateOf<Long?>(null) }
    var channelId by remember { mutableStateOf<Long?>(null) }
    var picker by remember { mutableStateOf<PickerKind?>(null) }
    var categoryPicker by remember { mutableStateOf(false) }
    var locationPicker by remember { mutableStateOf(false) }
    var channelPicker by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("快捷添加", onBack)
        Column(Modifier.padding(horizontal = 16.dp)) {
            // 基本信息（直接显示，不显示"更多添加方式"折叠）
            InfoCard {
                Text("基本信息", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(10.dp))
                QuickField("名称", title, "请输入资产名称") { title = it }
                Spacer(Modifier.height(8.dp))
                QuickFieldPrice(priceText) { priceText = it.filter { c -> c.isDigit() || c == '.' } }
                Spacer(Modifier.height(8.dp))
                DateRow("购买日期", purchaseDate) { picker = PickerKind.PURCHASE }
            }
            Spacer(Modifier.height(10.dp))
            // 可选补充 2x2
            InfoCard {
                Text("可选补充", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        PickField("选择分类", categoryName(categories, categoryId) ?: "请选择") { categoryPicker = true }
                    }
                    Box(Modifier.weight(1f)) {
                        PickField("选择图标", "请选择") {
                            Toast.makeText(ctx, "图标选择：开发中", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.weight(1f)) {
                        PickField("存放位置", locationName(locations, locationId) ?: "请选择") { locationPicker = true }
                    }
                    Box(Modifier.weight(1f)) {
                        PickField("购买渠道", channelName(channels, channelId) ?: "请选择") { channelPicker = true }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (title.isBlank() || price <= 0) {
                        Toast.makeText(ctx, "请填写名称和价格", Toast.LENGTH_SHORT).show(); return@Button
                    }
                    vm.addAsset(
                        Asset(
                            title = title.trim(),
                            price = price,
                            purchaseDate = purchaseDate,
                            categoryId = categoryId,
                            locationId = locationId,
                            channelId = channelId,
                            pricingMode = "DAILY"
                        )
                    )
                    onSaved()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("添加", fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(20.dp))
        }
    }

    when (val p = picker) {
        PickerKind.PURCHASE -> DatePickerField(ctx, purchaseDate) { picker = null; purchaseDate = it }
        else -> Unit
    }
    if (categoryPicker) {
        ModalBottomSheet(onDismissRequest = { categoryPicker = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("选择分类", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(8.dp))
                categories.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { categoryId = c.id; categoryPicker = false }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(colorOf(c.color)))
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (locationPicker) {
        PickerListSheet(
            title = "选择位置",
            items = locations.map { it.id to it.name },
            selectedId = locationId,
            onPick = { locationId = it; locationPicker = false },
            onDismiss = { locationPicker = false },
            onAddNew = { name -> vm.addLocation(name) }
        )
    }
    if (channelPicker) {
        PickerListSheet(
            title = "选择渠道",
            items = channels.map { it.id to it.name },
            selectedId = channelId,
            onPick = { channelId = it; channelPicker = false },
            onDismiss = { channelPicker = false },
            onAddNew = { name -> vm.addChannel(name) }
        )
    }
}

@Composable
private fun AddWayColumn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    vip: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(4.dp)) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.TopEnd) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(28.dp).align(Alignment.Center))
            if (vip) {
                Box(
                    Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(Amber),
                    contentAlignment = Alignment.Center
                ) {
                    Text("VIP", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickField(label: String, value: String, placeholder: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                inner()
            }
        )
    }
}

@Composable
private fun QuickFieldPrice(value: String, onChange: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("价格", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(60.dp))
        Text("¥", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("请输入购买价格", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                inner()
            }
        )
    }
}

@Composable
private fun PickField(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(" ›", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ============== 5. 我的（用户中心）==============

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onCategoryManage: () -> Unit,
    onChannelManage: () -> Unit,
    onLocationManage: () -> Unit,
    onBackup: () -> Unit,
    onImport: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("我的", onBack)
        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
            item {
                // 升级卡片
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 14.dp)
                        .clickable { }, /* TODO */
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Amber.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("VIP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Amber)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("升级付费版本", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text("解锁更多高级功能", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(14.dp))
            }
            item {
                Text("资产", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(14.dp)
                ) {
                    ProfileGridItem(LineIcons.Grid, "分类管理") { onCategoryManage() }
                    ProfileGridItem(LineIcons.Tag, "渠道管理") { onChannelManage() }
                    ProfileGridItem(LineIcons.Pin, "位置管理") { onLocationManage() }
                }
                Spacer(Modifier.height(14.dp))
            }
            item {
                Text("数据管理", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surface).padding(14.dp)
                ) {
                    ProfileGridItem(LineIcons.Calendar, "备份中心") { onBackup() }
                    ProfileGridItem(LineIcons.Upload, "导入与导出") { onImport() }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ProfileGridItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ============== 6. 通用文本管理页（分类/渠道/位置）==============

@Composable
fun ManageListScreen(
    title: String,
    items: List<Pair<Long, String>>,
    onAdd: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(title, onBack)
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 11.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
                    decorationBox = { inner ->
                        if (newName.isEmpty()) Text("新增项目", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        inner()
                    }
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (newName.isNotBlank()) { onAdd(newName.trim()); newName = "" }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text("+", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(12.dp))
            if (items.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    Text("暂无项目", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { (id, name) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(name, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDelete(id) }) {
                                Icon(LineIcons.Trash, "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
