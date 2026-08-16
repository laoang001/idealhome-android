package com.idealhome.app.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.idealhome.app.data.AppDatabase
import com.idealhome.app.data.Asset
import com.idealhome.app.data.AssetCategory
import com.idealhome.app.data.AssetCost
import com.idealhome.app.data.Category
import com.idealhome.app.data.Channel
import com.idealhome.app.data.Countdown
import com.idealhome.app.data.DefaultData
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import com.idealhome.app.data.Habit
import com.idealhome.app.data.HabitLog
import com.idealhome.app.data.Location
import com.idealhome.app.data.PreferenceStore
import com.idealhome.app.data.WebDavConfig
import com.idealhome.app.ai.IntentRouter
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    val prefs = PreferenceStore(app)
    private val client = OkHttpClient()

    // ---- 分类 ----
    val categories: StateFlow<List<Category>> =
        db.categoryDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---- 今日事件 ----
    private val todayFrom = MutableStateFlow(dayStartMillis())
    private val todayTo = MutableStateFlow(dayEndMillis())

    val todayEvents: StateFlow<List<Event>> =
        combine(todayFrom, todayTo) { f, t -> db.eventDao().observeByRange(f, t) }
            .flatMapLatest { it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentEvents: StateFlow<List<Event>> =
        db.eventDao().observeRecent()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteEvents: StateFlow<List<Event>> =
        db.eventDao().observeNotes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---- 习惯 / 倒数日 ----
    val habits: StateFlow<List<Habit>> =
        db.habitDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val countdowns: StateFlow<List<Countdown>> =
        db.countdownDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun logDates(habitId: Long): Flow<List<String>> = db.habitDao().logDates(habitId)

    // ---- 记物（独立表） ----
    val assets: StateFlow<List<Asset>> =
        db.assetDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assetCategories: StateFlow<List<AssetCategory>> =
        db.assetCategoryDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val locations: StateFlow<List<Location>> =
        db.locationDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val channels: StateFlow<List<Channel>> =
        db.channelDao().observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun assetCosts(assetId: Long): Flow<List<AssetCost>> = db.assetCostDao().observeByAsset(assetId)

    init {
        viewModelScope.launch {
            seedExpenseCategoriesIfEmpty().join()
            // 兼容旧版：补一些时间/物品分类（一级）
            if (db.categoryDao().count() < 8) {
                DefaultData.CATEGORIES
                    .filter { it.typeScope != "expense" }
                    .forEach { db.categoryDao().insert(it) }
            }
            // 记物预置数据：仅空表时插入
            if (db.assetCategoryDao().observeAll().first().isEmpty()) {
                DefaultData.ASSET_CATEGORIES.forEach { db.assetCategoryDao().insert(it) }
            }
            if (db.locationDao().observeAll().first().isEmpty()) {
                DefaultData.LOCATIONS.forEach { db.locationDao().insert(Location(name = it)) }
            }
            if (db.channelDao().observeAll().first().isEmpty()) {
                DefaultData.CHANNELS.forEach { db.channelDao().insert(Channel(name = it)) }
            }
        }
    }

    /**
     * 重置默认分类（多级）：仅当 categories 表为空时插入
     * 一级分类 16 个 + 餐饮下 7 个二级分类
     */
    fun seedExpenseCategoriesIfEmpty() = viewModelScope.launch {
        if (db.categoryDao().count() == 0) {
            val (tops, children) = DefaultData.expenseTopWithChildren()
            // 先一级
            val parentIds = mutableMapOf<String, Long>()
            tops.forEach { c ->
                val id = db.categoryDao().insert(c)
                parentIds[c.name] = id
            }
            // 再二级（parentId 用新插入的 id）
            children.forEach { (_, list) ->
                list.forEach { child ->
                    val parentName = tops.first { it.id == child.parentId }.name
                    db.categoryDao().insert(child.copy(parentId = parentIds[parentName] ?: child.parentId))
                }
            }
        }
    }

    fun refreshToday() {
        todayFrom.value = dayStartMillis()
        todayTo.value = dayEndMillis()
    }

    // ---- 记账：场景/账本（首页切换 + 记账页增删管理）----
    private val _scenes = kotlinx.coroutines.flow.MutableStateFlow(com.idealhome.app.data.DefaultData.SCENES)
    /** 全部账本（含用户自增的）。第一个为默认账本。 */
    val scenes: StateFlow<List<String>> = _scenes
    private val _scene = MutableStateFlow(com.idealhome.app.data.DefaultData.SCENES.first())
    val scene: StateFlow<String> = _scene
    fun setScene(s: String) {
        if (_scenes.value.contains(s)) _scene.value = s
    }
    /** 添加账本（同名忽略），并切换到新账本 */
    fun addScene(name: String) {
        val n = name.trim()
        if (n.isEmpty() || _scenes.value.contains(n)) return
        _scenes.value = _scenes.value + n
        _scene.value = n
    }
    /** 删除账本（至少保留 1 个） */
    fun removeScene(name: String) {
        if (_scenes.value.size <= 1) return
        val remain = _scenes.value.filter { it != name }
        _scenes.value = remain
        if (_scene.value == name) _scene.value = remain.first()
    }

    /** 今日概览 (timeMin, expense, todoDone, todoTotal) — 供首页v4三卡片使用 */
    fun todaySummary(): Triple<Int, Double, Pair<Int, Int>> {
        val evts = todayEvents.value
        // 时间记录：已结束的计时，累加分钟
        val timeMin = evts.filter { it.type == EventType.TIME_RECORD && it.endTime != null && it.startTime != null }
            .sumOf { ((it.endTime!! - it.startTime!!) / 60000).toInt() }
        // 进行中的计时
        val ongoing = evts.firstOrNull { it.type == EventType.TIME_RECORD && it.endTime == null }
        if (ongoing != null && ongoing.startTime != null) {
            // will add ongoing minutes in the caller via Compose state
        }
        // 支出
        val expense = evts.filter { it.type == EventType.EXPENSE }.sumOf { -(it.amount ?: 0.0) }
        // 待办
        val todos = evts.filter { it.type == EventType.TASK }
        val done = todos.count { it.status == "done" }
        return Triple(timeMin, expense, Pair(done, todos.size))
    }

    /** 本月收支结余 (expense, income, balance) */
    suspend fun monthSummary(): Triple<Double, Double, Double> {
        val zone = ZoneId.systemDefault()
        val monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val ms = recentEvents.value.filter { (it.startTime ?: 0) in monthStart until monthEnd }
        val exp = ms.filter { it.type == EventType.EXPENSE }.sumOf { -(it.amount ?: 0.0) }
        val inc = ms.filter { it.type == EventType.INCOME }.sumOf { it.amount ?: 0.0 }
        return Triple(exp, inc, inc - exp)
    }

    /** 近 N 天账单（含今天，按时间倒序） */
    fun lastDays(days: Int): List<Event> {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().minusDays((days - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        return recentEvents.value
            .filter { it.type == EventType.EXPENSE || it.type == EventType.INCOME || it.type == EventType.TRANSFER }
            .filter { (it.startTime ?: 0) >= start }
            .sortedByDescending { it.startTime ?: 0L }
    }

    // ---- Event CRUD ----
    fun addEvent(e: Event) = viewModelScope.launch { db.eventDao().insert(e) }

    /** AI 写入事件：若开启新计时（TIME_RECORD 且 endTime=null），先停掉已有进行中的计时再插入，
     *  避免手动+AI 混用时产生两条 endTime=null 的孤儿记录。applyAiAction 与 AiSheet 共用此入口。 */
    fun addAiEvent(ev: Event) {
        if (ev.type == EventType.TIME_RECORD && ev.endTime == null) {
            viewModelScope.launch {
                val zone = ZoneId.systemDefault()
                val dayStart = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
                val ongoing = todayEvents.value.firstOrNull {
                    it.type == EventType.TIME_RECORD && it.endTime == null && (it.startTime ?: 0) >= dayStart
                }
                if (ongoing != null) {
                    db.eventDao().update(
                        ongoing.copy(endTime = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
                    )
                }
                db.eventDao().insert(ev)
            }
        } else {
            addEvent(ev)
        }
    }

    fun deleteEvent(e: Event) = viewModelScope.launch { db.eventDao().delete(e) }

    fun toggleDone(e: Event) = viewModelScope.launch {
        val st = if (e.status == "done") "active" else "done"
        db.eventDao().setStatus(e.id, st, System.currentTimeMillis())
    }

    fun stopTime(e: Event) = viewModelScope.launch {
        db.eventDao().update(
            e.copy(endTime = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        )
    }

    /** 启动一个新的进行中计时器（endTime=null） */
    fun startTimer(title: String = "计时") = viewModelScope.launch {
        db.eventDao().insert(
            Event(
                type = EventType.TIME_RECORD,
                title = title,
                startTime = System.currentTimeMillis(),
                endTime = null,
                source = "manual"
            )
        )
    }

    /** 停止当前进行中的计时器（今天的最近一个） */
    fun stopActiveTimer() = viewModelScope.launch {
        val zone = ZoneId.systemDefault()
        val dayStart = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val ongoing = todayEvents.value.firstOrNull {
            it.type == EventType.TIME_RECORD && it.endTime == null && (it.startTime ?: 0) >= dayStart
        }
        ongoing?.let { stopTime(it) }
    }

    /** 手动补录一段已结束的计时（按时间段：开始时间 → 结束时间） */
    fun addManualTime(title: String, startMs: Long, endMs: Long) = viewModelScope.launch {
        if (endMs <= startMs) return@launch
        db.eventDao().insert(
            Event(
                type = EventType.TIME_RECORD,
                title = title.ifBlank { "手动计时" },
                startTime = startMs,
                endTime = endMs,
                source = "manual"
            )
        )
    }

    fun updateEvent(e: Event) = viewModelScope.launch {
        db.eventDao().update(e.copy(updatedAt = System.currentTimeMillis()))
    }

    // ---- 语音状态（FAB 长按 + AI 面板麦克风共享）----
    sealed class VoiceState {
        object Idle : VoiceState()
        object Listening : VoiceState()
        data class Partial(val text: String) : VoiceState()
        data class Result(val text: String) : VoiceState()
        data class Error(val msg: String) : VoiceState()
    }

    private val _voiceState = kotlinx.coroutines.flow.MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: kotlinx.coroutines.flow.StateFlow<VoiceState> = _voiceState
    private var xunfei: com.idealhome.app.voice.XunfeiIat? = null

    fun startVoice() {
        if (xunfei == null) {
            xunfei = com.idealhome.app.voice.XunfeiIat(
                "6c304a9b", "8768e47adfadc193819adcf487dc8cec",
                "MzVhMjgyMmEzYTZlYzI0MDJkZmQ2OTlh"
            ).apply {
                onPartial = { _voiceState.value = VoiceState.Partial(it) }
                onResult = { s ->
                    // 改为只设置 Result 状态；具体写入由 UI 层（AI 面板的 autoSent /
                    // 按住说话的语音处理）走 IntentRouter.route 后再写入对应模块。
                    _voiceState.value = VoiceState.Result(s)
                }
                onError = { _voiceState.value = VoiceState.Error(it) }
            }
        }
        _voiceState.value = VoiceState.Listening
        xunfei!!.start()
    }

    fun stopVoice() {
        xunfei?.stop()
        _voiceState.value = VoiceState.Idle
    }

    /**
     * 把语音识别（或任意自然语言文本）解析成动作并直接执行写入操作。
     * 用于按住说话松开后自动 AI 分析的场景。
     * Navigate/Query 由 UI 层处理，写操作由 VM 完成。
     */
    fun applyAiAction(action: com.idealhome.app.ai.AiAction) {
        when (action) {
            is com.idealhome.app.ai.AiAction.Insert -> {
                val ev = if (action.categoryName != null) {
                    val id = categoryIdByName(action.categoryName)
                    action.event.copy(categoryId = id)
                } else action.event
                addAiEvent(ev)
            }
            is com.idealhome.app.ai.AiAction.AddHabit -> addHabit(action.title)
            is com.idealhome.app.ai.AiAction.AddGoal -> addEvent(
                Event(type = com.idealhome.app.data.EventType.GOAL, title = action.title, startTime = System.currentTimeMillis())
            )
            is com.idealhome.app.ai.AiAction.AddCountdown -> addCountdown(action.title, action.targetDate, false)
            is com.idealhome.app.ai.AiAction.AddAsset -> addAsset(
                com.idealhome.app.data.Asset(
                    title = action.title, price = action.price,
                    purchaseDate = System.currentTimeMillis(), pricingMode = "DAILY"
                )
            )
            is com.idealhome.app.ai.AiAction.SetBudget -> viewModelScope.launch { prefs.setBudget(action.amount) }
            else -> Unit
        }
    }

    // ---- 分类 ----
    fun addCategory(name: String, color: String, typeScope: String, parentId: Long = 0L) = viewModelScope.launch {
        val icon = name.firstOrNull()?.toString() ?: "?"
        val count = kotlinx.coroutines.runBlocking { db.categoryDao().count() }
        db.categoryDao().insert(
            Category(name = name, icon = icon, color = color, typeScope = typeScope, parentId = parentId, sortOrder = count)
        )
    }

    fun deleteCategory(c: Category) = viewModelScope.launch {
        db.categoryDao().clearCategoryRef(c.id)
        db.categoryDao().delete(c)
        // 级联删除其下二级分类
        val children = kotlinx.coroutines.runBlocking {
            db.categoryDao().observeChildren(c.id).first()
        }
        children.forEach { child ->
            db.categoryDao().clearCategoryRef(child.id)
            db.categoryDao().delete(child)
        }
    }

    // ---- 习惯 ----
    fun addHabit(title: String) = viewModelScope.launch {
        db.habitDao().insert(Habit(title = title))
    }

    fun deleteHabit(h: Habit) = viewModelScope.launch { db.habitDao().delete(h) }

    fun toggleHabit(h: Habit, date: String) = viewModelScope.launch {
        val existing = db.habitDao().findLog(h.id, date)
        if (existing != null) db.habitDao().removeLog(existing)
        else db.habitDao().addLog(HabitLog(habitId = h.id, date = date))
    }

    // ---- 倒数日 ----
    fun addCountdown(title: String, targetDate: Long, repeatYearly: Boolean) = viewModelScope.launch {
        db.countdownDao().insert(Countdown(title = title, targetDate = targetDate, repeatYearly = repeatYearly))
    }

    fun deleteCountdown(c: Countdown) = viewModelScope.launch { db.countdownDao().delete(c) }

    // ---- 记物 ----
    fun addAsset(a: Asset) = viewModelScope.launch { db.assetDao().insert(a) }
    fun updateAsset(a: Asset) = viewModelScope.launch {
        db.assetDao().update(a.copy(updatedAt = System.currentTimeMillis()))
    }
    fun deleteAsset(a: Asset) = viewModelScope.launch {
        // 级联：先删附加收支
        val costs = kotlinx.coroutines.runBlocking { db.assetCostDao().observeByAsset(a.id).first() }
        costs.forEach { db.assetCostDao().delete(it) }
        db.assetDao().delete(a)
    }
    fun toggleAssetFavorite(a: Asset) = viewModelScope.launch {
        db.assetDao().update(a.copy(favorite = !a.favorite, updatedAt = System.currentTimeMillis()))
    }
    fun retireAsset(a: Asset) = viewModelScope.launch {
        db.assetDao().update(a.copy(inService = false, retiredDate = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
    }
    fun reactivateAsset(a: Asset) = viewModelScope.launch {
        db.assetDao().update(a.copy(inService = true, retiredDate = null, updatedAt = System.currentTimeMillis()))
    }
    fun duplicateAsset(a: Asset) = viewModelScope.launch {
        db.assetDao().insert(a.copy(id = 0, title = a.title + " 副本", favorite = false, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
    }

    // 附加收支
    fun addAssetCost(c: AssetCost) = viewModelScope.launch { db.assetCostDao().insert(c) }
    fun deleteAssetCost(c: AssetCost) = viewModelScope.launch { db.assetCostDao().delete(c) }

    // 物品分类
    fun addAssetCategory(name: String, color: String = "#6366F1", iconKey: String? = null) = viewModelScope.launch {
        db.assetCategoryDao().insert(AssetCategory(name = name, color = color, iconKey = iconKey))
    }
    fun deleteAssetCategory(c: AssetCategory) = viewModelScope.launch {
        // 先解绑引用该分类的资产，避免悬空 categoryId（与收支分类 deleteCategory 的 clearCategoryRef 对齐）
        db.assetCategoryDao().clearAssetRef(c.id)
        db.assetCategoryDao().delete(c)
    }

    // 位置
    fun addLocation(name: String) = viewModelScope.launch { db.locationDao().insert(Location(name = name)) }
    fun deleteLocation(l: Location) = viewModelScope.launch { db.locationDao().delete(l) }

    // 渠道
    fun addChannel(name: String) = viewModelScope.launch { db.channelDao().insert(Channel(name = name)) }
    fun deleteChannel(c: Channel) = viewModelScope.launch { db.channelDao().delete(c) }

    /**
     * 计算单件物品的累计投入 / 当前残值 / 估算净消耗 / 当前均价
     * - 累计投入 = 购买价格 + 附加支出
     * - 估算净消耗 = 累计投入 - 附加收入
     * - 当前残值 = 累计投入 - 已消耗部分
     *   ・DAILY: 当前残值 = 累计投入 - (日均 × 已持有天数)，日均=manualDailyPrice 否则 自动 = price/365
     *   ・CIRCULATE: 当前残值 = 累计投入 × (剩余天数/总天数)
     *   ・NONE: 残值 = 累计投入（不减值）
     * - 当前均价 = 累计投入 / 已持有天数
     */
    suspend fun assetStats(a: Asset): AssetStats {
        val zone = java.time.ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val heldDays = ChronoUnit.DAYS.between(
            java.time.Instant.ofEpochMilli(a.purchaseDate).atZone(zone).toLocalDate(),
            java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        ).coerceAtLeast(1)
        val addSum = db.assetCostDao().sumAdd(a.id)
        val subSum = db.assetCostDao().sumSub(a.id)
        val totalCost = a.price + addSum
        val netCost = totalCost - subSum

        val dailyPrice = when (a.pricingMode) {
            "DAILY" -> a.manualDailyPrice ?: (a.price / 365.0)
            else -> a.manualDailyPrice ?: 0.0
        }
        val residual = when (a.pricingMode) {
            "DAILY" -> (totalCost - dailyPrice * heldDays).coerceAtLeast(0.0)
            "CIRCULATE" -> {
                val expected = a.expectedRetireDate ?: (a.purchaseDate + 365L * 24 * 3600 * 1000)
                val totalDays = ChronoUnit.DAYS.between(
                    java.time.Instant.ofEpochMilli(a.purchaseDate).atZone(zone).toLocalDate(),
                    java.time.Instant.ofEpochMilli(expected).atZone(zone).toLocalDate()
                ).coerceAtLeast(1)
                val remaining = totalDays - heldDays
                if (totalDays <= 0) totalCost else (totalCost * remaining / totalDays).coerceAtLeast(0.0)
            }
            else -> totalCost
        }
        val avgDaily = totalCost / heldDays.coerceAtLeast(1)
        return AssetStats(totalCost, residual, netCost, avgDaily, heldDays, dailyPrice)
    }

    /** 记物总览统计（首页汇总卡） */
    suspend fun assetsSummary(): AssetsSummary {
        val all = assets.value
        val total = all.sumOf { it.price }
        val serviceOnes = all.filter { it.inService }
        val dailySum = serviceOnes.sumOf { a ->
            when (a.pricingMode) {
                "DAILY" -> a.manualDailyPrice ?: (a.price / 365.0)
                else -> 0.0
            }
        }
        val maxDaily = serviceOnes.maxOfOrNull { a ->
            when (a.pricingMode) {
                "DAILY" -> a.manualDailyPrice ?: (a.price / 365.0)
                else -> 0.0
            }
        } ?: 0.0
        val minDaily = serviceOnes.minOfOrNull { a ->
            when (a.pricingMode) {
                "DAILY" -> a.manualDailyPrice ?: (a.price / 365.0)
                else -> 0.0
            }
        } ?: 0.0
        return AssetsSummary(total, dailySum, all.size, serviceOnes.size, maxDaily, minDaily)
    }

    // ---- 番茄钟完成 ----
    fun pomodoroDone(title: String, minutes: Int) = viewModelScope.launch {
        val now = System.currentTimeMillis()
        db.eventDao().insert(
            Event(
                type = com.idealhome.app.data.EventType.TIME_RECORD,
                title = title,
                startTime = now - minutes * 60000L,
                endTime = now,
                source = "manual"
            )
        )
    }

    // ---- AI 统一操作层：真实查询 ----
    private val aiFmt = SimpleDateFormat("M.d HH:mm", Locale.CHINA)

    /** 时间花哪儿了：汇总时间记录 + 待办，返回自然语言 */
    suspend fun analyzeTime(period: String): String {
        val (from, to) = IntentRouter.resolvePeriod(period)
        val evs = recentEvents.value.filter { (it.startTime ?: 0) in from..to }
        val records = evs.filter { it.type == EventType.TIME_RECORD && it.endTime != null }
        val tasks = evs.filter { it.type == EventType.TASK }
        val sb = StringBuilder()
        if (records.isEmpty() && tasks.isEmpty()) {
            return when (period) {
                "今天" -> "今天还没有时间记录和待办。"
                "本周" -> "本周还没有时间记录和待办。"
                "本月" -> "本月还没有时间记录和待办。"
                else -> "这段时间还没有时间记录和待办。"
            }
        }
        if (records.isNotEmpty()) {
            val byTitle = records.groupBy { it.title.ifBlank { "未命名" } }
            val lines = byTitle.map { (title, list) ->
                val totalMin = list.sumOf { ((it.endTime ?: 0) - (it.startTime ?: 0)) / 60000.0 }.toInt()
                "· $title：${totalMin} 分钟"
            }
            val grand = records.sumOf { ((it.endTime ?: 0) - (it.startTime ?: 0)) }.toInt() / 60000
            sb.append("⏱ 时间记录共 ${grand} 分钟：\n").append(lines.joinToString("\n"))
        }
        if (tasks.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.append("\n\n")
            val open = tasks.filter { it.status != "done" }
            sb.append("📋 待办 ${tasks.size} 条（未完成 ${open.size}）")
            open.take(8).forEach { t ->
                val due = t.endTime?.let { aiFmt.format(it) } ?: ""
                sb.append("\n· ${t.title}${if (due.isNotEmpty()) "（${due}）" else ""}")
            }
        }
        return sb.toString()
    }

    /** 钱花哪儿了：汇总支出分类，返回自然语言 */
    suspend fun analyzeExpense(period: String): String {
        val (from, to) = IntentRouter.resolvePeriod(period)
        val exp = recentEvents.value.filter { it.type == EventType.EXPENSE && (it.startTime ?: 0) in from..to }
        if (exp.isEmpty()) {
            return when (period) {
                "今天" -> "今天还没有支出记录。"
                "本月" -> "本月还没有支出记录。"
                else -> "这段时间还没有支出记录。"
            }
        }
        val total = exp.sumOf { -(it.amount ?: 0.0) }
        val cats = categories.value
        val catName = { id: Long? -> cats.firstOrNull { it.id == id }?.name ?: "未分类" }
        val byCat = exp.groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { -(it.amount ?: 0.0) } }
            .entries.sortedByDescending { it.value }
        val top = byCat.take(5).joinToString("\n") { (id, sum) -> "· ${catName(id)}：¥${"%.0f".format(sum)}" }
        val budget = prefs.monthlyBudget.first()
        val over = if (period == "本月" && budget > 0) {
            if (total > budget) "\n\n⚠️ 已超本月预算 ¥${"%.0f".format(budget)}（超 ¥${"%.0f".format(total - budget)}）"
            else "\n\n本月预算 ¥${"%.0f".format(budget)}，剩余 ¥${"%.0f".format(budget - total)}"
        } else ""
        return "💰 ${periodLabel(period)}支出合计 ¥${"%.0f".format(total)}：\n$top$over"
    }

    private fun periodLabel(p: String) = when (p) {
        "今天" -> "今天"
        "昨天" -> "昨天"
        "本周" -> "本周"
        "上周" -> "上周"
        "本月" -> "本月"
        "上月" -> "上月"
        else -> "近7天"
    }

    /** 分类名 → id（AI 记账自动归类用） */
    fun categoryIdByName(name: String): Long? =
        categories.value.firstOrNull { it.name == name }?.id

    // ---- JSON 导出 / 导入 ----
    fun exportJson(): String {
        val events = kotlinx.coroutines.runBlocking { db.eventDao().observeRecent().first() }
        val cats = kotlinx.coroutines.runBlocking { db.categoryDao().observeAll().first() }
        val habs = kotlinx.coroutines.runBlocking { db.habitDao().observeAll().first() }
        val cds = kotlinx.coroutines.runBlocking { db.countdownDao().observeAll().first() }
        val jo = JSONObject()
            .put("app", "idealhome")
            .put("exported_at", System.currentTimeMillis())
            .put("events", JSONArray().also { arr -> events.forEach { arr.put(eventToJson(it)) } })
            .put("categories", JSONArray().also { arr -> cats.forEach { arr.put(JSONObject().put("name", it.name).put("icon", it.icon).put("color", it.color).put("typeScope", it.typeScope)) } })
            .put("habits", JSONArray().also { arr -> habs.forEach { arr.put(JSONObject().put("title", it.title)) } })
            .put("countdowns", JSONArray().also { arr -> cds.forEach { arr.put(JSONObject().put("title", it.title).put("targetDate", it.targetDate)) } })
        return jo.toString()
    }

    private fun eventToJson(e: Event) = JSONObject()
        .put("type", e.type.name).put("title", e.title)
        .put("startTime", e.startTime ?: JSONObject.NULL)
        .put("endTime", e.endTime ?: JSONObject.NULL)
        .put("amount", e.amount ?: JSONObject.NULL)
        .put("categoryId", e.categoryId ?: JSONObject.NULL)
        .put("status", e.status).put("progress", e.progress)
        .put("note", e.note ?: JSONObject.NULL).put("source", e.source)

    fun importJson(text: String): Int = kotlinx.coroutines.runBlocking {
        val j = JSONObject(text)
        val arr = j.getJSONArray("events")
        var count = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val ev = Event(
                type = com.idealhome.app.data.EventType.valueOf(o.optString("type", "NOTE")),
                title = o.optString("title"),
                startTime = if (o.isNull("startTime")) null else o.optLong("startTime"),
                endTime = if (o.isNull("endTime")) null else o.optLong("endTime"),
                amount = if (o.isNull("amount")) null else o.optDouble("amount"),
                categoryId = if (o.isNull("categoryId")) null else o.optLong("categoryId"),
                status = o.optString("status", "active"),
                progress = o.optInt("progress", 0),
                note = if (o.isNull("note")) null else o.optString("note"),
                source = o.optString("source", "import")
            )
            // 去重：按 (type, title, startTime) 判重，已存在则跳过（防止重复点恢复导致数据翻倍）
            val dup = db.eventDao().countDuplicate(ev.type.name, ev.title, ev.startTime)
            if (dup > 0) continue
            db.eventDao().insert(ev)
            count++
        }
        count
    }

    // ---- 云同步状态 ----
    enum class SyncStatus { IDLE, SYNCING, SUCCESS, FAILED }
    data class SyncState(
        val status: SyncStatus = SyncStatus.IDLE,
        val lastSyncAt: Long = 0L,
        val message: String = ""
    )
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private suspend fun doBackup(cfg: WebDavConfig): String = withContext(Dispatchers.IO) {
        try {
            val base = cfg.url.trimEnd('/')
            val auth = Credentials.basic(cfg.user, cfg.password)
            // 只上传 JSON 导出（恢复只读它）。不再上传 idealhome.db——
            // ① 恢复流程根本不用它，纯浪费流量/空间；
            // ② Room WAL 模式下 -wal/-shm 未随主文件备份，db 文件可能缺最近写入，留着是隐患。
            val json = exportJson()
            val jsonReq = Request.Builder()
                .url("$base/idealhome_export.json")
                .put(json.toRequestBody("application/json".toMediaType()))
                .header("Authorization", auth).build()
            client.newCall(jsonReq).execute().use { if (!it.isSuccessful) return@withContext "JSON 备份失败 HTTP ${it.code}" }
            "备份成功（${json.toByteArray().size / 1024} KB）"
        } catch (e: Exception) { "备份失败：${e.message}" }
    }

    private suspend fun doRestore(cfg: WebDavConfig): String = withContext(Dispatchers.IO) {
        try {
            val base = cfg.url.trimEnd('/')
            val auth = Credentials.basic(cfg.user, cfg.password)
            val req = Request.Builder()
                .url("$base/idealhome_export.json")
                .header("Authorization", auth).get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "恢复失败 HTTP ${resp.code}"
                val json = resp.body?.string() ?: return@withContext "恢复失败：空响应"
                val count = importJson(json)
                "恢复成功：导入 $count 条记录"
            }
        } catch (e: Exception) { "恢复失败：${e.message}" }
    }

    // 手动按钮保持原语义
    fun backupToWebDav(cfg: WebDavConfig, onResult: (String) -> Unit) = viewModelScope.launch { onResult(doBackup(cfg)) }
    fun restoreFromWebDav(cfg: WebDavConfig, onResult: (String) -> Unit) = viewModelScope.launch { onResult(doRestore(cfg)) }

    // ---- 自动同步：进前台拉合并、退后台推全量 ----
    /** 进前台：从云端拉取并合并（只增不删，天然不丢数据） */
    fun triggerPull() = viewModelScope.launch {
        val cfg = prefs.webDav.first()
        if (!prefs.autoSync.first() || cfg.url.isBlank()) return@launch
        _syncState.value = _syncState.value.copy(status = SyncStatus.SYNCING, message = "正在同步…")
        val r = doRestore(cfg)
        val ok = r.startsWith("恢复成功")
        val ts = if (ok) System.currentTimeMillis() else _syncState.value.lastSyncAt
        _syncState.value = _syncState.value.copy(
            status = if (ok) SyncStatus.SUCCESS else SyncStatus.FAILED,
            lastSyncAt = ts, message = r
        )
        if (ok) prefs.setLastSyncAt(ts)
    }

    /** 退后台：把本地全量推到云端 */
    fun triggerPush() = viewModelScope.launch {
        val cfg = prefs.webDav.first()
        if (!prefs.autoSync.first() || cfg.url.isBlank()) return@launch
        _syncState.value = _syncState.value.copy(status = SyncStatus.SYNCING, message = "正在同步…")
        val r = doBackup(cfg)
        val ok = r.startsWith("备份成功")
        val ts = if (ok) System.currentTimeMillis() else _syncState.value.lastSyncAt
        _syncState.value = _syncState.value.copy(
            status = if (ok) SyncStatus.SUCCESS else SyncStatus.FAILED,
            lastSyncAt = ts, message = r
        )
        if (ok) prefs.setLastSyncAt(ts)
    }

    /** 手动"立即同步"：先拉后推，保证双向不丢 */
    fun syncNow(onResult: (String) -> Unit = {}) = viewModelScope.launch {
        val cfg = prefs.webDav.first()
        if (cfg.url.isBlank()) { onResult("请先保存 WebDAV 配置"); return@launch }
        _syncState.value = _syncState.value.copy(status = SyncStatus.SYNCING, message = "正在同步…")
        val pull = doRestore(cfg)
        val push = doBackup(cfg)
        val ok = pull.startsWith("恢复成功") && push.startsWith("备份成功")
        val ts = if (ok) System.currentTimeMillis() else _syncState.value.lastSyncAt
        _syncState.value = _syncState.value.copy(
            status = if (ok) SyncStatus.SUCCESS else SyncStatus.FAILED,
            lastSyncAt = ts,
            message = if (ok) "同步成功（$pull / $push）" else "同步部分失败：$pull / $push"
        )
        if (ok) prefs.setLastSyncAt(ts)
        onResult(_syncState.value.message)
    }

    private fun dayStartMillis(): Long =
        LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun dayEndMillis(): Long =
        LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}

/** 单件物品的实时统计 */
data class AssetStats(
    val totalCost: Double,     // 累计投入
    val residual: Double,      // 当前残值
    val netCost: Double,       // 估算净消耗
    val avgDaily: Double,      // 当前均价
    val heldDays: Long,        // 已持有天数
    val dailyPrice: Double     // 单件日均（DAILY 模式）
)

/** 首页汇总卡统计 */
data class AssetsSummary(
    val totalValue: Double,    // 总价值
    val totalDaily: Double,    // 总日均
    val totalCount: Int,       // 物品总数
    val serviceCount: Int,     // 服役中数
    val maxDaily: Double,      // 最高日均
    val minDaily: Double       // 最低日均
)
