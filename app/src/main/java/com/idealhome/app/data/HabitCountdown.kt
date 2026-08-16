package com.idealhome.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 习惯打卡模板 */
@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val frequency: String = "daily",
    val targetPerPeriod: Int = 1,
    val categoryId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** 习惯打卡记录（一天一条） */
@Entity(tableName = "habit_logs")
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: String, // yyyy-MM-dd
    val createdAt: Long = System.currentTimeMillis()
)

/** 倒数纪念日 */
@Entity(tableName = "countdowns")
data class Countdown(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDate: Long,
    val repeatYearly: Boolean = false,
    val icon: String = "star",
    val createdAt: Long = System.currentTimeMillis()
)
