package com.idealhome.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 事件类型：一切皆 Event，用 type 区分 */
enum class EventType { TIME_RECORD, TASK, GOAL, EXPENSE, INCOME, TRANSFER, ASSET, NOTE }

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: EventType,
    val title: String,
    /** 开始时间 epoch millis */
    val startTime: Long? = null,
    /** 结束时间（待办=截止日，时间记录=停止时刻） */
    val endTime: Long? = null,
    val categoryId: Long? = null,
    /** 标签 JSON 数组 */
    val tags: String? = null,
    /** 金额：正=收入，负=支出，仅记账类有值 */
    val amount: Double? = null,
    val currency: String = "CNY",
    /** 购买单价（仅记物有值） */
    val price: Double? = null,
    val quantity: Int = 1,
    /** 完成百分比 0-100 */
    val progress: Int = 0,
    /** active / done / cancelled */
    val status: String = "active",
    val note: String? = null,
    /** 记物存放位置等 */
    val location: String? = null,
    /** manual / ai / import */
    val source: String = "manual",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
