package com.idealhome.app.ui.add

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idealhome.app.data.Category
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.ui.components.LineIcons
import com.idealhome.app.ui.theme.Amber
import com.idealhome.app.ui.theme.Blue
import com.idealhome.app.ui.theme.BlueBg
import com.idealhome.app.ui.theme.Green
import com.idealhome.app.ui.theme.Red
import com.idealhome.app.ui.theme.colorOf
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AddKind { EXPENSE, TASK, TIMER }

@Composable
fun AddSheets(
    kind: AddKind?,
    vm: com.idealhome.app.vm.AppViewModel? = null,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Event) -> Unit,
    onShowStats: (() -> Unit)? = null
) {
    when (kind) {
        AddKind.EXPENSE -> ExpenseSheet(vm, categories, onDismiss, onSave, onShowStats)
        AddKind.TASK -> TaskSheet(onDismiss, onSave)
        AddKind.TIMER -> TimerSheet(onDismiss, onSave)
        null -> Unit
    }
}

private fun now() = System.currentTimeMillis()
private fun dayFmt(ms: Long) = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(ms))

// ============== v0.7.0 记账主页（按截图1全屏页面）==============

@Composable
private fun ExpenseSheet(
    vm: com.idealhome.app.vm.AppViewModel?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Event) -> Unit,
    onShowStats: (() -> Unit)? = null
) {
    var kind by remember { mutableStateOf(0) } // 0 支出 1 收入 2 转账
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedTopId by remember { mutableStateOf<Long?>(null) }
    var selectedChildId by remember { mutableStateOf<Long?>(null) }
    var transferNote by remember { mutableStateOf("") }
    var time by remember { mutableStateOf(now()) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showScenePicker by remember { mutableStateOf(false) }
    // 账本：优先读 VM（可在记账页增删），否则回退到默认场景
    val scenes = vm?.scenes?.collectAsStateWithLifecycle()?.value
        ?: com.idealhome.app.data.DefaultData.SCENES
    val currentScene = vm?.scene?.collectAsStateWithLifecycle()?.value ?: scenes.firstOrNull() ?: "默认"
    var scene by remember(currentScene) { mutableStateOf(currentScene) }
    val ctx = androidx.compose.ui.platform.LocalContext.current

    val scope = when (kind) {
        0 -> "expense"
        1 -> "income"
        else -> "all"
    }
    // 一级分类（parentId == 0），排除「其他」，最多3行×5列=15个
    val topCategories = remember(categories, kind) {
        categories.filter { it.parentId == 0L && (it.typeScope == scope || it.typeScope == "all") && it.name != "其他" }
            .sortedBy { it.sortOrder }
            .take(15)
    }
    // 选中一级下的二级分类
    val childCategories = remember(categories, selectedTopId) {
        if (selectedTopId != null) categories.filter { it.parentId == selectedTopId }
            .sortedBy { it.sortOrder } else emptyList()
    }
    val amount = amountText.toDoubleOrNull() ?: 0.0
    val moneyColor = when (kind) {
        0 -> Red
        1 -> Green
        else -> Blue
    }
    // 选中的最终分类（用于保存）
    val finalCatId = selectedChildId ?: selectedTopId
    val finalCatName = categories.firstOrNull { it.id == finalCatId }?.name
        ?: if (kind == 2) "转账" else ""

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize()) {
                // 顶栏：返回 + 三段 + 齿轮
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(LineIcons.Arrow, "返回", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Spacer(Modifier.weight(1f))
                    Segmented(listOf("支出", "收入", "转账"), kind, onSelect = { i ->
                        kind = i; selectedTopId = null; selectedChildId = null
                    })
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { onShowStats?.invoke() }) {
                        Icon(LineIcons.Chart, "统计", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }

                // 主内容区
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    // 分类网格
                    CategoryGrid(
                        categories = topCategories,
                        selectedId = selectedTopId,
                        onPick = { id ->
                            if (selectedTopId == id) selectedTopId = null else { selectedTopId = id; selectedChildId = null }
                        },
                        childCategories = childCategories,
                        selectedChildId = selectedChildId,
                        onPickChild = { id -> selectedChildId = if (selectedChildId == id) null else id }
                    )
                    Spacer(Modifier.height(12.dp))
                    // 备注行
                    NoteInputRow(note = note, onChange = { note = it }, hint = "点击输入备注或分类名")
                    Spacer(Modifier.height(12.dp))
                    // 金额大字段（顶部固定显示）
                    AmountBigRow(amount = amount, color = moneyColor, kind = kind)
                    Spacer(Modifier.height(14.dp))
                    // chips 行（模板 / 时间 / 场景）
                    ChipsRow(
                        scene = scene, onPickTime = { showTimePicker = true },
                        onPickScene = { showScenePicker = true },
                        onPickTemplate = {
                            android.widget.Toast.makeText(ctx, "模板：开发中", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        time = time
                    )
                    Spacer(Modifier.height(20.dp))
                }

                // 自定义数字键盘
                NumericKeyboard(
                    value = amountText,
                    onValueChange = { v ->
                        amountText = v.filter { c -> c.isDigit() || c == '.' }
                    },
                    onSave = {
                        if (kind == 2) {
                            if (amount > 0) {
                                onSave(
                                    Event(
                                        type = EventType.TRANSFER,
                                        title = transferNote.trim().ifEmpty { "转账" },
                                        amount = amount,
                                        startTime = time,
                                        source = "manual"
                                    )
                                )
                                onDismiss()
                            }
                        } else {
                            val cat = categories.firstOrNull { it.id == finalCatId }
                            if (amount > 0 && cat != null) {
                                onSave(
                                    Event(
                                        type = if (kind == 0) EventType.EXPENSE else EventType.INCOME,
                                        title = cat.name,
                                        startTime = time,
                                        categoryId = cat.id,
                                        amount = if (kind == 0) -amount else amount,
                                        note = note.trim().ifEmpty { null },
                                        source = "manual"
                                    )
                                )
                            }
                        }
                    },
                    onSaveAndContinue = {
                        // "再记"：保存当前并清空继续
                        if (kind == 2) {
                            if (amount > 0) {
                                onSave(
                                    Event(
                                        type = EventType.TRANSFER,
                                        title = transferNote.trim().ifEmpty { "转账" },
                                        amount = amount, startTime = time, source = "manual"
                                    )
                                )
                                amountText = ""; transferNote = ""
                            }
                        } else {
                            val cat = categories.firstOrNull { it.id == finalCatId }
                            if (amount > 0 && cat != null) {
                                onSave(
                                    Event(
                                        type = if (kind == 0) EventType.EXPENSE else EventType.INCOME,
                                        title = cat.name, startTime = time, categoryId = cat.id,
                                        amount = if (kind == 0) -amount else amount,
                                        note = note.trim().ifEmpty { null },
                                        source = "manual"
                                    )
                                )
                                amountText = ""
                            }
                        }
                    },
                    enabled = amount > 0 && (kind == 2 || finalCatId != null),
                    kind = kind
                )
            }
        }
    }

    // 时间选择
    if (showTimePicker) {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = time }
        android.app.DatePickerDialog(
            ctx,
            { _, y, m, d ->
                val t = android.app.TimePickerDialog(
                    ctx,
                    { _, hh, mm ->
                        val c = java.util.Calendar.getInstance().apply { set(y, m, d, hh, mm) }
                        time = c.timeInMillis
                        showTimePicker = false
                    },
                    cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE), true
                )
                t.show()
            },
            cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH), cal.get(java.util.Calendar.DAY_OF_MONTH)
        ).show()
        showTimePicker = false
    }

    // 场景选择（账本管理：可切换 / 添加 / 删除）
    if (showScenePicker) {
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(onDismissRequest = { showScenePicker = false }) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text("账本管理", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("按居住/工作/出行区分账本，可增删", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                scenes.forEach { s ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            scene = s
                            vm?.setScene(s)
                            showScenePicker = false
                        }.padding(vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s, fontSize = 14.sp,
                            fontWeight = if (s == scene) FontWeight.Bold else FontWeight.Medium,
                            color = if (s == scene) Blue else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (s == scene) Text("✓", color = Blue, fontSize = 14.sp, modifier = Modifier.padding(end = 4.dp))
                        // 删除按钮（最后一个账本不能删）
                        if (vm != null && scenes.size > 1) {
                            Text(
                                "✕",
                                fontSize = 14.sp, color = MaterialTheme.colorScheme.error,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        vm.removeScene(s)
                                        if (s == scene) scene = vm.scenes.value.firstOrNull() ?: scene
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (vm != null) {
                    var newName by remember { mutableStateOf("") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 9.dp),
                            textStyle = MaterialTheme.typography.bodyMedium,
                            decorationBox = { inner -> if (newName.isEmpty()) Text("新账本名，如：旅行", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)); inner() }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "添加", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = Blue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Blue.copy(alpha = 0.12f))
                                .clickable {
                                    if (newName.isNotBlank()) {
                                        vm.addScene(newName.trim())
                                        scene = newName.trim()
                                        newName = ""
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

/** 分类网格（一级 + 选中后二级） */
@Composable
private fun CategoryGrid(
    categories: List<Category>,
    selectedId: Long?,
    onPick: (Long) -> Unit,
    childCategories: List<Category>,
    selectedChildId: Long?,
    onPickChild: (Long) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(vertical = 12.dp)
    ) {
        // 一级 5 列网格
        categories.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                row.forEach { c ->
                    CategoryCell(
                        name = c.name,
                        color = colorOf(c.color),
                        selected = selectedId == c.id,
                        onClick = { onPick(c.id) }
                    )
                }
            }
        }
        // 二级
        if (childCategories.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround) {
                childCategories.take(5).forEach { c ->
                    SubCategoryCell(name = c.name, color = colorOf(c.color),
                        selected = selectedChildId == c.id,
                        onClick = { onPickChild(c.id) })
                }
            }
        }
    }
}

@Composable
private fun CategoryCell(name: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.padding(vertical = 6.dp, horizontal = 2.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape)
                .background(if (selected) color else color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(name.first().toString(),
                color = if (selected) Color.White else color,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        Text(name, fontSize = 10.5.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1)
    }
}

@Composable
private fun SubCategoryCell(name: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.padding(vertical = 4.dp, horizontal = 2.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(if (selected) color else color.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(name.first().toString(),
                color = if (selected) Color.White else color,
                fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(2.dp))
        Text(name, fontSize = 9.5.sp, color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1)
    }
}

@Composable
private fun NoteInputRow(note: String, onChange: (String) -> Unit, hint: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = note,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface),
            decorationBox = { inner ->
                if (note.isEmpty()) Text(hint, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                inner()
            }
        )
    }
}

@Composable
private fun AmountBigRow(amount: Double, color: Color, kind: Int) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        val sign = when (kind) { 0 -> "¥"; 1 -> "+¥"; else -> "¥→" }
        Text(
            if (amount > 0) "$sign${"%.2f".format(amount)}" else "${sign}0.00",
            fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = color
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipsRow(
    scene: String,
    onPickTime: () -> Unit,
    onPickScene: () -> Unit,
    onPickTemplate: () -> Unit,
    time: Long
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChipBox("♡ 模板", Amber, onClick = onPickTemplate)
        ChipBox("今天 ${SimpleDateFormat("M月d日 HH:mm", Locale.CHINA).format(Date(time))}", Blue, onClick = onPickTime)
        ChipBox("📍 $scene", MaterialTheme.colorScheme.primary, onClick = onPickScene)
    }
}

@Composable
private fun ChipBox(text: String, tint: Color, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.12f)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = tint, maxLines = 1)
    }
}

/** 自定义数字键盘（按截图1） */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NumericKeyboard(
    value: String,
    onValueChange: (String) -> Unit,
    onSave: () -> Unit,
    onSaveAndContinue: () -> Unit,
    enabled: Boolean,
    kind: Int
) {
    fun append(c: String) { onValueChange(value + c) }
    fun del() { if (value.isNotEmpty()) onValueChange(value.dropLast(1)) }
    @Composable
    fun androidx.compose.foundation.layout.RowScope.key(
        label: String,
        bg: Color = MaterialTheme.colorScheme.surface,
        onClick: () -> Unit
    ) {
        Box(
            Modifier.weight(1f).height(56.dp)
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(12.dp)).background(bg)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }

    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 6.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            key("1", onClick = { append("1") })
            key("2", onClick = { append("2") })
            key("3", onClick = { append("3") })
            key("⌫", bg = MaterialTheme.colorScheme.surfaceVariant, onClick = { del() })
        }
        Row(Modifier.fillMaxWidth()) {
            key("4", onClick = { append("4") })
            key("5", onClick = { append("5") })
            key("6", onClick = { append("6") })
            key("+", bg = MaterialTheme.colorScheme.surfaceVariant, onClick = { append("+") })
        }
        Row(Modifier.fillMaxWidth()) {
            key("7", onClick = { append("7") })
            key("8", onClick = { append("8") })
            key("9", onClick = { append("9") })
            key("-", bg = MaterialTheme.colorScheme.surfaceVariant, onClick = { append("-") })
        }
        Row(Modifier.fillMaxWidth()) {
            key("再记", bg = MaterialTheme.colorScheme.surfaceVariant, onClick = { onSaveAndContinue() })
            key("0", onClick = { append("0") })
            key(".", onClick = { if (!value.contains(".")) append(".") })
            key(
                if (kind == 2) "转账" else "保存",
                bg = if (enabled) Amber else Amber.copy(alpha = 0.4f),
                onClick = { onSave() }
            )
        }
    }
}

@Composable
private fun Segmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp)
    ) {
        options.forEachIndexed { i, o ->
            val active = i == selectedIndex
            Box(
                Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(i) }.padding(horizontal = 22.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    o, fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ============== 待办 / 计时 ==============

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskSheet(
    onDismiss: () -> Unit,
    onSave: (Event) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueIdx by remember { mutableStateOf(0) }
    val dueOptions = remember {
        val zone = ZoneId.systemDefault()
        listOf(
            "今天" to LocalDateTime.of(LocalDate.now(), LocalTime.of(23, 59)),
            "明天" to LocalDateTime.of(LocalDate.now().plusDays(1), LocalTime.of(23, 59)),
            "3 天后" to LocalDateTime.of(LocalDate.now().plusDays(3), LocalTime.of(23, 59))
        ).map { (l, t) -> l to t.atZone(zone).toInstant().toEpochMilli() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 34.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("添加待办", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(LineIcons.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(12.dp))
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                decorationBox = { inner ->
                    if (title.isEmpty()) Text("要做什么？", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    inner()
                }
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dueOptions.forEachIndexed { i, (label, _) ->
                    val sel = dueIdx == i
                    Text(
                        label,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (sel) Blue else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { dueIdx = i }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                        color = if (sel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        Event(
                            type = EventType.TASK,
                            title = title.trim(),
                            startTime = now(),
                            endTime = dueOptions[dueIdx].second,
                            status = "active",
                            source = "manual"
                        )
                    )
                    onDismiss()
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("保存", fontWeight = FontWeight.Bold) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimerSheet(
    onDismiss: () -> Unit,
    onSave: (Event) -> Unit
) {
    var title by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 34.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("开始计时", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(LineIcons.Close, "关闭", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(Modifier.height(12.dp))
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                textStyle = MaterialTheme.typography.bodyLarge,
                decorationBox = { inner ->
                    if (title.isEmpty()) Text("在做什么？（如：写小说）", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    inner()
                }
            )
            Spacer(Modifier.height(12.dp))
            Text("开始后随时点击时间线上的记录即可停止计时", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    onSave(
                        Event(
                            type = EventType.TIME_RECORD,
                            title = title.trim().ifEmpty { "未命名计时" },
                            startTime = now(),
                            endTime = null,
                            source = "manual"
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) { Text("开始", fontWeight = FontWeight.Bold) }
        }
    }
}
