package com.idealhome.app.ai

import com.idealhome.app.data.AiCloudConfig
import com.idealhome.app.data.Event
import com.idealhome.app.data.EventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 云端 AI（OpenAI 兼容 API）：Base URL / 模型 / Key 可配置
 * 数据仅发往用户配置的端点。
 *
 * 说明：查询类意图（读时间/读记账）必须由本地 IntentRouter 读数据库完成，
 * 云端无本地数据，故遇到 query 意图返回 null，由调用方回退到本地路由处理。
 */
object CloudAi {

    private val json = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        你是一个个人生活管理 AI 助手。把用户的自然语言转换为 JSON 意图。
        意图：create_expense(支出,amount填正数) / create_income(收入) / create_task(待办,due:今天|明天|后天) / create_time_record(计时) / create_note(备忘) / create_asset(记物,price) / create_habit(习惯) / create_goal(目标) / create_countdown(倒数日,target:YYYY-MM-DD) / set_budget(预算,amount) / query(查询类，交给本地处理)。
        category：记账时给出分类名，如 餐饮/交通/购物/日常/娱乐/学习/美妆/养娃/社交/零食/水果（无匹配给"其他"）。
        start/end：时间记录用 24 小时制 "HH:mm"（如用户说"早上5:00到6:00锻炼"，start="05:00", end="06:00"；只说一个时刻则只给 start，end 填"无"；进行中 end 填"无"）。
        只输出 JSON，不要其他文字。格式：{"intent":"...","title":"...","amount":0,"price":0,"due":"无","target":"无","category":"无","start":"无","end":"无"}
    """.trimIndent()

    /** 调用云端，返回意图 JSON 字符串 */
    suspend fun chat(config: AiCloudConfig, userText: String): String = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("model", config.model)
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", systemPrompt))
                .put(JSONObject().put("role", "user").put("content", userText)))
            .put("temperature", 0.2)
        val base = config.baseUrl.trimEnd('/')
        val req = Request.Builder()
            .url("$base/chat/completions")
            .addHeader("Authorization", "Bearer ${config.apiKey}")
            .post(body.toString().toRequestBody(json))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw RuntimeException("云端返回 HTTP ${resp.code}")
            val j = JSONObject(resp.body?.string() ?: "{}")
            j.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim()
        }
    }

    /** 解析云端意图 JSON → AiAction；query 意图或无法解析返回 null（交给本地） */
    fun parseToAction(raw: String, now: Long): AiAction? {
        return try {
            val j = JSONObject(raw.trim().trimStart('`').trimEnd('`').removePrefix("json"))
            val intent = j.optString("intent")
            val title = j.optString("title").ifEmpty { "未命名" }
            val amount = j.optDouble("amount", 0.0)
            val price = j.optDouble("price", 0.0)
            val due = j.optString("due", "无")
            val target = j.optString("target", "无")
            val category = j.optString("category", "无").let { if (it == "无" || it.isBlank()) null else it }
            val startStr = j.optString("start", "无")
            val endStr = j.optString("end", "无")
            val zone = java.time.ZoneId.systemDefault()
            val dueMs = when {
                due.contains("明") -> java.time.LocalDateTime.of(java.time.LocalDate.now().plusDays(1), java.time.LocalTime.of(23, 59)).atZone(zone).toInstant().toEpochMilli()
                due.contains("后") -> java.time.LocalDateTime.of(java.time.LocalDate.now().plusDays(2), java.time.LocalTime.of(23, 59)).atZone(zone).toInstant().toEpochMilli()
                else -> null
            }
            val targetMs = if (target.matches(Regex("""\d{4}-\d{2}-\d{2}"""))) {
                val (y, m, d) = target.split("-").map { it.toInt() }
                java.time.LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()
            } else null
            // 解析 "HH:mm" → 今天的 epoch（仅当格式合法）
            fun hhmm(ms: String): Long? {
                val m = Regex("""(\d{1,2}):(\d{2})""").find(ms) ?: return null
                val h = m.groupValues[1].toIntOrNull() ?: return null
                val mi = m.groupValues[2].toIntOrNull() ?: return null
                return java.time.LocalDateTime.of(java.time.LocalDate.now(), java.time.LocalTime.of(h.coerceIn(0, 23), mi.coerceIn(0, 59)))
                    .atZone(zone).toInstant().toEpochMilli()
            }
            val startMs = hhmm(startStr)
            val endMs = hhmm(endStr)
            when (intent) {
                "create_expense" -> AiAction.Insert(
                    Event(type = EventType.EXPENSE, title = title, amount = -kotlin.math.abs(amount), startTime = now, source = "ai"),
                    categoryName = category
                )
                "create_income" -> AiAction.Insert(Event(type = EventType.INCOME, title = title, amount = kotlin.math.abs(amount), startTime = now, source = "ai"))
                "create_task" -> AiAction.Insert(Event(type = EventType.TASK, title = title, startTime = now, endTime = dueMs, status = "active", source = "ai"))
                // 时间记录：优先云端时间段（start/end），缺失时回退现在时刻
                "create_time_record" -> {
                    val s = startMs ?: now
                    val e = endMs ?: if (startMs != null && endMs == null) null else now
                    AiAction.Insert(Event(type = EventType.TIME_RECORD, title = title, startTime = s, endTime = e, source = "ai"))
                }
                "create_note" -> AiAction.Insert(Event(type = EventType.NOTE, title = title.ifEmpty { raw }, startTime = now, source = "ai"))
                "create_asset" -> AiAction.AddAsset(title, price, null)
                "create_habit" -> AiAction.AddHabit(title)
                "create_goal" -> AiAction.AddGoal(title)
                "create_countdown" -> if (targetMs != null) AiAction.AddCountdown(title, targetMs) else null
                "set_budget" -> if (amount > 0) AiAction.SetBudget(amount) else null
                else -> null
            }
        } catch (_: Exception) { null }
    }
}
