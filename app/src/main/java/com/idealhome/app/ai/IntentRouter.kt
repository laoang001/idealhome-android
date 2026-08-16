package com.idealhome.app.ai

import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * AI 动作：可执行任意功能模块的操作（不限于 Event 写入）。
 * 这是「三个模块之上的统一操作层」的大脑——把自然语言翻译成动作。
 */
sealed class AiAction {
    data class Insert(val event: Event, val categoryName: String? = null) : AiAction()
    data class AddHabit(val title: String) : AiAction()
    data class AddGoal(val title: String) : AiAction()
    data class AddCountdown(val title: String, val targetDate: Long) : AiAction()
    data class AddAsset(val title: String, val price: Double, val location: String?) : AiAction()
    data class SetBudget(val amount: Double) : AiAction()
    data class Ask(val question: String) : AiAction()
    data class Reply(val text: String) : AiAction()
    /** 查询：读取时间记录 + 日程，返回自然语言回答 */
    data class QueryTime(val period: String) : AiAction()
    /** 查询：读取记账数据，返回自然语言回答 */
    data class QueryExpense(val period: String) : AiAction()
    /** 跳转：打开某个二级页面 / 录入表单（统一操作层的入口跳转） */
    data class Navigate(val target: String) : AiAction()
}

/**
 * 本地规则引擎（Intent Router 规则版）：关键词 → 意图 → 各功能模块操作
 * 覆盖：查询(时间/记账) / 记账(收/支+自动分类) / 记物 / 记时间(带时刻) /
 *       待办(带时刻) / 习惯 / 目标 / 倒数日 / 预算 / 备忘 / 跳转页面
 * 离线可用，不依赖任何 LLM；云端不可用或未配置时的兜底，也是查询类意图的真实执行者。
 */
object IntentRouter {

    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val moneyRe = Regex("""(\d+(?:\.\d+)?)\s*(?:元|块|块钱)""")
    private val hourRe = Regex("""(\d{1,2})\s*[:：]\s*(\d{1,2})""")
    private val hourRe2 = Regex("""(\d{1,2})\s*点\s*半?""")
    private val numRe = Regex("""\d+""")
    // 消费动词：文本含这些词且带裸数字时，才把数字当作金额（避免把"5:00"时间误当钱）
    private val spendVerbRe = Regex("""(买|花|充|交|付|打车|加油|请客|记一笔|记账|支出|消费)""")
    /** 找金额：优先带单位（元/块），无单位但含消费动词时兜底裸数字 */
    private fun findMoney(t: String): String? {
        moneyRe.find(t)?.let { return it.groupValues[1] }
        if (spendVerbRe.containsMatchIn(t)) {
            numRe.find(t)?.let { return it.value }
        }
        return null
    }

    // 记账关键词 → 分类名（对应 DefaultData 中的一级支出分类名）
    private val CATEGORY_KEYWORDS = listOf(
        "咖啡" to "餐饮", "奶茶" to "餐饮", "可乐" to "餐饮", "雪碧" to "餐饮", "果汁" to "餐饮",
        "茶" to "餐饮", "饮品" to "餐饮", "啤酒" to "餐饮", "酒" to "餐饮",
        "早饭" to "餐饮", "早餐" to "餐饮", "午饭" to "餐饮", "午餐" to "餐饮", "晚饭" to "餐饮",
        "晚餐" to "餐饮", "夜宵" to "餐饮", "饭" to "餐饮", "米饭" to "餐饮", "面" to "餐饮",
        "面条" to "餐饮", "粉" to "餐饮", "粥" to "餐饮", "包子" to "餐饮", "饺子" to "餐饮",
        "外卖" to "餐饮", "火锅" to "餐饮",
        "零食" to "零食", "水果" to "水果", "菜" to "水果", "蔬菜" to "水果",
        "打车" to "交通", "地铁" to "交通", "公交" to "交通", "火车" to "交通", "高铁" to "交通",
        "机票" to "交通", "加油" to "交通", "停车" to "交通", "油费" to "交通",
        "衣服" to "购物", "鞋" to "购物", "裤子" to "购物", "包" to "购物",
        "化妆品" to "美妆", "护肤" to "美妆", "口红" to "美妆",
        "电影" to "娱乐", "游戏" to "娱乐", "会员" to "娱乐", "门票" to "娱乐", "视频" to "娱乐", "演唱会" to "娱乐",
        "药" to "日常", "医院" to "日常", "看病" to "日常", "体检" to "日常",
        "房租" to "日常", "水电" to "日常", "物业" to "日常", "话费" to "日常", "网费" to "日常",
        "书" to "学习", "课程" to "学习", "培训" to "学习", "学费" to "学习", "资料" to "学习",
        "红包" to "社交", "礼物" to "社交", "人情" to "社交", "请客" to "社交",
        "奶粉" to "养娃", "尿布" to "养娃", "玩具" to "养娃", "母婴" to "养娃"
    )

    /** 根据文本猜测记账分类名（命中第一个关键词） */
    fun guessCategory(text: String): String? =
        CATEGORY_KEYWORDS.firstOrNull { text.contains(it.first) }?.second

    // ============ 时间解析 ============

    private fun hasTimeHint(t: String): Boolean =
        t.contains(Regex("""(今天|明天|后天|大后天|昨天|周[一二三四五六日]|上午|早上|早晨|凌晨|中午|下午|晚上|傍晚|点|[:：]|时)"""))

    private fun parseHourMinute(t: String): Pair<Int, Int>? {
        hourRe.find(t)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return null
            val mi = m.groupValues[2].toIntOrNull() ?: 0
            return (h.coerceIn(0, 23)) to (mi.coerceIn(0, 59))
        }
        hourRe2.find(t)?.let { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return null
            val mi = if (t.contains("半")) 30 else 0
            return (h.coerceIn(0, 23)) to mi
        }
        return null
    }

    private fun nextWeekday(target: DayOfWeek): LocalDate {
        var d = LocalDate.now()
        while (d.dayOfWeek != target) d = d.plusDays(1)
        return d
    }

    /** 解析具体时刻 → epoch millis（无日期默认今天，无时刻默认 12:00） */
    fun parseDateTime(t: String, now: Long = System.currentTimeMillis()): Long {
        val ld = when {
            t.contains("大后天") -> LocalDate.now().plusDays(3)
            t.contains("后天") -> LocalDate.now().plusDays(2)
            t.contains("明天") -> LocalDate.now().plusDays(1)
            t.contains("今天") -> LocalDate.now()
            t.contains("昨天") -> LocalDate.now().minusDays(1)
            t.contains("周一") -> nextWeekday(DayOfWeek.MONDAY)
            t.contains("周二") -> nextWeekday(DayOfWeek.TUESDAY)
            t.contains("周三") -> nextWeekday(DayOfWeek.WEDNESDAY)
            t.contains("周四") -> nextWeekday(DayOfWeek.THURSDAY)
            t.contains("周五") -> nextWeekday(DayOfWeek.FRIDAY)
            t.contains("周六") -> nextWeekday(DayOfWeek.SATURDAY)
            t.contains("周日") || t.contains("星期天") -> nextWeekday(DayOfWeek.SUNDAY)
            else -> LocalDate.now()
        }
        val (h, mi) = parseHourMinute(t) ?: (12 to 0)
        return LocalDateTime.of(ld, LocalTime.of(h, mi)).atZone(zone).toInstant().toEpochMilli()
    }

    private fun endOfToday(now: Long): Long =
        LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1

    /** 待办截止日：无具体时刻则用当天 23:59 */
    private fun dueForTask(t: String, now: Long): Long {
        if (!hasTimeHint(t)) return endOfToday(now)
        val dt = parseDateTime(t, now)
        val hasHour = t.contains(Regex("""(\d{1,2}\s*点|\d{1,2}\s*[:：]|上午|下午|早上|晚上|中午|凌晨|傍晚|时)"""))
        if (!hasHour) {
            val ld = LocalDate.ofInstant(java.time.Instant.ofEpochMilli(dt), zone)
            return ld.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        }
        return dt
    }

    private val timePhraseRe = Regex("""(今天|明天|后天|大后天|昨天|周[一二三四五六日]|上午|早上|早晨|凌晨|中午|下午|晚上|傍晚|(\d{1,2}\s*[:：]\d{1,2})|(\d{1,2}\s*点\s*半?)|(\d{1,2}\s*号)|(\d{1,2}\s*月\d{1,2}\s*[日号]))""")

    /** 时间段：X点到Y点 / X:00到Y:00 / X:00-Y:00 做某事 */
    private val rangeRe = Regex("""(\d{1,2})\s*[:：点时]\s*(\d{1,2})?\s*(?:到|至|—|－|~|->|→|-)\s*(\d{1,2})\s*[:：点时]\s*(\d{1,2})?""")

    /** 解析时间段 → [start, end] epoch；无法解析返回 null */
    private fun parseRange(t: String): Pair<Long, Long>? {
        val m = rangeRe.find(t) ?: return null
        val sh = m.groupValues[1].toIntOrNull() ?: return null
        val sm = m.groupValues[2].toIntOrNull() ?: 0
        val eh = m.groupValues[3].toIntOrNull() ?: return null
        val em = m.groupValues[4].toIntOrNull() ?: 0
        val date = when {
            t.contains("明天") -> LocalDate.now().plusDays(1)
            t.contains("昨天") -> LocalDate.now().minusDays(1)
            else -> LocalDate.now()
        }
        val start = LocalDateTime.of(date, LocalTime.of(sh.coerceIn(0, 23), sm.coerceIn(0, 59)))
            .atZone(zone).toInstant().toEpochMilli()
        val end = LocalDateTime.of(date, LocalTime.of(eh.coerceIn(0, 23), em.coerceIn(0, 59)))
            .atZone(zone).toInstant().toEpochMilli()
        return if (end > start) start to end else null
    }

    /** 去掉日期/时刻描述，保留动作对象 */
    private fun stripTime(t: String): String = t.replace(timePhraseRe, "").trim()

    private val verbRe = Regex("""(刚才|我|帮我|帮|记一下|记录|记账|记一笔|花了|花|买了|买|喝|吃了|吃|做了|做|去|开始|计时|提醒我|记得|添加|加个|加|录入|一笔|想|要|准备|给|孩子)""")

    /** 清洗标题：去掉时间 + 金额 + 动词 */
    private fun cleanTitle(t: String): String {
        val s = stripTime(t).replace(moneyRe, "")
        return s.replace(verbRe, "").replace(Regex("""\s{2,}"""), " ").trim()
    }

    // ============ 时间段 / 查询判断 ============

    fun periodKey(t: String): String = when {
        t.contains(Regex("""(本周|这周|这星期|这一周)""")) -> "本周"
        t.contains(Regex("""(上周|上个星期|上一周)""")) -> "上周"
        t.contains(Regex("""(本月|这个月|这月|当月)""")) -> "本月"
        t.contains(Regex("""(上月|上个月)""")) -> "上月"
        t.contains("昨天") -> "昨天"
        t.contains("今天") -> "今天"
        else -> "近7天"
    }

    private fun isTimeQuery(t: String): Boolean {
        if (!t.contains("时间")) return false
        return t.contains(Regex("""(花哪儿|花哪|干嘛|做了什么|去哪儿|去哪|都花|统计|怎么花|用去|用在)"""))
    }

    private fun isExpenseQuery(t: String): Boolean {
        // "多少钱/啥价"是询问价格（应追问金额），不是查统计。注意不能用"多钱"（"这么多钱"含子串）
        if (t.contains(Regex("""(多少钱|什么价|啥价|几块钱|多少钱啊)"""))) return false
        if (t.contains("钱")) return true
        if (t.contains(Regex("""(花|开销|支出|消费|花费)""")) &&
            t.contains(Regex("""(为什么|多少|月|开销|超|怎么|哪|这么|这么多|这么高)"""))) return true
        return false
    }

    /** 时间段 key → [from, to] epoch millis */
    fun resolvePeriod(key: String, now: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val z = zone
        val today = LocalDate.now()
        fun dayStart(d: LocalDate) = d.atStartOfDay(z).toInstant().toEpochMilli()
        fun dayEnd(d: LocalDate) = d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli() - 1
        return when (key) {
            "今天" -> dayStart(today) to now
            "昨天" -> dayStart(today.minusDays(1)) to dayEnd(today.minusDays(1))
            "本周" -> {
                val dow = today.dayOfWeek.value // MON=1
                dayStart(today.minusDays((dow - 1).toLong())) to now
            }
            "上周" -> {
                val dow = today.dayOfWeek.value
                val thisMon = today.minusDays((dow - 1).toLong())
                dayStart(thisMon.minusDays(7)) to dayEnd(thisMon.minusDays(1))
            }
            "本月" -> dayStart(today.withDayOfMonth(1)) to now
            "上月" -> {
                val firstThis = today.withDayOfMonth(1)
                val lastMonthEnd = firstThis.minusDays(1)
                val firstLast = lastMonthEnd.withDayOfMonth(1)
                dayStart(firstLast) to dayEnd(lastMonthEnd)
            }
            else -> dayStart(today.minusDays(6)) to now // 近7天
        }
    }

    private fun detectNavigate(t: String): String? {
        val open = t.contains(Regex("""(打开|进入|页面|页|查看|看看|去)"""))
        if (!open) return null
        return when {
            t.contains(Regex("""(统计|收支总览|收支)""")) -> "stats"
            t.contains(Regex("""(时间记录|记时间|计时页|计时记录)""")) -> "time_tracking"
            t.contains(Regex("""(记物|资产)""")) -> "assets"
            t.contains("习惯") -> "habits"
            t.contains("目标") -> "goals"
            t.contains("倒数") -> "countdowns"
            t.contains(Regex("""(备忘|笔记)""")) -> "memo"
            t.contains("设置") -> "settings"
            t.contains(Regex("""(记账|记一笔|记个账)""")) -> "add_expense"
            t.contains(Regex("""(待办|提醒页|提醒列表)""")) -> "add_task"
            t.contains(Regex("""(开始计时|计时)""")) -> "add_timer"
            else -> null
        }
    }

    /** 解析相对日期：今天/明天/后天/N天后/下月N号/N月N日 → epoch millis；无法解析返回 null */
    fun parseDate(t: String, now: Long): Long? {
        val z = zone
        return when {
            t.contains("后天") -> LocalDate.now().plusDays(2).atStartOfDay(z).toInstant().toEpochMilli()
            t.contains("明天") -> LocalDate.now().plusDays(1).atStartOfDay(z).toInstant().toEpochMilli()
            t.contains(Regex("""(下个月|下月)""")) -> {
                val d = numRe.find(t)?.value?.toIntOrNull()
                if (d == null) LocalDate.now().plusMonths(1).withDayOfMonth(1).atStartOfDay(z).toInstant().toEpochMilli()
                else LocalDate.now().plusMonths(1).withDayOfMonth(d.coerceIn(1, 31)).atStartOfDay(z).toInstant().toEpochMilli()
            }
            else -> {
                val daysRe = Regex("""(\d+)\s*天(?:后|之内|内)""")
                daysRe.find(t)?.let { return LocalDate.now().plusDays(it.groupValues[1].toIntOrNull()?.toLong() ?: return null).atStartOfDay(z).toInstant().toEpochMilli() }
                val dateRe = Regex("""(\d{1,2})\s*月\s*(\d{1,2})\s*(?:日|号)""")
                dateRe.find(t)?.let {
                    val m = it.groupValues[1].toIntOrNull() ?: return null
                    val d = it.groupValues[2].toIntOrNull() ?: return null
                    var date = LocalDate.now().withMonth(m.coerceIn(1, 12)).withDayOfMonth(d.coerceIn(1, 28))
                    if (date.isBefore(LocalDate.now())) date = date.plusYears(1)
                    return date.atStartOfDay(z).toInstant().toEpochMilli()
                }
                null
            }
        }
    }

    // ============ 主路由 ============

    fun route(text: String): AiAction {
        val t = text.trim()
        val now = System.currentTimeMillis()

        // 1) 查询意图优先（统一操作层：AI 能读数据作答）
        val pk = periodKey(t)
        if (isTimeQuery(t)) return AiAction.QueryTime(pk)
        if (isExpenseQuery(t)) return AiAction.QueryExpense(pk)

        // 2) 预算
        if (t.contains("预算")) {
            val amt = findMoney(t)?.toDoubleOrNull()
                ?: numRe.find(t)?.value?.toDoubleOrNull()
                ?: return AiAction.Ask("每月预算多少？比如：本月预算3000")
            return AiAction.SetBudget(amt)
        }

        // 3) 打开 / 进入某页面
        detectNavigate(t)?.let { return AiAction.Navigate(it) }

        // 4) 习惯 / 目标 / 倒数日
        if (t.contains(Regex("""(习惯|每天坚持|每日)"""))) {
            val title = cleanTitle(t).ifEmpty { "新习惯" }
            return AiAction.AddHabit(title)
        }
        if (t.contains("目标")) {
            val title = cleanTitle(t).ifEmpty { "新目标" }
            return AiAction.AddGoal(title)
        }
        if (t.contains(Regex("""(倒数|纪念日|天后)""")) || (t.contains("生日") && t.contains(Regex("""(还有|记|加)""")))) {
            val title = cleanTitle(t).ifEmpty { "纪念日" }
            val due = parseDate(t, now) ?: return AiAction.Ask("哪一天？比如：30天后 / 下个月15号 / 明天")
            return AiAction.AddCountdown(title, due)
        }

        // 5) 记物（特定品类词）
        if (t.contains(Regex("""(电脑|手机|耳机|相机|键盘|显示器|买了台|买了部|入手)""")) || (t.contains("台") && t.contains("买"))) {
            val price = findMoney(t)?.toDoubleOrNull() ?: 0.0
            val title = cleanTitle(t).ifEmpty { "物品" }
            return AiAction.AddAsset(title, price, null)
        }

        // 6) 收入
        if (t.contains(Regex("""(收入|赚|到账|发工资|工资)"""))) {
            val amt = findMoney(t)?.toDoubleOrNull()
                ?: return AiAction.Ask("记多少收入？比如：工资5000块")
            val title = cleanTitle(t).ifEmpty { "未命名收入" }
            return AiAction.Insert(Event(type = EventType.INCOME, title = title, amount = amt, startTime = now, source = "ai"))
        }

        // 7) 支出（最常见：名词 + 金额，自动分类）
        val money = findMoney(t)
        if (money != null) {
            val amount = money.toDoubleOrNull() ?: 0.0
            val cat = guessCategory(t)
            val title = cleanTitle(t).ifEmpty { cat ?: "未命名支出" }
            return AiAction.Insert(
                Event(type = EventType.EXPENSE, title = title, amount = -amount, startTime = now, source = "ai"),
                categoryName = cat
            )
        }

        // 8) 待办（带时刻解析，先于"无金额追问"以免把提醒误判为消费）
        if (t.contains(Regex("""(待办|提醒|记得|任务|买奶粉|去买|去做)""")) || t.contains("提醒我")) {
            val title = cleanTitle(t).ifEmpty { "待办" }
            val due = dueForTask(t, now)
            return AiAction.Insert(
                Event(type = EventType.TASK, title = title, startTime = now, endTime = due, status = "active", source = "ai")
            )
        }

        // 8.5) 时间段补录：X点到Y点做某事（如"早上5:00到6:00锻炼"）→ 记一条 TIME_RECORD
        val range = parseRange(t)
        if (range != null) {
            // 清洗标题：去掉时间短语 + 动词 + "到/至"连接词 → 只留动作对象（如"锻炼"）
            val title = cleanTitle(t)
                .replace(Regex("""(到|至|—|－|~|->|→|-+)"""), "")
                .ifEmpty { "计时" }
            return AiAction.Insert(
                Event(type = EventType.TIME_RECORD, title = title, startTime = range.first, endTime = range.second, source = "ai")
            )
        }

        // 9) 备忘 / 笔记（提前：避免"存个灵感"被下面的"买/花"追问截获）
        if (t.contains(Regex("""(备忘|记一下|笔记|存个|存|灵感)"""))) {
            val title = cleanTitle(t).ifEmpty { t }
            return AiAction.Insert(Event(type = EventType.NOTE, title = title, startTime = now, source = "ai"))
        }

        // 10) 有买/花动词但没金额 → 追问金额（含"多少钱"这类问价）
        if (t.contains(Regex("""(买|花|支出|记一笔|记账|多少钱|什么价|啥价|几块钱)"""))) {
            return AiAction.Ask("记多少金额？比如：咖啡18块")
        }

        // 11) 停止计时
        if (t.contains("停止") && t.contains(Regex("""(计时|时间|番茄)"""))) {
            return AiAction.Reply("已停止当前计时（可在「记时间」查看记录）")
        }

        // 12) 计时 / 开始（带时刻解析）
        if (t.contains(Regex("""(计时|开始)""")) && !t.contains("番茄")) {
            val title = cleanTitle(t).ifEmpty { "未命名计时" }
            val start = if (hasTimeHint(t)) parseDateTime(t, now) else now
            return if (start > now) {
                AiAction.Insert(Event(type = EventType.TIME_RECORD, title = title, startTime = start, endTime = null, source = "ai"))
            } else {
                AiAction.Insert(Event(type = EventType.TIME_RECORD, title = title, startTime = start, endTime = now, source = "ai"))
            }
        }

        // 13) 番茄钟
        if (t.contains("番茄")) {
            val minutes = numRe.find(t)?.value?.toIntOrNull() ?: 25
            return AiAction.Insert(
                Event(type = EventType.TIME_RECORD, title = "番茄钟 ${minutes} 分钟", startTime = now - minutes * 60_000L, endTime = now, source = "ai")
            )
        }

        // 14) 默认：存为备忘
        return AiAction.Insert(Event(type = EventType.NOTE, title = t, startTime = now, source = "ai"))
    }
}
